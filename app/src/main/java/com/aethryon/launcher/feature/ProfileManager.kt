package com.aethryon.launcher.feature

import android.content.Context
import android.net.Uri
import com.aethryon.launcher.data.db.AethryonDatabase
import com.aethryon.launcher.data.db.FavoriteEntity
import com.aethryon.launcher.data.db.ProfileEntity
import com.aethryon.launcher.data.settings.*
import com.aethryon.launcher.domain.KV
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A profile is a saved set of launcher choices (layout, theme, icons, animation, drawer, search, dashboard,
 * favorites, category filter). Focus profiles (Work, Study, ...) are profiles with a template.
 * Profiles never touch Do Not Disturb or any protected system setting.
 */
@Singleton
class ProfileManager @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val store: SettingsStore,
    private val db: AethryonDatabase,
    private val msg: Messenger
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val profiles = db.profileDao().observe()

    suspend fun snapshot(): Map<String, String> {
        val s = store.settings.first()
        val favs = db.favoriteDao().getAll().map { it.key }
        return linkedMapOf(
            "layout" to s.layout.name, "theme" to s.theme.name, "appearance" to s.appearance.encode(),
            "icons" to s.icons.encode(), "anim" to s.anim.encode(),
            "drawerMode" to s.drawerMode.name, "drawerSort" to s.drawerSort.name, "autoCategorize" to s.autoCategorize.toString(),
            "search" to listOf(s.searchApps, s.searchContacts, s.searchShortcuts, s.searchSettings, s.searchCalculator, s.searchFiles, s.searchWeb, s.searchHistory).joinToString(",") { if (it) "1" else "0" },
            "dashboard" to s.dashboardCards, "infoStrip" to s.infoStrip.toString(), "smartRec" to s.smartRecommendations.toString(),
            "favorites" to favs.joinToString("\n"), "categories" to s.profileCategories.joinToString("\n")
        )
    }

    /** Applies the keys present in [m]; absent keys leave the current value alone. Returns the layout that was set, if any. */
    suspend fun applyMap(m: Map<String, String>): LayoutMode? {
        var layout: LayoutMode? = null
        m["layout"]?.let { n -> LayoutMode.values().firstOrNull { it.name == n }?.let { layout = it; store.set(Keys.layout, it.name) } }
        m["theme"]?.let { n -> ThemeMode.values().firstOrNull { it.name == n }?.let { store.set(Keys.theme, it.name) } }
        m["appearance"]?.let { store.set(Keys.appearance, ThemeConfig.decode(it).encode()) }
        m["icons"]?.let { store.set(Keys.icons, IconConfig.decode(it).encode()) }
        m["anim"]?.let { store.set(Keys.anim, AnimConfig.decode(it).encode()) }
        m["drawerMode"]?.let { n -> DrawerMode.values().firstOrNull { it.name == n }?.let { store.set(Keys.drawerMode, it.name) } }
        m["drawerSort"]?.let { n -> DrawerSort.values().firstOrNull { it.name == n }?.let { store.set(Keys.drawerSort, it.name) } }
        m["autoCategorize"]?.toBooleanStrictOrNull()?.let { store.set(Keys.autoCategorize, it) }
        m["search"]?.split(",")?.takeIf { it.size == 8 }?.let { f ->
            fun b(i: Int) = f[i] == "1"
            store.set(Keys.searchApps, b(0)); store.set(Keys.searchContacts, b(1)); store.set(Keys.searchShortcuts, b(2)); store.set(Keys.searchSettings, b(3))
            store.set(Keys.searchCalculator, b(4)); store.set(Keys.searchFiles, b(5)); store.set(Keys.searchWeb, b(6)); store.set(Keys.searchHistory, b(7))
        }
        m["dashboard"]?.let { store.set(Keys.dashboardCards, it) }
        m["infoStrip"]?.toBooleanStrictOrNull()?.let { store.set(Keys.infoStrip, it) }
        m["smartRec"]?.toBooleanStrictOrNull()?.let { store.set(Keys.smartRecommendations, it) }
        m["favorites"]?.let { raw ->
            db.favoriteDao().clearAll()
            db.favoriteDao().insertAll(raw.split("\n").filter { it.isNotBlank() }.mapIndexed { i, k -> FavoriteEntity(k, i) })
        }
        m["categories"]?.let { raw -> store.set(Keys.profileCategories, raw.split("\n").filter { it.isNotBlank() }.toSet()) }
        return layout
    }

    fun create(name: String, kind: String = "CUSTOM", template: Map<String, String>? = null) {
        if (name.isBlank()) return
        scope.launch {
            val snap = snapshot().toMutableMap()
            template?.let { snap.putAll(it) }
            db.profileDao().insert(ProfileEntity(name = name.trim().take(40), kind = kind, config = KV.encode(snap)))
        }
    }

    fun duplicate(p: ProfileEntity) { scope.launch { db.profileDao().insert(p.copy(id = 0, name = p.name + " copy", isDefault = false, kind = "CUSTOM")) } }
    fun rename(p: ProfileEntity, name: String) { if (name.isNotBlank()) scope.launch { db.profileDao().update(p.copy(name = name.trim().take(40))) } }
    fun delete(p: ProfileEntity) {
        scope.launch {
            db.profileDao().delete(p.id)
            if (store.settings.first().activeProfileId == p.id) store.set(Keys.activeProfileId, 0L)
        }
    }
    fun setDefault(p: ProfileEntity) { scope.launch { db.profileDao().setDefault(p.id) } }
    fun updateFromCurrent(p: ProfileEntity) { scope.launch { db.profileDao().update(p.copy(config = KV.encode(snapshot()))); msg.toast("Profile updated") } }

    /** Saves the current state into the previously active profile, then applies [p]. */
    suspend fun activate(p: ProfileEntity): LayoutMode? {
        val s = store.settings.first()
        if (s.activeProfileId != 0L && s.activeProfileId != p.id) {
            db.profileDao().get(s.activeProfileId)?.let { db.profileDao().update(it.copy(config = KV.encode(snapshot()))) }
        }
        val layout = applyMap(KV.decode(p.config))
        store.set(Keys.activeProfileId, p.id)
        return layout
    }

    fun describe(p: ProfileEntity): List<String> {
        val m = KV.decode(p.config)
        val out = ArrayList<String>()
        m["layout"]?.let { out += "Layout: " + it.lowercase().replaceFirstChar { c -> c.uppercase() } }
        m["theme"]?.let { out += "Theme mode: " + it.lowercase() }
        m["drawerMode"]?.let { out += "Drawer view: " + it.lowercase() }
        m["favorites"]?.let { out += "Favorites: " + it.split("\n").count { x -> x.isNotBlank() } }
        val cats = m["categories"]?.split("\n")?.filter { it.isNotBlank() }.orEmpty()
        out += if (cats.isEmpty()) "Apps shown: all categories" else "Apps shown: " + cats.joinToString(", ")
        return out
    }

    fun exportTo(uri: Uri, p: ProfileEntity) {
        scope.launch {
            try {
                val t = KV.encode(linkedMapOf("aethryon-profile" to "1", "name" to p.name, "kind" to p.kind, "config" to p.config))
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(t.toByteArray()) }
                msg.toast("Profile exported")
            } catch (e: Exception) { msg.toast("Export failed") }
        }
    }

    fun importFrom(uri: Uri) {
        scope.launch {
            try {
                val raw = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                val m = KV.decode(raw)
                if (m["aethryon-profile"] != "1" || m["config"].isNullOrEmpty()) { msg.toast("Not an Aethryon profile file"); return@launch }
                db.profileDao().insert(ProfileEntity(name = (m["name"] ?: "Imported").take(40), kind = "CUSTOM", config = KV.encode(KV.decode(m["config"]))))
                msg.toast("Profile imported")
            } catch (e: Exception) { msg.toast("Import failed") }
        }
    }

    fun seedPresets() {
        scope.launch {
            if (db.profileDao().all().isNotEmpty()) return@launch
            val id = db.profileDao().insert(ProfileEntity(name = "Default", kind = "DEFAULT", isDefault = true, config = KV.encode(snapshot())))
            store.set(Keys.activeProfileId, id)
            fun add(n: String, k: String, t: Map<String, String>) = scope.launch { create(n, k, t) }
            add("Work", "WORK", mapOf("layout" to "HYBRID", "categories" to "Productivity\nCommunication\nInternet"))
            add("Study", "STUDY", mapOf("layout" to "MINIMAL", "categories" to "Productivity\nInternet\nOther"))
            add("Personal", "PERSONAL", mapOf("layout" to "CLASSIC", "categories" to ""))
            add("Minimal", "MINIMAL", mapOf("layout" to "MINIMAL", "categories" to "", "smartRec" to "false", "infoStrip" to "false"))
        }
    }
}
