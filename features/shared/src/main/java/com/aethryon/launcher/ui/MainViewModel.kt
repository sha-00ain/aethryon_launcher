package com.aethryon.launcher.ui

import android.app.Activity
import android.content.ContentUris
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.CalendarContract
import androidx.compose.runtime.mutableFloatStateOf
import com.aethryon.launcher.feature.*
import com.aethryon.launcher.perf.PerfMonitor
import com.aethryon.launcher.data.system.EventInfo
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.provider.Settings
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import com.aethryon.launcher.data.notif.NotifItem
import com.aethryon.launcher.data.notif.NotificationStore
import com.aethryon.launcher.data.widgets.WidgetManager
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

enum class Overlay {
    NONE, DRAWER, SEARCH, SETTINGS, LAYOUTS, HIDDEN_APPS, CATEGORIES, QUICK_PANEL, WIDGET_PANEL,
    WIDGET_PICKER, WIDGETS_SETTINGS, GESTURES, SHORTCUTS, NOTIFICATIONS, SEARCH_SETTINGS,
    THEMES, ICONS, ANIMATIONS, SMART, PRODUCTIVITY, DASHBOARD, PROFILES, PRIVACY, BACKUP, PERFORMANCE, ADVANCED, ABOUT
}

interface AuthUi { fun authenticate(title: String, onResult: (Boolean) -> Unit) }

interface WidgetUi {
    fun requestBind(id: Int, provider: ComponentName)
    fun requestConfigure(id: Int)
}

data class PendingWidget(
    val id: Int, val provider: ComponentName, val target: String, val targetId: Long,
    val spanX: Int, val spanY: Int, val replaceItemId: Long?
)

data class BadgeStyle(val pos: String, val size: Int, val color: Long)

