package com.aethryon.launcher.feature

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.aethryon.launcher.data.apps.AppRepository
import com.aethryon.launcher.data.db.*
import com.aethryon.launcher.data.icons.IconManager
import com.aethryon.launcher.data.settings.SettingsStore
import com.aethryon.launcher.data.widgets.WidgetManager
import com.aethryon.launcher.domain.BackupCodec
import com.aethryon.launcher.domain.Crypto
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

class NeedPassword : Exception("This backup is password protected.")

data class ParsedBackup(val version: Int, val created: Long, val payload: JSONObject)

data class RestoreSummary(
    val created: Long, val homeItems: Int, val favorites: Int, val themes: Int, val profiles: Int,
    val hasPersonal: Boolean, val missingApps: Int, val widgetsToRebind: Int, val missingIconImages: Int,
    val missingIconPack: String?, val warnings: List<String>
)

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val db: AethryonDatabase,
    private val store: SettingsStore,
    private val repo: AppRepository,
    private val icons: IconManager,
    private val widgets: WidgetManager
) {
    private fun JSONObject.str(k: String): String? = if (isNull(k)) null else optString(k)
    private fun <T> arr(items: List<T>, f: (T) -> JSONObject) = JSONArray().also { a -> items.forEach { a.put(f(it)) } }
    private fun JSONArray.objs(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray.strs(): List<String> = (0 until length()).map { getString(it) }

    private fun version() = try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?" } catch (e: Exception) { "?" }

    suspend fun create(includePersonal: Boolean, now: Long = System.currentTimeMillis()): String {
        val o = JSONObject()
        val settings = JSONObject()
        for ((k, v) in store.exportAll()) {
            val e = JSONObject()
            when (v) {
                is Boolean -> e.put("t", "b").put("v", v)
                is Int -> e.put("t", "i").put("v", v)
                is Long -> e.put("t", "l").put("v", v)
                is String -> e.put("t", "s").put("v", v)
                is Set<*> -> e.put("t", "ss").put("v", JSONArray(v.map { it.toString() }))
                else -> continue
            }
            settings.put(k, e)
        }
        o.put("settings", settings)
        o.put("homeItems", arr(db.homeDao().getAll()) { h ->
            JSONObject().put("id", h.id).put("container", h.container).put("page", h.page).put("cellX", h.cellX).put("cellY", h.cellY)
                .put("type", h.type).put("component", h.component).put("title", h.title).put("parentId", h.parentId)
                .put("extra", h.extra).put("spanX", h.spanX).put("spanY", h.spanY).put("widgetId", -1)   // widget ids never transfer
        })
        o.put("favorites", arr(db.favoriteDao().getAll()) { JSONObject().put("key", it.key).put("position", it.position) })
        o.put("hidden", JSONArray(db.metaDao().hidden()))
        o.put("labels", arr(db.metaDao().labels()) { JSONObject().put("key", it.key).put("label", it.label) })
        o.put("categories", arr(db.categoryDao().categories()) { JSONObject().put("id", it.id).put("name", it.name).put("position", it.position) })
        o.put("appCategories", arr(db.categoryDao().assignments()) { JSONObject().put("key", it.key).put("categoryId", it.categoryId) })
        o.put("aliases", arr(db.searchDao().aliases()) { JSONObject().put("alias", it.alias).put("key", it.key) })
        o.put("excluded", JSONArray(db.searchDao().excluded()))
        o.put("webProviders", arr(db.searchDao().providers()) { JSONObject().put("id", it.id).put("name", it.name).put("url", it.url).put("keyword", it.keyword) })
        o.put("appOrder", arr(db.orderDao().all()) { JSONObject().put("key", it.key).put("position", it.position) })
        o.put("iconOverrides", arr(db.iconOverrideDao().all()) { JSONObject().put("key", it.key).put("type", it.type).put("value", it.value) })
        o.put("themes", arr(db.themeDao().all()) { JSONObject().put("id", it.id).put("name", it.name).put("mode", it.mode).put("config", it.config) })
        o.put("profiles", arr(db.profileDao().all()) { JSONObject().put("id", it.id).put("name", it.name).put("kind", it.kind).put("isDefault", it.isDefault).put("config", it.config) })
        if (includePersonal) {
            val p = JSONObject()
            p.put("notes", arr(db.productivityDao().notes()) { JSONObject().put("id", it.id).put("text", it.text).put("time", it.time) })
            p.put("contacts", arr(db.productivityDao().contacts()) { JSONObject().put("id", it.id).put("name", it.name).put("number", it.number) })
            p.put("cards", arr(db.productivityDao().cards()) { JSONObject().put("id", it.id).put("title", it.title).put("action", it.action) })
            o.put("personal", p)
        }
        return BackupCodec.wrap(o.toString(), now, version())
    }

    fun toBytes(text: String, password: CharArray?): ByteArray =
        if (password != null && password.isNotEmpty()) Crypto.encrypt(text.toByteArray(), password) else text.toByteArray()

    /** Reads and validates a file. Throws [NeedPassword] when encrypted and no password given. */
    fun open(bytes: ByteArray, password: CharArray?): ParsedBackup {
        val text: String = if (Crypto.isEncrypted(bytes)) {
            if (password == null || password.isEmpty()) throw NeedPassword()
            (Crypto.decrypt(bytes, password) ?: throw BackupCodec.BackupException("Wrong password, or the backup is damaged.")).toString(Charsets.UTF_8)
        } else bytes.toString(Charsets.UTF_8)
        val (v, payload) = BackupCodec.unwrap(text)
        val created = try { JSONObject(text).optLong("created", 0L) } catch (e: Exception) { 0L }
        val obj = try { BackupCodec.upgrade(v, JSONObject(payload)) } catch (e: Exception) { throw BackupCodec.BackupException("Backup content is damaged.") }
        return ParsedBackup(v, created, obj)
    }

    fun summarize(p: ParsedBackup): RestoreSummary {
        val o = p.payload
        val installed = repo.apps.value.map { it.key }.toSet()
        val home = o.optJSONArray("homeItems")?.objs() ?: emptyList()
        val referenced = HashSet<String>()
        home.filter { it.str("type") == "APP" }.forEach { it.str("component")?.let(referenced::add) }
        o.optJSONArray("favorites")?.objs()?.forEach { referenced += it.optString("key") }
        o.optJSONArray("hidden")?.strs()?.forEach { referenced += it }
        o.optJSONArray("labels")?.objs()?.forEach { referenced += it.optString("key") }
        o.optJSONArray("appCategories")?.objs()?.forEach { referenced += it.optString("key") }
        val missing = referenced.count { it !in installed }
        val widgetCount = home.count { it.str("type") == "WIDGET" }
        val imgMissing = (o.optJSONArray("iconOverrides")?.objs() ?: emptyList()).count { it.str("type") == "IMAGE" && !File(it.optString("value")).exists() }
        val packName = o.optJSONObject("settings")?.optJSONObject("icon_cfg")?.optString("v")
            ?.let { com.aethryon.launcher.data.settings.IconConfig.decode(it).pack }?.takeIf { it.isNotEmpty() }
        val packMissing = packName?.takeIf { n -> icons.packs.value.none { it.pkg == n } }
        val warnings = ArrayList<String>()
        if (missing > 0) warnings += "$missing referenced app(s) are not installed; those entries will show as unavailable."
        if (widgetCount > 0) warnings += "$widgetCount widget(s) cannot move between installs; each will show a Rebind button."
        if (imgMissing > 0) warnings += "$imgMissing custom icon image(s) are not included in backups and will be skipped."
        if (packMissing != null) warnings += "Icon pack $packMissing is not installed; default icons will be used until it is."
        return RestoreSummary(p.created, home.size, o.optJSONArray("favorites")?.length() ?: 0, o.optJSONArray("themes")?.length() ?: 0,
            o.optJSONArray("profiles")?.length() ?: 0, o.has("personal"), missing, widgetCount, imgMissing, packMissing, warnings)
    }

    suspend fun apply(p: ParsedBackup) {
        val safety = create(true)
        File(ctx.filesDir, "pre_restore.json").writeText(safety)
        val oldWidgets = db.homeDao().getAll().filter { it.widgetId >= 0 }.map { it.widgetId }
        try {
            applyInternal(p.payload)
        } catch (e: Exception) {
            try { applyInternal(open(safety.toByteArray(), null).payload) } catch (e2: Exception) { }
            throw BackupCodec.BackupException("Restore failed and your previous setup was put back.")
        }
        oldWidgets.forEach { widgets.delete(it) }
    }

    suspend fun undoLastRestore(): Boolean {
        val f = File(ctx.filesDir, "pre_restore.json")
        if (!f.exists()) return false
        applyInternal(open(f.readText().toByteArray(), null).payload)
        return true
    }

    private suspend fun applyInternal(o: JSONObject) {
        // 1) parse everything first: a malformed backup must fail before anything is written
        val settings = HashMap<String, Any>()
        o.optJSONObject("settings")?.let { s ->
            for (k in s.keys()) {
                val e = s.getJSONObject(k)
                when (e.getString("t")) {
                    "b" -> settings[k] = e.getBoolean("v"); "i" -> settings[k] = e.getInt("v"); "l" -> settings[k] = e.getLong("v")
                    "s" -> settings[k] = e.getString("v"); "ss" -> settings[k] = e.getJSONArray("v").strs().toSet()
                }
            }
        }
        val home = (o.optJSONArray("homeItems")?.objs() ?: emptyList()).map {
            HomeItemEntity(it.getLong("id"), it.getString("container"), it.optInt("page"), it.optInt("cellX"), it.optInt("cellY"), it.getString("type"),
                it.str("component"), it.str("title"), if (it.isNull("parentId")) null else it.getLong("parentId"), it.str("extra"),
                it.optInt("spanX", 1), it.optInt("spanY", 1), -1)
        }
        val favs = (o.optJSONArray("favorites")?.objs() ?: emptyList()).map { FavoriteEntity(it.getString("key"), it.optInt("position")) }
        val hidden = o.optJSONArray("hidden")?.strs() ?: emptyList()
        val labels = (o.optJSONArray("labels")?.objs() ?: emptyList()).map { AppLabelEntity(it.getString("key"), it.getString("label")) }
        val cats = (o.optJSONArray("categories")?.objs() ?: emptyList()).map { CategoryEntity(it.getLong("id"), it.getString("name"), it.optInt("position")) }
        val assigns = (o.optJSONArray("appCategories")?.objs() ?: emptyList()).map { AppCategoryEntity(it.getString("key"), it.getLong("categoryId")) }
        val aliases = (o.optJSONArray("aliases")?.objs() ?: emptyList()).map { SearchAliasEntity(it.getString("alias"), it.getString("key")) }
        val excluded = o.optJSONArray("excluded")?.strs() ?: emptyList()
        val providers = (o.optJSONArray("webProviders")?.objs() ?: emptyList()).map { WebProviderEntity(it.getLong("id"), it.getString("name"), it.getString("url"), it.optString("keyword")) }
        val order = (o.optJSONArray("appOrder")?.objs() ?: emptyList()).map { AppOrderEntity(it.getString("key"), it.optInt("position")) }
        val overrides = (o.optJSONArray("iconOverrides")?.objs() ?: emptyList()).map { AppIconOverrideEntity(it.getString("key"), it.getString("type"), it.getString("value")) }
            .filter { it.type != "IMAGE" || File(it.value).exists() }
        val themes = (o.optJSONArray("themes")?.objs() ?: emptyList()).map { ThemeEntity(it.getLong("id"), it.getString("name"), it.getString("mode"), it.getString("config")) }
        val profiles = (o.optJSONArray("profiles")?.objs() ?: emptyList()).map { ProfileEntity(it.getLong("id"), it.getString("name"), it.getString("kind"), it.optBoolean("isDefault"), it.getString("config")) }
        val personal = o.optJSONObject("personal")
        val notes = personal?.optJSONArray("notes")?.objs()?.map { NoteEntity(it.getLong("id"), it.getString("text"), it.optLong("time")) }
        val contacts = personal?.optJSONArray("contacts")?.objs()?.map { ContactShortcutEntity(it.getLong("id"), it.getString("name"), it.getString("number")) }
        val cards = personal?.optJSONArray("cards")?.objs()?.map { ActionCardEntity(it.getLong("id"), it.getString("title"), it.getString("action")) }

        // 2) all database changes in one transaction: either everything is replaced or nothing is
        db.withTransaction {
            db.homeDao().replaceAll(home)
            db.favoriteDao().clearAll(); db.favoriteDao().insertAll(favs)
            db.metaDao().clearHidden(); hidden.forEach { db.metaDao().hide(HiddenAppEntity(it)) }
            db.metaDao().clearLabels(); labels.forEach { db.metaDao().setLabel(it) }
            db.categoryDao().clearAssignments(); db.categoryDao().clearCategories()
            cats.forEach { db.categoryDao().insert(it) }; assigns.forEach { db.categoryDao().assign(it) }
            db.searchDao().clearAliases(); db.searchDao().clearExcluded(); db.searchDao().clearProviders()
            aliases.forEach { db.searchDao().setAlias(it) }; excluded.forEach { db.searchDao().exclude(SearchExcludedEntity(it)) }
            providers.forEach { db.searchDao().addProvider(it) }
            db.orderDao().clear(); db.orderDao().upsertAll(order)
            db.iconOverrideDao().clearAll(); db.iconOverrideDao().insertAll(overrides)
            db.themeDao().clear(); db.themeDao().insertAll(themes)
            db.profileDao().clear(); db.profileDao().insertAll(profiles)
            if (notes != null) { db.productivityDao().clearNotes(); notes.forEach { db.productivityDao().addNote(it) } }
            if (contacts != null) { db.productivityDao().clearContacts(); contacts.forEach { db.productivityDao().addContact(it) } }
            if (cards != null) { db.productivityDao().clearCards(); cards.forEach { db.productivityDao().addCard(it) } }
        }
        // 3) preferences replace atomically
        store.importAll(settings)
    }

    fun writeTo(uri: Uri, bytes: ByteArray) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw java.io.IOException("Cannot write file") }
    fun readFrom(uri: Uri): ByteArray = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw java.io.IOException("Cannot read file")
}
