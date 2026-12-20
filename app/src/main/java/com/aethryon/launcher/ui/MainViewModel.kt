package com.aethryon.launcher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.apps.AppRepository
import com.aethryon.launcher.data.db.*
import com.aethryon.launcher.data.settings.*
import com.aethryon.launcher.domain.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

enum class Overlay { NONE, DRAWER, SEARCH, SETTINGS, LAYOUTS, HIDDEN_APPS, CATEGORIES }

data class CategorySection(val id: Long?, val name: String, val apps: List<AppInfo>)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val repo: AppRepository,
    private val store: SettingsStore,
    private val db: AethryonDatabase,
    private val searchEngine: SearchEngine,
    @ApplicationContext private val ctx: Context
) : ViewModel() {

    // ---------- UI state ----------
    var overlay by mutableStateOf(Overlay.NONE)
    var sheetApp by mutableStateOf<AppInfo?>(null)
    var renameApp by mutableStateOf<AppInfo?>(null)
    var categoryApp by mutableStateOf<List<AppInfo>>(emptyList())
    var openFolderId by mutableStateOf<Long?>(null)
    var homeMenu by mutableStateOf(false)
    var shortcutDialog by mutableStateOf(false)
    var homeItemMenu by mutableStateOf<HomeItemEntity?>(null)
    var selectionMode by mutableStateOf(false)
    var selection by mutableStateOf(setOf<String>())
    val toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    // ---------- Settings ----------
    val settings: StateFlow<LauncherSettings?> =
        store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val cur: LauncherSettings get() = settings.value ?: LauncherSettings()

    fun <T> set(key: Preferences.Key<T>, value: T) { viewModelScope.launch { store.set(key, value) } }

    // ---------- Apps ----------
    private val labels = db.metaDao().observeLabels()
    private val hiddenKeysFlow = db.metaDao().observeHidden().map { it.toSet() }

    val allApps: StateFlow<List<AppInfo>> = combine(repo.apps, labels) { apps, l ->
        val m = l.associate { it.key to it.label }
        apps.map { a -> m[a.key]?.let { a.copy(label = it) } ?: a }.sortedBy { it.label.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hiddenKeys: StateFlow<Set<String>> = hiddenKeysFlow.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val apps: StateFlow<List<AppInfo>> = combine(allApps, hiddenKeys) { a, h -> a.filter { it.key !in h } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val appByKey: StateFlow<Map<String, AppInfo>> = allApps.map { l -> l.associateBy { it.key } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val favorites: StateFlow<List<AppInfo>> = combine(db.favoriteDao().observe(), apps) { f, a ->
        val m = a.associateBy { it.key }
        f.mapNotNull { m[it.key] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val stats = db.statsDao().observe()
    val recentApps: StateFlow<List<AppInfo>> = combine(apps, stats) { a, s ->
        val last = s.associate { it.key to it.lastLaunch }
        a.filter { it.key in last }.sortedByDescending { last[it.key] }.take(30)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val frequentApps: StateFlow<List<AppInfo>> = combine(apps, stats) { a, s ->
        val cnt = s.associate { it.key to it.count }
        a.filter { it.key in cnt }.sortedByDescending { cnt[it.key] }.take(30)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val newestApps: StateFlow<List<AppInfo>> = apps.map { a -> a.sortedByDescending { it.installTime }.take(12) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val assignments: StateFlow<List<AppCategoryEntity>> = db.categoryDao().observeAssignments()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customCategories: StateFlow<List<CategoryEntity>> = db.categoryDao().observeCategories()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categorized: StateFlow<List<CategorySection>> = combine(
        apps, db.categoryDao().observeCategories(), db.categoryDao().observeAssignments(), settings
    ) { a, cats, assigns, s ->
        val byApp = assigns.groupBy { it.key }
        val custom = cats.associate { it.id to ArrayList<AppInfo>() }
        val auto = sortedMapOf<String, ArrayList<AppInfo>>()
        for (app in a) {
            val mine = byApp[app.key].orEmpty().mapNotNull { custom[it.categoryId] }
            if (mine.isNotEmpty()) mine.forEach { it.add(app) }
            else {
                val name = if (s?.autoCategorize == false) "Uncategorized" else CategoryEngine.auto(app)
                auto.getOrPut(name) { ArrayList() }.add(app)
            }
        }
        cats.map { CategorySection(it.id, it.name, custom[it.id].orEmpty()) } +
            auto.map { (n, l) -> CategorySection(null, n, l) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun cachedIcon(app: AppInfo): ImageBitmap? = repo.cachedIcon(app)
    suspend fun loadIcon(app: AppInfo): ImageBitmap? = repo.loadIcon(app)
    fun shortcutsFor(app: AppInfo): List<ShortcutInfo> = repo.shortcuts(app)
    fun startShortcut(info: ShortcutInfo) { if (!repo.startShortcut(info)) toast("Shortcut unavailable. Aethryon must be the default launcher.") }

    private fun toast(m: String) { toasts.tryEmit(m) }

    // ---------- Launch / actions ----------
    fun launchApp(app: AppInfo) {
        if (repo.launch(app)) record(app) else { toast("Can't open ${app.label}"); repo.refresh() }
    }
    fun openAppInfo(app: AppInfo) { if (!repo.openAppInfo(app)) toast("App info unavailable") }
    fun uninstall(app: AppInfo) { if (!repo.uninstall(app.packageName)) toast("Can't uninstall ${app.label}") }

    private fun record(app: AppInfo) = viewModelScope.launch {
        val o = db.statsDao().get(app.key)
        db.statsDao().upsert(LaunchStatEntity(app.key, (o?.count ?: 0) + 1, System.currentTimeMillis()))
    }

    fun onHomePressed() {
        overlay = Overlay.NONE; sheetApp = null; openFolderId = null; homeMenu = false
        homePressed.tryEmit(Unit)
    }

    // ---------- Favorites / hidden / labels ----------
    fun isFavorite(app: AppInfo) = favorites.value.any { it.key == app.key }
    fun toggleFavorite(app: AppInfo) = viewModelScope.launch {
        if (isFavorite(app)) db.favoriteDao().remove(app.key)
        else db.favoriteDao().upsert(FavoriteEntity(app.key, db.favoriteDao().count()))
    }
    fun hide(app: AppInfo) = viewModelScope.launch { db.metaDao().hide(HiddenAppEntity(app.key)) }
    fun unhide(key: String) = viewModelScope.launch { db.metaDao().unhide(key) }
    fun setLabel(app: AppInfo, label: String) = viewModelScope.launch {
        if (label.isBlank()) db.metaDao().clearLabel(app.key) else db.metaDao().setLabel(AppLabelEntity(app.key, label.trim()))
    }

    // ---------- Categories ----------
    fun createCategory(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) db.categoryDao().insert(CategoryEntity(name = name.trim(), position = db.categoryDao().count()))
    }
    fun renameCategory(c: CategoryEntity, name: String) = viewModelScope.launch { if (name.isNotBlank()) db.categoryDao().update(c.copy(name = name.trim())) }
    fun deleteCategory(id: Long) = viewModelScope.launch { db.categoryDao().deleteCategory(id) }
    fun moveCategory(c: CategoryEntity, delta: Int) = viewModelScope.launch {
        val list = customCategories.value
        val other = list.getOrNull(list.indexOf(c) + delta) ?: return@launch
        db.categoryDao().update(c.copy(position = other.position))
        db.categoryDao().update(other.copy(position = c.position))
    }
    fun setCategory(apps: List<AppInfo>, categoryId: Long, on: Boolean) = viewModelScope.launch {
        apps.forEach { if (on) db.categoryDao().assign(AppCategoryEntity(it.key, categoryId)) else db.categoryDao().unassign(it.key, categoryId) }
    }

    // ---------- Search ----------
    val query = MutableStateFlow("")
    private val contactsTick = MutableStateFlow(0)
    fun contactsPermissionChanged() { contactsTick.value++ }
    fun hasContactsPermission() = searchEngine.hasContactsPermission()

    val results: StateFlow<List<SearchResult>> = combine(query.debounce(80), apps, settings, contactsTick) { q, a, s, _ -> Triple(q, a, s) }
        .mapLatest { (q, a, s) -> if (s == null) emptyList() else searchEngine.search(q, a, s) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun onResult(r: SearchResult) {
        val q = query.value.trim()
        if (cur.searchHistory && q.isNotEmpty() && r.kind != ResultKind.HISTORY) {
            viewModelScope.launch { db.historyDao().upsert(SearchHistoryEntity(q, System.currentTimeMillis())) }
        }
        when (r.kind) {
            ResultKind.APP -> r.app?.let { launchApp(it) }
            ResultKind.CALC -> {
                val cm = ctx.getSystemService(ClipboardManager::class.java)
                cm?.setPrimaryClip(ClipData.newPlainText("result", r.payload ?: ""))
                toast("Copied ${r.payload}")
            }
            ResultKind.CONTACT -> startSafe(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + r.payload)))
            ResultKind.SETTING -> startSafe(Intent(r.payload))
            ResultKind.HISTORY -> query.value = r.payload ?: ""
            ResultKind.WEB -> startSafe(Intent(Intent.ACTION_VIEW, Uri.parse(r.payload)))
        }
    }
    fun messageContact(number: String) = startSafe(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")))
    val historyList = MutableStateFlow<List<String>>(emptyList())
    fun loadHistory() = viewModelScope.launch { historyList.value = if (cur.searchHistory) db.historyDao().recent(8).map { it.query } else emptyList() }
    fun clearSearchHistory() = viewModelScope.launch { db.historyDao().clear(); historyList.value = emptyList(); toast("Search history cleared") }

    private fun startSafe(i: Intent) {
        try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { toast("No app can handle this action") }
    }
    fun openUrl(url: String) = startSafe(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    // ---------- Home workspace ----------
    val homeItems: StateFlow<List<HomeItemEntity>> = db.homeDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val mutex = Mutex()
    private val undoStack = ArrayDeque<List<HomeItemEntity>>()
    private val redoStack = ArrayDeque<List<HomeItemEntity>>()
    val canUndo = MutableStateFlow(false)
    val canRedo = MutableStateFlow(false)
    private fun syncUndo() { canUndo.value = undoStack.isNotEmpty(); canRedo.value = redoStack.isNotEmpty() }

    private fun mutate(block: suspend () -> Unit) {
        viewModelScope.launch {
            mutex.withLock {
                val before = db.homeDao().getAll()
                block()
                if (db.homeDao().getAll() != before) {
                    undoStack.addLast(before)
                    if (undoStack.size > 30) undoStack.removeFirst()
                    redoStack.clear()
                    syncUndo()
                }
            }
        }
    }

    fun undo() = viewModelScope.launch {
        mutex.withLock {
            val snap = undoStack.removeLastOrNull() ?: return@withLock
            redoStack.addLast(db.homeDao().getAll())
            db.homeDao().replaceAll(snap); syncUndo()
        }
    }
    fun redo() = viewModelScope.launch {
        mutex.withLock {
            val snap = redoStack.removeLastOrNull() ?: return@withLock
            undoStack.addLast(db.homeDao().getAll())
            db.homeDao().replaceAll(snap); syncUndo()
        }
    }

    private fun editable(): Boolean {
        if (cur.locked) { toast("Home screen is locked"); return false }
        return true
    }

    fun addAppToHome(app: AppInfo) {
        if (!editable()) return
        mutate {
            val s = cur
            val spot = Workspace.firstFree(db.homeDao().getAll(), s.pageCount, s.rows, s.cols)
            if (spot == null) toast("Home screen is full")
            else db.homeDao().insert(HomeItemEntity(container = Container.DESKTOP, page = spot.first, cellX = spot.second, cellY = spot.third, type = ItemType.APP, component = app.key))
        }
    }

    fun addAppToDock(app: AppInfo) {
        if (!editable()) return
        mutate {
            val slot = Workspace.freeDockSlot(db.homeDao().getAll(), 0)
            if (slot == null) toast("Dock is full")
            else db.homeDao().insert(HomeItemEntity(container = Container.DOCK, cellX = slot, type = ItemType.APP, component = app.key))
        }
    }

    fun addWebShortcut(title: String, url: String) {
        if (!editable() || title.isBlank() || url.isBlank()) return
        val fixed = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        mutate {
            val s = cur
            val spot = Workspace.firstFree(db.homeDao().getAll(), s.pageCount, s.rows, s.cols)
            if (spot == null) toast("Home screen is full")
            else db.homeDao().insert(HomeItemEntity(container = Container.DESKTOP, page = spot.first, cellX = spot.second, cellY = spot.third, type = ItemType.SHORTCUT, title = title.trim(), extra = fixed))
        }
    }

    fun openItem(item: HomeItemEntity) {
        when (item.type) {
            ItemType.APP -> appByKey.value[item.component]?.let { launchApp(it) } ?: toast("App not available")
            ItemType.SHORTCUT -> item.extra?.let { openUrl(it) }
            ItemType.FOLDER -> openFolderId = item.id
        }
    }

    /** Drop an item (or move it) into a desktop cell or dock slot. Never loses or duplicates the item. */
    fun placeItem(id: Long, container: String, page: Int, x: Int, y: Int) {
        if (!editable()) return
        mutate {
            val s = cur
            val items = db.homeDao().getAll()
            val item = items.find { it.id == id } ?: return@mutate
            if (container == Container.DESKTOP && (x !in 0 until s.cols || y !in 0 until s.rows)) return@mutate
            if (container == Container.DOCK && x !in 0 until Workspace.DOCK_SLOTS) return@mutate
            val occ = Workspace.occupant(items, container, page, x, y, id)
            fun moved(px: Int, py: Int) = item.copy(container = container, page = if (container == Container.DOCK) 0 else page, cellX = px, cellY = py, parentId = null)
            when {
                occ == null -> db.homeDao().update(moved(x, y))
                occ.type == ItemType.FOLDER && item.type == ItemType.APP ->
                    db.homeDao().update(item.copy(container = Container.FOLDER, parentId = occ.id, page = 0, cellX = 0, cellY = 0))
                occ.type == ItemType.APP && item.type == ItemType.APP -> {
                    val fid = db.homeDao().insert(HomeItemEntity(container = occ.container, page = occ.page, cellX = occ.cellX, cellY = occ.cellY, type = ItemType.FOLDER, title = "Folder"))
                    db.homeDao().update(occ.copy(container = Container.FOLDER, parentId = fid, page = 0, cellX = 0, cellY = 0))
                    db.homeDao().update(item.copy(container = Container.FOLDER, parentId = fid, page = 0, cellX = 0, cellY = 0))
                }
                container == Container.DOCK -> {
                    val slot = Workspace.freeDockSlot(items, x, id)
                    if (slot != null) db.homeDao().update(moved(slot, 0))
                }
                else -> {
                    val near = Workspace.freeCellNear(items, page, x, y, s.rows, s.cols, id)
                    if (near != null) db.homeDao().update(moved(near.first, near.second))
                }
            }
        }
    }

    fun removeItem(id: Long) {
        if (!editable()) return
        mutate {
            val items = db.homeDao().getAll()
            val item = items.find { it.id == id } ?: return@mutate
            if (item.type == ItemType.FOLDER) db.homeDao().deleteWithChildren(id) else db.homeDao().delete(id)
            val pid = item.parentId
            if (pid != null && Workspace.folderChildren(db.homeDao().getAll(), pid).isEmpty()) {
                db.homeDao().delete(pid)
                if (openFolderId == pid) openFolderId = null
            }
        }
    }

    fun removeFromFolder(id: Long) {
        if (!editable()) return
        mutate {
            val s = cur
            val items = db.homeDao().getAll()
            val item = items.find { it.id == id } ?: return@mutate
            val spot = Workspace.firstFree(items, s.pageCount, s.rows, s.cols)
            if (spot == null) { toast("Home screen is full"); return@mutate }
            db.homeDao().update(item.copy(container = Container.DESKTOP, parentId = null, page = spot.first, cellX = spot.second, cellY = spot.third))
            val pid = item.parentId
            if (pid != null && Workspace.folderChildren(db.homeDao().getAll(), pid).isEmpty()) {
                db.homeDao().delete(pid); openFolderId = null
            }
        }
    }

    fun renameFolder(id: Long, name: String) {
        if (name.isBlank()) return
        mutate { db.homeDao().getAll().find { it.id == id }?.let { db.homeDao().update(it.copy(title = name.trim())) } }
    }

    /** Dissolves a folder, moving its apps back to the home screen. Aborts if there is no room. */
    fun deleteFolder(id: Long) {
        if (!editable()) return
        mutate {
            val s = cur
            val items = db.homeDao().getAll()
            val children = Workspace.folderChildren(items, id)
            var list = items.filter { it.id != id && it !in children }
            val placed = ArrayList<HomeItemEntity>()
            for (c in children) {
                val spot = Workspace.firstFree(list + placed, s.pageCount, s.rows, s.cols)
                if (spot == null) { toast("Not enough space to dissolve folder"); return@mutate }
                placed += c.copy(container = Container.DESKTOP, parentId = null, page = spot.first, cellX = spot.second, cellY = spot.third)
            }
            db.homeDao().replaceAll(list + placed)
            if (openFolderId == id) openFolderId = null
        }
    }

    fun addPage() { if (editable()) set(Keys.pageCount, (cur.pageCount + 1).coerceAtMost(10)) }
    fun removeLastPage() {
        val s = cur
        if (!editable() || s.pageCount <= 1) return
        viewModelScope.launch {
            if (homeItems.value.any { it.container == Container.DESKTOP && it.page >= s.pageCount - 1 }) toast("Last page is not empty")
            else store.set(Keys.pageCount, s.pageCount - 1)
        }
    }

    fun setGrid(rows: Int, cols: Int) {
        mutate {
            val s = cur
            val list = db.homeDao().getAll().toMutableList()
            var pages = s.pageCount
            for (i in list.indices) {
                val it = list[i]
                if (it.container == Container.DESKTOP && it.parentId == null && (it.cellX >= cols || it.cellY >= rows)) {
                    var spot = Workspace.firstFree(list.filterIndexed { j, _ -> j != i }, pages, rows, cols)
                    while (spot == null) { pages++; spot = Workspace.firstFree(list.filterIndexed { j, _ -> j != i }, pages, rows, cols) }
                    list[i] = it.copy(page = spot.first, cellX = spot.second, cellY = spot.third)
                }
            }
            db.homeDao().replaceAll(list)
            store.set(Keys.rows, rows); store.set(Keys.cols, cols); store.set(Keys.pageCount, pages)
        }
    }

    fun clearWorkspace() { mutate { db.homeDao().clear() } }

    // ---------- Layouts & migration ----------
    fun switchLayout(mode: LayoutMode) {
        val s = cur
        if (mode == s.layout) return
        viewModelScope.launch {
            migrateFor(mode)
            store.set(Keys.previousLayout, s.layout.name)
            store.set(Keys.layout, mode.name)
        }
    }

    fun restorePreviousLayout() {
        val prev = cur.previousLayout ?: return
        viewModelScope.launch {
            val now = cur.layout
            migrateFor(prev)
            store.set(Keys.layout, prev.name)
            store.set(Keys.previousLayout, now.name)
        }
    }

    /** Fills the target layout's data from the shared workspace only when it is empty; never overwrites. */
    private suspend fun migrateFor(target: LayoutMode) {
        mutex.withLock {
            val items = db.homeDao().getAll()
            val favs = db.favoriteDao().getAll()
            val map = appByKey.value
            if ((target == LayoutMode.MINIMAL || target == LayoutMode.HYBRID || target == LayoutMode.SMART) && favs.isEmpty()) {
                val seed = items.filter { it.type == ItemType.APP && it.container != Container.FOLDER && it.component in map }
                    .sortedBy { if (it.container == Container.DOCK) 0 else 1 }
                    .mapNotNull { it.component }.distinct().take(6)
                seed.forEachIndexed { i, k -> db.favoriteDao().upsert(FavoriteEntity(k, i)) }
            }
            if ((target == LayoutMode.CLASSIC || target == LayoutMode.HYBRID) && items.none { it.container == Container.DESKTOP || it.container == Container.DOCK }) {
                val s = cur
                val seedApps = db.favoriteDao().getAll().mapNotNull { map[it.key] }
                seedApps.forEachIndexed { i, a ->
                    if (i < Workspace.DOCK_SLOTS) db.homeDao().insert(HomeItemEntity(container = Container.DOCK, cellX = i, type = ItemType.APP, component = a.key))
                    else Workspace.firstFree(db.homeDao().getAll(), s.pageCount, s.rows, s.cols)?.let { sp ->
                        db.homeDao().insert(HomeItemEntity(container = Container.DESKTOP, page = sp.first, cellX = sp.second, cellY = sp.third, type = ItemType.APP, component = a.key))
                    }
                }
            }
        }
    }

    /** Resets only per-layout appearance settings; apps, folders and favorites stay intact. */
    fun resetLayoutSettings(mode: LayoutMode) = viewModelScope.launch {
        val keys: List<Preferences.Key<*>> = when (mode) {
            LayoutMode.MINIMAL -> listOf(Keys.minimalFontSp, Keys.minimalShowIcons, Keys.minimalIconDp, Keys.minimalSpacingDp, Keys.minimalShowClock, Keys.minimalShowDate, Keys.minimal24h)
            LayoutMode.CLASSIC, LayoutMode.HYBRID -> listOf(Keys.iconSizeDp, Keys.showLabels, Keys.labelSizeSp, Keys.cellPaddingDp, Keys.screenPaddingDp)
            LayoutMode.SMART -> listOf(Keys.smartColumns, Keys.autoCategorize)
        }
        keys.forEach { store.remove(it) }
        toast("${mode.title} settings reset")
    }

    fun resetAllSettings() = viewModelScope.launch { store.resetAppearance(); toast("Settings reset") }

    // ---------- Onboarding ----------
    fun finishOnboarding(layout: LayoutMode) = viewModelScope.launch {
        store.set(Keys.layout, layout.name)
        seedDefaults()
        migrateFor(layout)
        store.set(Keys.onboardingDone, true)
    }

    private suspend fun seedDefaults() {
        if (db.homeDao().getAll().isNotEmpty() || db.favoriteDao().count() > 0) return
        val pm = ctx.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        )
        // wait briefly for the first app scan
        var tries = 0
        while (apps.value.isEmpty() && tries++ < 20) kotlinx.coroutines.delay(100)
        val picked = LinkedHashSet<String>()
        for (i in intents) {
            val pkg = pm.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName ?: continue
            if (pkg == "android") continue
            apps.value.firstOrNull { it.packageName == pkg }?.let { picked += it.key }
        }
        picked.forEachIndexed { idx, k ->
            db.homeDao().insert(HomeItemEntity(container = Container.DOCK, cellX = idx, type = ItemType.APP, component = k))
            db.favoriteDao().upsert(FavoriteEntity(k, idx))
        }
    }
}