data class CategorySection(val id: Long?, val name: String, val apps: List<AppInfo>)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val repo: AppRepository,
    private val store: SettingsStore,
    private val db: AethryonDatabase,
    private val searchEngine: SearchEngine,
    val widgets: WidgetManager,
    private val notifStore: NotificationStore,
    val themes: ThemeManager,
    val icons: IconController,
    val smart: SmartManager,
    val productivity: ProductivityManager,
    val profiles: ProfileManager,
    val backup: BackupManager,
    val perf: PerfMonitor,
    private val messenger: Messenger,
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
    var aliasApp by mutableStateOf<AppInfo?>(null)
    var customizeApp by mutableStateOf<AppInfo?>(null)
    var selection by mutableStateOf(setOf<String>())
    val toasts get() = messenger.toasts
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

    val apps: StateFlow<List<AppInfo>> = combine(
        allApps, hiddenKeys, settings, db.categoryDao().observeAssignments(), db.categoryDao().observeCategories()
    ) { a, h, s, asg, cats ->
        var list = a.filter { it.key !in h }
        val allowed = s?.profileCategories ?: emptySet()
        if (allowed.isNotEmpty()) {
            val names = cats.associate { it.id to it.name }
            val byApp = asg.groupBy { it.key }
            list = list.filter { app ->
                val mine = byApp[app.key].orEmpty().mapNotNull { names[it.categoryId] }
                val cat = if (mine.isNotEmpty()) mine else listOf(if (s?.autoCategorize == false) "Uncategorized" else CategoryEngine.auto(app))
                cat.any { it in allowed }
            }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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
        apps, db.categoryDao().observeCategories(), db.categoryDao().observeAssignments(), settings, stats
    ) { a, cats, assigns, s, st ->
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
        val customSections = cats.map { CategorySection(it.id, it.name, custom[it.id].orEmpty()) }
        val autoSections = auto.map { (n, l) -> CategorySection(null, n, l) }
        if (s?.smartCategorySort == true) {
            val cnt = st.associate { it.key to it.count }
            customSections + autoSections.sortedByDescending { sec -> sec.apps.sumOf { cnt[it.key] ?: 0 } }
        } else customSections + autoSections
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

    private fun record(app: AppInfo) = viewModelScope.launch { smart.record(app.key, cur) }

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
        .mapLatest { (q, a, s) ->
            if (s == null) emptyList() else {
                val t0 = SystemClock.elapsedRealtime()
                val r = searchEngine.search(q, a, s)
                perf.lastSearchMs = SystemClock.elapsedRealtime() - t0
                r
            }
        }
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
            ResultKind.SHORTCUT -> runShortcut("ashortcut:" + r.payload)
            ResultKind.FILE -> startSafe(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(r.payload), r.extra ?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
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
            val slot = Workspace.freeDockSlot(db.homeDao().getAll(), 0, slots = cur.dockSlots)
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
            ItemType.SHORTCUT -> item.extra?.let { runShortcut(it) }
            ItemType.FOLDER -> {
                val first = if (cur.coverFolders) Workspace.folderChildren(homeItems.value, item.id).firstOrNull()?.component?.let { appByKey.value[it] } else null
                if (first != null) launchApp(first) else openFolderId = item.id
            }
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
            if (container == Container.DOCK && x !in 0 until cur.dockSlots) return@mutate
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
                    val slot = Workspace.freeDockSlot(items, x, id, cur.dockSlots)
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
            when (item.type) {
                ItemType.FOLDER -> db.homeDao().deleteWithChildren(id)
                ItemType.WIDGET_STACK -> {
                    Workspace.stackMembers(items, id).forEach { widgets.delete(it.widgetId) }
                    db.homeDao().deleteWithChildren(id)
                }
                ItemType.WIDGET -> { widgets.delete(item.widgetId); db.homeDao().delete(id) }
                else -> db.homeDao().delete(id)
            }
            val pid = item.parentId
            if (pid != null) {
                val rest = db.homeDao().getAll()
                val parent = rest.find { it.id == pid }
                if (parent != null) {
                    val kids = if (parent.type == ItemType.FOLDER) Workspace.folderChildren(rest, pid) else Workspace.stackMembers(rest, pid)
                    if (kids.isEmpty()) { db.homeDao().delete(pid); if (openFolderId == pid) openFolderId = null }
                }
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
                val cur0 = list[i]
                if (cur0.container != Container.DESKTOP || cur0.parentId != null) continue
                val sx = minOf(cur0.spanX, cols); val sy = minOf(cur0.spanY, rows)
                if (cur0.cellX + sx > cols || cur0.cellY + sy > rows || sx != cur0.spanX || sy != cur0.spanY) {
                    val others = list.filterIndexed { j, _ -> j != i }
                    var spot = Workspace.firstFreeRect(others, 0, pages, sx, sy, rows, cols)
                    while (spot == null) { pages++; spot = Workspace.firstFreeRect(others, 0, pages, sx, sy, rows, cols) }
                    list[i] = cur0.copy(page = spot.first, cellX = spot.second, cellY = spot.third, spanX = sx, spanY = sy)
                }
            }
            db.homeDao().replaceAll(list)
            store.set(Keys.rows, rows); store.set(Keys.cols, cols); store.set(Keys.pageCount, pages)
        }
    }

    /** Changes the number of dock slots; dock items that no longer fit move to the first free home cell. */
    fun setDockSlots(n: Int) {
        mutate {
            val s = cur
            val list = db.homeDao().getAll().toMutableList()
            for (i in list.indices) {
                val it0 = list[i]
                if (it0.container == Container.DOCK && it0.cellX >= n) {
                    val spot = Workspace.firstFree(list.filterIndexed { j, _ -> j != i }, s.pageCount, s.rows, s.cols)
                    if (spot != null) list[i] = it0.copy(container = Container.DESKTOP, page = spot.first, cellX = spot.second, cellY = spot.third)
                }
            }
            db.homeDao().replaceAll(list)
            store.set(Keys.dockSlots, n)
        }
    }

    fun voiceSearch() = startSafe(Intent(Intent.ACTION_VOICE_COMMAND))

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
                    if (i < cur.dockSlots) db.homeDao().insert(HomeItemEntity(container = Container.DOCK, cellX = i, type = ItemType.APP, component = a.key))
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
        profiles.seedPresets()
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

    // ======================= Gestures =======================
    val gestureMap: StateFlow<Map<GestureType, String>> =
        settings.map { GestureEngine.resolve(it?.gestures ?: emptyMap()) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, GestureEngine.defaults)
    val pageCommands = MutableSharedFlow<Int>(extraBufferCapacity = 2)
    var currentPage by mutableIntStateOf(0)

    fun actionFor(t: GestureType): String = gestureMap.value[t] ?: GestureEngine.NONE
    fun appLabelOf(key: String): String? = appByKey.value[key]?.label

    fun setGesture(t: GestureType, action: String) {
        viewModelScope.launch {
            val m = cur.gestures.toMutableMap()
            if (action == GestureEngine.defaults[t]) m.remove(t.name) else m[t.name] = action
            store.set(Keys.gestures, GestureEngine.encode(m))
        }
    }
    fun restoreGestureDefaults() { viewModelScope.launch { store.remove(Keys.gestures); toast("Gestures restored") } }

    /** Returns true when an action was assigned and executed. */
    fun perform(t: GestureType, item: HomeItemEntity? = null): Boolean {
        val a = actionFor(t)
        if (a == GestureEngine.NONE) return false
        runAction(a, item)
        haptic.tryEmit(Unit)
        return true
    }

    fun runAction(action: String, item: HomeItemEntity? = null) {
        val (kind, arg) = GestureEngine.parts(action)
        when (kind) {
            "OPEN_DRAWER" -> overlay = Overlay.DRAWER
            "OPEN_SEARCH" -> overlay = Overlay.SEARCH
            "OPEN_SETTINGS" -> overlay = Overlay.SETTINGS
            "OPEN_QUICK_PANEL" -> overlay = Overlay.QUICK_PANEL
            "OPEN_WIDGET_PANEL" -> overlay = Overlay.WIDGET_PANEL
            "OPEN_DASHBOARD" -> overlay = Overlay.DASHBOARD
            "OPEN_LAYOUTS" -> overlay = Overlay.LAYOUTS
            "HOME_MENU" -> homeMenu = true
            "OPEN_NOTIFICATIONS" -> expandNotifications()
            "NEXT_PAGE" -> pageCommands.tryEmit(1)
            "PREV_PAGE" -> pageCommands.tryEmit(-1)
            "ITEM_MENU" -> item?.let { homeItemMenu = it }
            "OPEN_ITEM" -> item?.let { if (it.type == ItemType.FOLDER) openFolderId = it.id else openItem(it) }
            "APP" -> appByKey.value[arg]?.let { launchApp(it) } ?: toast("App not available")
            "URL" -> openUrl(arg)
            "SYS" -> startSafe(Intent(arg))
            "SHORTCUT" -> runShortcut("ashortcut:$arg")
            "LAYOUT" -> LayoutMode.values().firstOrNull { it.name == arg }?.let { switchLayout(it) }
            "FOLDER" -> arg.toLongOrNull()?.let { openFolderId = it }
            else -> {}
        }
    }

    /** Uses the platform status-bar service; not part of the public SDK, so it can fail on some devices. */
    private fun expandNotifications() {
        try {
            val sbs = ctx.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(sbs)
        } catch (e: Exception) { toast("Opening the notification panel is not supported on this device") }
    }

    // ======================= Shortcuts =======================
    fun runShortcut(extra: String) {
        when {
            extra.startsWith("http") -> openUrl(extra)
            extra.startsWith("sys:") -> startSafe(Intent(extra.removePrefix("sys:")))
            extra.startsWith("ashortcut:") -> {
                val p = extra.removePrefix("ashortcut:").split("|", limit = 2)
                val info = repo.findShortcut(p[0], p.getOrElse(1) { "" })
                if (info == null || !repo.startShortcut(info)) toast("Shortcut unavailable. Aethryon must be the default launcher.")
            }
            extra.startsWith("aaction:") -> {
                val p = extra.removePrefix("aaction:").split("|", limit = 2)
                val app = appByKey.value[p.getOrElse(1) { "" }]
                if (app == null) toast("App not available")
                else when (p[0]) { "info" -> openAppInfo(app); "notif" -> repo.appNotificationSettings(app.packageName) }
            }
        }
    }

    fun addShortcutItem(title: String, extra: String) {
        if (!editable() || title.isBlank()) return
        mutate {
            val s = cur
            val spot = Workspace.firstFree(db.homeDao().getAll(), s.pageCount, s.rows, s.cols)
            if (spot == null) toast("Home screen is full")
            else db.homeDao().insert(HomeItemEntity(container = Container.DESKTOP, page = spot.first, cellX = spot.second, cellY = spot.third, type = ItemType.SHORTCUT, title = title.trim(), extra = extra))
        }
    }

    // ======================= Widgets =======================
    var widgetUi: WidgetUi? = null
    var pendingWidget: PendingWidget? = null
    var pickerTarget by mutableStateOf("HOME")
    var pickerTargetId by mutableLongStateOf(0L)
    var widgetEditItem by mutableStateOf<HomeItemEntity?>(null)
    var widgetStyleItem by mutableStateOf<HomeItemEntity?>(null)
    var widgetEditId by mutableStateOf<Long?>(null)

    fun openWidgetPicker(target: String, targetId: Long = 0) {
        pickerTarget = target; pickerTargetId = targetId; overlay = Overlay.WIDGET_PICKER
    }

    fun addWidget(info: AppWidgetProviderInfo) {
        if (target() == "HOME" && !editable()) return
        cancelPending(null)
        val id = widgets.allocate()
        val (sx, sy) = widgets.defaultSpan(info)
        pendingWidget = PendingWidget(id, info.provider, pickerTarget, pickerTargetId, sx.coerceAtMost(cur.cols), sy.coerceAtMost(cur.rows), null)
        overlay = Overlay.NONE
        beginBind(id, info.provider)
    }

    private fun target() = pickerTarget

    fun rebindWidget(item: HomeItemEntity) {
        val provider = item.component?.let { ComponentName.unflattenFromString(it) }
        if (provider == null) { toast("Widget provider unknown"); return }
        cancelPending(null)
        val id = widgets.allocate()
        pendingWidget = PendingWidget(id, provider, "HOME", 0, item.spanX, item.spanY, item.id)
        beginBind(id, provider)
    }

    private fun beginBind(id: Int, provider: ComponentName) {
        if (widgets.bindIfAllowed(id, provider)) { afterBind(); return }
        val ui = widgetUi
        if (ui == null) cancelPending("Can't ask for widget permission right now") else ui.requestBind(id, provider)
    }

    private fun afterBind() {
        val p = pendingWidget ?: return
        val info = widgets.info(p.id)
        if (info == null) { cancelPending("Widget is not available"); return }
        if (info.configure != null) {
            val ui = widgetUi
            if (ui == null) cancelPending(null) else ui.requestConfigure(p.id)
        } else finishWidget()
    }

    fun onWidgetResult(requestCode: Int, resultCode: Int) {
        if (pendingWidget == null) return
        when (requestCode) {
            REQ_BIND -> if (resultCode == Activity.RESULT_OK) afterBind() else cancelPending("Widget permission was denied")
            REQ_CONFIG -> if (resultCode == Activity.RESULT_OK) finishWidget() else cancelPending(null)
        }
    }

    private fun cancelPending(msg: String?) {
        pendingWidget?.let { widgets.delete(it.id) }
        pendingWidget = null
        msg?.let { toast(it) }
    }

    private fun finishWidget() {
        val p = pendingWidget ?: return
        pendingWidget = null
        mutate {
            val s = cur
            val items = db.homeDao().getAll()
            val provider = p.provider.flattenToString()
            if (p.replaceItemId != null) {
                val old = items.find { it.id == p.replaceItemId }
                if (old != null) { widgets.delete(old.widgetId); db.homeDao().update(old.copy(widgetId = p.id, component = provider)) } else widgets.delete(p.id)
                return@mutate
            }
            when (p.target) {
                "PANEL" -> {
                    val sec = p.targetId.toInt()
                    val n = items.count { it.container == Container.PANEL && it.page == sec }
                    db.homeDao().insert(HomeItemEntity(container = Container.PANEL, page = sec, cellY = n, type = ItemType.WIDGET, component = provider, widgetId = p.id, spanY = maxOf(2, p.spanY)))
                }
                "STACK" -> db.homeDao().insert(HomeItemEntity(container = Container.STACK, parentId = p.targetId, type = ItemType.WIDGET, component = provider, widgetId = p.id))
                else -> {
                    val spot = Workspace.firstFreeRect(items, currentPage.coerceIn(0, s.pageCount - 1), s.pageCount, p.spanX, p.spanY, s.rows, s.cols)
                    if (spot == null) { widgets.delete(p.id); toast("No room on the home screen") }
                    else db.homeDao().insert(HomeItemEntity(container = Container.DESKTOP, page = spot.first, cellX = spot.second, cellY = spot.third, type = ItemType.WIDGET, component = provider, widgetId = p.id, spanX = p.spanX, spanY = p.spanY))
                }
            }
        }
    }

    fun makeStack(id: Long) {
        if (!editable()) return
        mutate {
            val w = db.homeDao().getAll().find { it.id == id } ?: return@mutate
            if (w.container != Container.DESKTOP || w.type != ItemType.WIDGET) { toast("Only home screen widgets can be stacked"); return@mutate }
            val sid = db.homeDao().insert(w.copy(id = 0, type = ItemType.WIDGET_STACK, component = null, widgetId = -1, title = "0", extra = null))
            db.homeDao().update(w.copy(container = Container.STACK, parentId = sid, page = 0, cellX = 0, cellY = 0, spanX = 1, spanY = 1))
        }
    }

    fun cycleStack(stackId: Long, delta: Int) {
        viewModelScope.launch {
            mutex.withLock {
                val items = db.homeDao().getAll()
                val st = items.find { it.id == stackId } ?: return@withLock
                val n = Workspace.stackMembers(items, stackId).size
                if (n < 2) return@withLock
                val idx = Math.floorMod((st.title?.toIntOrNull() ?: 0) + delta, n)
                db.homeDao().update(st.copy(title = idx.toString()))
            }
        }
    }

    fun moveWidget(id: Long, dx: Int, dy: Int) {
        if (!editable()) return
        mutate {
            val s = cur
            val items = db.homeDao().getAll()
            val w = items.find { it.id == id } ?: return@mutate
            if (w.container == Container.PANEL) {
                val sec = items.filter { it.container == Container.PANEL && it.page == w.page }.sortedBy { it.cellY }
                val i = sec.indexOfFirst { it.id == id }
                val o = sec.getOrNull(i + dy) ?: return@mutate
                db.homeDao().update(w.copy(cellY = o.cellY)); db.homeDao().update(o.copy(cellY = w.cellY))
            } else if (Workspace.fits(items, w.page, w.cellX + dx, w.cellY + dy, w.spanX, w.spanY, s.rows, s.cols, w.id)) {
                db.homeDao().update(w.copy(cellX = w.cellX + dx, cellY = w.cellY + dy))
            } else toast("No room in that direction")
        }
    }

    fun resizeWidget(id: Long, dsx: Int, dsy: Int) {
        if (!editable()) return
        mutate {
            val s = cur
            val items = db.homeDao().getAll()
            val w = items.find { it.id == id } ?: return@mutate
            if (w.container == Container.PANEL) {
                db.homeDao().update(w.copy(spanY = (w.spanY + dsy).coerceIn(1, 8)))
                return@mutate
            }
            val infoItem = if (w.type == ItemType.WIDGET_STACK) Workspace.stackMembers(items, w.id).firstOrNull() else w
            val info = infoItem?.let { widgets.info(it.widgetId) }
            if (info != null && !widgets.isResizable(info)) { toast("This widget can't be resized"); return@mutate }
            val (minX, minY) = info?.let { widgets.minSpan(it) } ?: (1 to 1)
            val nx = (w.spanX + dsx).coerceIn(minOf(minX, w.spanX), s.cols)
            val ny = (w.spanY + dsy).coerceIn(minOf(minY, w.spanY), s.rows)
            if (Workspace.fits(items, w.page, w.cellX, w.cellY, nx, ny, s.rows, s.cols, w.id)) db.homeDao().update(w.copy(spanX = nx, spanY = ny))
            else toast("No room to resize")
        }
    }

    /** Drag-to-move result: absolute target cell, validated against the grid and other items. */
    fun moveWidgetTo(id: Long, x: Int, y: Int) {
        if (!editable()) return
        mutate {
            val s = cur
            val items = db.homeDao().getAll()
            val w = items.find { it.id == id } ?: return@mutate
            if (w.container != Container.DESKTOP) return@mutate
            val nx = x.coerceIn(0, (s.cols - w.spanX).coerceAtLeast(0)); val ny = y.coerceIn(0, (s.rows - w.spanY).coerceAtLeast(0))
            if (nx == w.cellX && ny == w.cellY) return@mutate
            if (Workspace.fits(items, w.page, nx, ny, w.spanX, w.spanY, s.rows, s.cols, w.id)) db.homeDao().update(w.copy(cellX = nx, cellY = ny))
            else toast("No room there")
        }
    }

    /** Drag-to-resize result: absolute target span, limited by the provider's minimum and the grid. */
    fun resizeWidgetTo(id: Long, sx: Int, sy: Int) {
        if (!editable()) return
        mutate {
            val s = cur
            val items = db.homeDao().getAll()
            val w = items.find { it.id == id } ?: return@mutate
            if (w.container != Container.DESKTOP) return@mutate
            val infoItem = if (w.type == ItemType.WIDGET_STACK) Workspace.stackMembers(items, w.id).firstOrNull() else w
            val info = infoItem?.let { widgets.info(it.widgetId) }
            if (info != null && !widgets.isResizable(info)) { toast("This widget can't be resized"); return@mutate }
            val (minX, minY) = info?.let { widgets.minSpan(it) } ?: (1 to 1)
            val nx = sx.coerceIn(minOf(minX, w.spanX), s.cols); val ny = sy.coerceIn(minOf(minY, w.spanY), s.rows)
            if (nx == w.spanX && ny == w.spanY) return@mutate
            if (Workspace.fits(items, w.page, w.cellX, w.cellY, nx, ny, s.rows, s.cols, w.id)) db.homeDao().update(w.copy(spanX = nx, spanY = ny))
            else toast("No room to resize")
        }
    }

    fun updateWidgetStyle(id: Long, style: WidgetStyle) {
        mutate { db.homeDao().getAll().find { it.id == id }?.let { db.homeDao().update(it.copy(extra = style.encode())) } }
    }

    fun addPanelSection() { set(Keys.panelSections, (cur.panelSections + 1).coerceAtMost(6)) }
    fun removePanelSection() {
        val n = cur.panelSections
        if (n <= 1) return
        if (homeItems.value.any { it.container == Container.PANEL && it.page >= n - 1 }) toast("Last section is not empty")
        else set(Keys.panelSections, n - 1)
    }

    // ======================= Notifications =======================
    val notifications: StateFlow<List<NotifItem>> = combine(notifStore.items, settings) { items, s ->
        if (s == null || s.notifMode == NotifMode.OFF) emptyList() else items.filter { !it.ongoing && it.pkg !in s.notifDisabledApps }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notifCounts: StateFlow<Map<String, Int>> = notifications.map { l ->
        l.groupBy { it.pkg }.mapValues { (_, v) -> v.count { !it.summary }.coerceAtLeast(1) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val notifMode: StateFlow<NotifMode> = settings.map { it?.notifMode ?: NotifMode.DOT }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NotifMode.DOT)
    val notifConnected: StateFlow<Boolean> = notifStore.connected
    var notifAccess by mutableStateOf(false)
    var systemAnimScale by mutableFloatStateOf(1f)
    fun refreshPermissions() {
        notifAccess = notifStore.accessGranted(); permissionTick.value++; smartTick.value++
        systemAnimScale = try { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) } catch (e: Exception) { 1f }
        val s = settings.value
        if (s != null && s.onboardingDone) { productivity.refresh(s); smart.importUsage(allApps.value, s) }
    }
    private val permissionTick = MutableStateFlow(0)
    val permissionVersion: StateFlow<Int> = permissionTick
    fun dismissNotification(key: String) = notifStore.dismiss(key)
    fun openNotificationAccessSettings() = startSafe(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    fun setNotifEnabled(pkg: String, enabled: Boolean) {
        val disabled = cur.notifDisabledApps.toMutableSet()
        if (enabled) disabled.remove(pkg) else disabled.add(pkg)
        set(Keys.notifDisabledApps, disabled)
    }
    fun openAppNotifSettings(app: AppInfo) { if (!repo.appNotificationSettings(app.packageName)) toast("Notification settings unavailable") }
    fun launchPackage(pkg: String) { apps.value.firstOrNull { it.packageName == pkg }?.let { launchApp(it) } }

    // ======================= Drawer sorting =======================
    val appOrder: StateFlow<Map<String, Int>> = db.orderDao().observe().map { l -> l.associate { it.key to it.position } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun moveCustom(app: AppInfo, delta: Int) {
        viewModelScope.launch {
            val order = appOrder.value
            val list = apps.value.sortedWith(compareBy<AppInfo>({ order[it.key] ?: Int.MAX_VALUE }, { it.label.lowercase() })).toMutableList()
            val i = list.indexOfFirst { it.key == app.key }
            val j = i + delta
            if (i < 0 || j < 0 || j >= list.size) return@launch
            java.util.Collections.swap(list, i, j)
            db.orderDao().upsertAll(list.mapIndexed { idx, a -> AppOrderEntity(a.key, idx) })
        }
    }

    // ======================= Search extras =======================
    val aliases: StateFlow<List<SearchAliasEntity>> = db.searchDao().observeAliases().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val excluded: StateFlow<Set<String>> = db.searchDao().observeExcluded().map { it.toSet() }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val webProviders: StateFlow<List<WebProviderEntity>> = db.searchDao().observeProviders().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun setAlias(app: AppInfo, alias: String) {
        val a = alias.trim().lowercase()
        if (a.isEmpty()) return
        viewModelScope.launch { db.searchDao().setAlias(SearchAliasEntity(a, app.key)) }
    }
    fun deleteAlias(alias: String) { viewModelScope.launch { db.searchDao().deleteAlias(alias) } }
    fun setExcluded(key: String, on: Boolean) {
        viewModelScope.launch { if (on) db.searchDao().exclude(SearchExcludedEntity(key)) else db.searchDao().include(key) }
    }
    fun addWebProvider(name: String, url: String, keyword: String) {
        val u = url.trim()
        if (name.isBlank() || !u.contains("%s") || !(u.startsWith("https://") || u.startsWith("http://"))) { toast("Name and a URL containing %s are required"); return }
        viewModelScope.launch { db.searchDao().addProvider(WebProviderEntity(name = name.trim(), url = u, keyword = keyword.trim().lowercase())) }
    }
    fun deleteWebProvider(id: Long) { viewModelScope.launch { db.searchDao().deleteProvider(id) } }
    fun moveProvider(kind: String, delta: Int) {
        val l = cur.providerOrder.split(',').toMutableList()
        val i = l.indexOf(kind); val j = i + delta
        if (i < 0 || j < 0 || j >= l.size) return
        java.util.Collections.swap(l, i, j)
        set(Keys.providerOrder, l.joinToString(","))
    }
    fun filesPermissions(): Array<String> = searchEngine.filesPermissions()
    fun hasFilesPermission() = searchEngine.hasFilesPermission()
    fun emailContact(email: String) = startSafe(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))

    companion object {
        const val REQ_BIND = 101
        const val REQ_CONFIG = 102
    }

    // ======================= M3/M4 additions =======================
    val haptic = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val badgeStyle: StateFlow<BadgeStyle> = settings.map { BadgeStyle(it?.badgePos ?: "TOP_END", it?.badgeSize ?: 10, it?.badgeColor ?: 0xFFE5484DL) }
        .distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, BadgeStyle("TOP_END", 10, 0xFFE5484DL))
    val iconCfg: StateFlow<IconConfig> = settings.map { it?.icons ?: IconConfig() }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, IconConfig())
    val appContext: Context get() = ctx
    val iconVersion get() = repo.iconVersion
    var settingsPage by mutableStateOf<String?>(null)
    val smartTick = MutableStateFlow(0)

    val suggestions: StateFlow<List<AppInfo>> =
        smart.suggestions(apps, settings.filterNotNull(), smartTick).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val adaptiveFavorites: StateFlow<List<AppInfo>> = combine(suggestions, favorites, settings) { sug, fav, s ->
        if (s?.smartAdaptiveFavorites == true) sug.filter { x -> fav.none { it.key == x.key } }.take(3) else emptyList()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Writes a string-encoded config key (themes, icons, animation). */
    fun update(key: Preferences.Key<String>, value: String) { viewModelScope.launch { store.set(key, value) } }

    val launchStats: StateFlow<List<LaunchStatEntity>> = stats.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    fun openUsageAccessSettings() = startSafe(smart.usage.settingsIntent())
    fun setDashboard(ids: List<String>) { set(Keys.dashboardCards, ids.joinToString(",")) }

    // ---- authentication gate ----
    var authUi: AuthUi? = null
    var authed by mutableStateOf(false)

    fun isProtected(o: Overlay, s: LauncherSettings): Boolean = when (o) {
        Overlay.HIDDEN_APPS -> s.protectHidden
        Overlay.BACKUP -> s.protectBackup
        Overlay.SETTINGS, Overlay.GESTURES, Overlay.SHORTCUTS, Overlay.WIDGETS_SETTINGS, Overlay.NOTIFICATIONS,
        Overlay.SEARCH_SETTINGS, Overlay.THEMES, Overlay.ICONS, Overlay.ANIMATIONS, Overlay.SMART, Overlay.PRODUCTIVITY,
        Overlay.PROFILES, Overlay.PRIVACY, Overlay.PERFORMANCE, Overlay.ADVANCED, Overlay.CATEGORIES, Overlay.LAYOUTS -> s.protectSettings
        else -> false
    }

    fun requestAuth(title: String = "Unlock Aethryon") {
        val ui = authUi
        if (ui == null) { toast("Authentication is not available right now"); return }
        ui.authenticate(title) { ok -> if (ok) authed = true else toast("Not unlocked") }
    }

    // ---- profiles ----
    fun activateProfile(p: ProfileEntity) {
        viewModelScope.launch {
            val layout = profiles.activate(p)
            if (layout != null) migrateFor(layout)
            toast("Profile: " + p.name)
        }
    }

    // ---- productivity actions ----
    fun openCalendarApp() {
        val pkg = cur.calendarApp
        if (pkg.isNotEmpty()) launchPackage(pkg) else startSafe(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))
    }
    fun openEvent(e: EventInfo) = startSafe(Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, e.id)))
    fun addEvent() = startSafe(Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI))
    fun openAlarms() = startSafe(Intent(AlarmClock.ACTION_SHOW_ALARMS))
    fun openTimers() = startSafe(Intent(AlarmClock.ACTION_SHOW_TIMERS))
    fun openNotesApp() { val pkg = cur.notesApp; if (pkg.isNotEmpty()) launchPackage(pkg) else toast("Choose a notes app in Productivity settings") }
    fun openCalculatorApp() = startSafe(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR))
    fun callNumber(n: String) = startSafe(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$n")))
    fun openWallpaperPicker() = startSafe(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper"))
    fun openSystemAction(action: String) = startSafe(Intent(action))

    // ---- resets, validation, diagnostics ----
    private fun sectionKeys(section: String): List<Preferences.Key<*>> = when (section) {
        "home" -> listOf(Keys.rows, Keys.cols, Keys.pageCount, Keys.iconSizeDp, Keys.showLabels, Keys.labelSizeSp, Keys.cellPaddingDp, Keys.screenPaddingDp, Keys.locked, Keys.showWidgetsOnHome, Keys.panelSections)
        "layouts" -> listOf(Keys.minimalFontSp, Keys.minimalShowIcons, Keys.minimalIconDp, Keys.minimalSpacingDp, Keys.minimalShowClock, Keys.minimalShowDate, Keys.minimal24h, Keys.smartColumns)
        "drawer" -> listOf(Keys.drawerMode, Keys.drawerColumns, Keys.drawerSort)
        "categories" -> listOf(Keys.autoCategorize, Keys.profileCategories)
        "search" -> listOf(Keys.searchApps, Keys.searchContacts, Keys.searchSettings, Keys.searchCalculator, Keys.searchWeb, Keys.searchHistory, Keys.searchShortcuts, Keys.searchFiles, Keys.providerOrder, Keys.searchGroup, Keys.searchMaxPerGroup, Keys.searchIconDp, Keys.searchSquare, Keys.searchFilters, Keys.keyboardAutoOpen, Keys.webProviderName, Keys.webProviderUrl)
        "gestures" -> listOf(Keys.gestures, Keys.gestureThresholdDp, Keys.pinchPercent, Keys.gestureAnimations)
        "notifications" -> listOf(Keys.notifMode, Keys.notifPreviews, Keys.notifDisabledApps)
        "themes" -> listOf(Keys.appearance, Keys.theme)
        "icons" -> listOf(Keys.icons)
        "animations" -> listOf(Keys.anim)
        "smart" -> listOf(Keys.smartRecommendations, Keys.smartLearning, Keys.smartExcluded, Keys.smartCount, Keys.smartInSearch, Keys.smartOnHome, Keys.smartInQuick, Keys.smartCategorySort, Keys.smartAdaptiveFavorites)
        "productivity" -> listOf(Keys.weatherEnabled, Keys.weatherCity, Keys.weatherLat, Keys.weatherLon, Keys.weatherFahrenheit, Keys.weatherCache, Keys.weatherTime, Keys.calendarEnabled, Keys.calendarApp, Keys.notesApp, Keys.clockSizeSp, Keys.dateFormat, Keys.infoStrip, Keys.dashboardCards)
        "privacy" -> listOf(Keys.protectSettings, Keys.protectBackup, Keys.protectHidden)
        "advanced" -> listOf(Keys.experimentalBlur)
        else -> emptyList()
    }

    fun resetSection(section: String) {
        viewModelScope.launch {
            when (section) {
                "folders" -> icons.update { it.copy(folderShape = "ROUNDED", folderBg = 0xFFFFFFFFL, folderAlpha = 27) }
                "dock" -> icons.update { it.copy(dockBg = 0xFFFFFFFFL, dockAlpha = 20, dockPadding = 12, dockIconDp = 0, dockTop = false) }
                else -> sectionKeys(section).forEach { store.remove(it) }
            }
            if (section == "home") { /* grid sizes may shrink on reset: reflow */ setGrid(5, 4) }
            toast("Section reset")
        }
    }

    suspend fun validateConfig(): List<String> {
        val out = ArrayList<String>()
        val installed = allApps.value.map { it.key }.toSet()
        val s = cur
        val items = db.homeDao().getAll()
        val missingHome = items.count { it.type == ItemType.APP && it.component !in installed }
        if (missingHome > 0) out += "$missingHome home screen app(s) are not installed."
        val badWidgets = items.count { it.type == ItemType.WIDGET && widgets.info(it.widgetId) == null }
        if (badWidgets > 0) out += "$badWidgets widget(s) are unavailable (use Rebind or remove them)."
        val missingFav = db.favoriteDao().getAll().count { it.key !in installed }
        if (missingFav > 0) out += "$missingFav favorite(s) refer to missing apps."
        s.gestures.forEach { (g, a) ->
            val (kind, arg) = GestureEngine.parts(a)
            if (kind == "APP" && arg !in installed) out += "Gesture $g opens an app that is not installed."
            if (kind == "FOLDER" && items.none { it.id.toString() == arg }) out += "Gesture $g opens a folder that no longer exists."
        }
        if (s.icons.pack.isNotEmpty() && icons.manager.packs.value.none { it.pkg == s.icons.pack }) out += "The selected icon pack is not installed."
        if (s.appearance.font.startsWith("custom:") && !java.io.File(ctx.filesDir, "fonts/" + s.appearance.font.removePrefix("custom:")).exists()) out += "The custom font file is missing."
        if (!s.webProviderUrl.contains("%s")) out += "The default web search URL has no %s placeholder."
        webProviders.value.filter { !it.url.contains("%s") }.forEach { out += "Web provider ${it.name} has no %s placeholder." }
        if (s.protectSettings || s.protectBackup || s.protectHidden) {
            val km = ctx.getSystemService(android.app.KeyguardManager::class.java)
            if (km?.isDeviceSecure != true) out += "Protection is enabled but this device has no screen lock, so it cannot authenticate."
        }
        return out
    }

    suspend fun diagnostics(): String {
        val s = cur
        val sb = StringBuilder()
        fun line(k: String, v: Any?) { sb.append(k).append(": ").append(v).append('\n') }
        line("Aethryon", try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName } catch (e: Exception) { "?" })
        line("Android", android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")")
        line("Device", android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL)
        line("Default launcher", com.aethryon.launcher.data.apps.DefaultLauncher.isDefault(ctx))
        line("Layout", s.layout.name)
        line("Installed apps", allApps.value.size)
        val items = db.homeDao().getAll()
        line("Home items", items.size); line("Widgets", items.count { it.type == ItemType.WIDGET })
        line("Notification access", notifStore.accessGranted()); line("Usage access", smart.usage.granted())
        line("Contacts permission", searchEngine.hasContactsPermission()); line("Calendar permission", productivity.calendar.hasPermission())
        line("Cold start ms", perf.coldStartMs); line("App scan ms", perf.appScanMs); line("Last search ms", perf.lastSearchMs)
        line("Icon cache hits/misses", perf.iconHits.toString() + "/" + perf.iconMisses)
        return sb.toString()
    }

    // ---- privacy / performance helpers ----
    suspend fun dataCounts(): List<Pair<String, Int>> = listOf(
        "Home screen items" to db.homeDao().getAll().size,
        "Favorites" to db.favoriteDao().getAll().size,
        "Hidden apps" to hiddenKeys.value.size,
        "Custom app labels" to db.metaDao().labels().size,
        "Custom categories" to db.categoryDao().categories().size,
        "Search aliases" to db.searchDao().aliases().size,
        "Search history entries" to db.historyDao().recent(10_000).size,
        "Launch counters" to launchStats.value.size,
        "Notes" to db.productivityDao().notes().size,
        "Contact shortcuts" to db.productivityDao().contacts().size,
        "Saved themes" to db.themeDao().all().size,
        "Profiles" to db.profileDao().all().size
    )

    fun permissionAudit(): List<Pair<String, Boolean>> = try {
        val pi = ctx.packageManager.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
        val names = pi.requestedPermissions ?: emptyArray()
        val flags = pi.requestedPermissionsFlags ?: IntArray(0)
        names.mapIndexed { i, n -> n.removePrefix("android.permission.") to ((flags.getOrElse(i) { 0 } and android.content.pm.PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0) }
    } catch (e: Exception) { emptyList() }

    fun openAppDetails() = startSafe(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))

    fun setProtection(key: Preferences.Key<Boolean>, on: Boolean) {
        if (on) {
            val km = ctx.getSystemService(android.app.KeyguardManager::class.java)
            if (km?.isDeviceSecure != true) { toast("Set a screen lock (PIN, pattern, password or biometric) in Android first"); return }
        }
        set(key, on)
    }

    fun clearIconCache() { repo.invalidateIcons(); toast("Icon cache cleared") }
    fun rescanApps() { repo.refresh(); toast("Rescanning apps") }
    suspend fun benchmarkSearch(): Long {
        val s = cur; val list = apps.value
        val t0 = SystemClock.elapsedRealtime()
        repeat(5) { searchEngine.search("a", list, s) }
        return (SystemClock.elapsedRealtime() - t0) / 5
    }
    fun dbSizeBytes(): Long = ctx.getDatabasePath("aethryon.db").let { if (it.exists()) it.length() else 0L }
}
