package com.aethryon.launcher.feature

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.aethryon.launcher.data.db.AethryonDatabase
import com.aethryon.launcher.data.db.ThemeEntity
import com.aethryon.launcher.data.settings.*
import com.aethryon.launcher.domain.KV
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThemeManager @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val store: SettingsStore,
    private val db: AethryonDatabase,
    private val msg: Messenger
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val saved = db.themeDao().observe()

    private suspend fun cur() = store.settings.first()

    fun update(transform: (ThemeConfig) -> ThemeConfig) {
        scope.launch { store.set(Keys.appearance, transform(cur().appearance).encode()) }
    }
    fun setMode(m: ThemeMode) { scope.launch { store.set(Keys.theme, m.name) } }

    fun applyPreset(cfg: ThemeConfig) {
        scope.launch { store.set(Keys.appearance, cfg.encode()); store.set(Keys.theme, ThemeMode.CUSTOM.name) }
    }

    fun saveCurrent(name: String) {
        if (name.isBlank()) return
        scope.launch {
            val s = cur()
            db.themeDao().insert(ThemeEntity(name = name.trim(), mode = s.theme.name, config = s.appearance.encode()))
            msg.toast("Theme saved")
        }
    }

    fun overwrite(e: ThemeEntity) {
        scope.launch { val s = cur(); db.themeDao().update(e.copy(mode = s.theme.name, config = s.appearance.encode())); msg.toast("Theme updated") }
    }

    fun apply(e: ThemeEntity) {
        scope.launch {
            store.set(Keys.appearance, ThemeConfig.decode(e.config).encode())
            store.set(Keys.theme, ThemeMode.values().firstOrNull { it.name == e.mode }?.name ?: ThemeMode.CUSTOM.name)
        }
    }

    fun duplicate(e: ThemeEntity) { scope.launch { db.themeDao().insert(e.copy(id = 0, name = e.name + " copy")) } }
    fun delete(e: ThemeEntity) { scope.launch { db.themeDao().delete(e.id) } }

    fun reset() {
        scope.launch { store.remove(Keys.appearance); store.set(Keys.theme, ThemeMode.SYSTEM.name); msg.toast("Theme reset") }
    }

    private fun text(name: String, mode: String, config: String) = KV.encode(linkedMapOf("aethryon-theme" to "1", "name" to name, "mode" to mode, "config" to config))

    fun exportTo(uri: Uri, entity: ThemeEntity?) {
        scope.launch {
            try {
                val s = cur()
                val t = if (entity != null) text(entity.name, entity.mode, entity.config) else text("Current theme", s.theme.name, s.appearance.encode())
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(t.toByteArray()) }
                msg.toast("Theme exported")
            } catch (e: Exception) { msg.toast("Export failed") }
        }
    }

    fun importFrom(uri: Uri) {
        scope.launch {
            try {
                val raw = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                val m = KV.decode(raw)
                if (m["aethryon-theme"] != "1" || m["config"].isNullOrEmpty()) { msg.toast("Not an Aethryon theme file"); return@launch }
                val cfg = ThemeConfig.decode(m["config"])   // decode clamps every value
                db.themeDao().insert(ThemeEntity(name = (m["name"] ?: "Imported theme").take(40), mode = m["mode"] ?: "CUSTOM", config = cfg.encode()))
                msg.toast("Theme imported")
            } catch (e: Exception) { msg.toast("Import failed") }
        }
    }

    private fun displayName(uri: Uri): String? = try {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (e: Exception) { null }

    /** Copies a TTF/OTF into app storage after checking Android can actually load it. */
    fun importFont(uri: Uri) {
        scope.launch {
            try {
                val name = (displayName(uri) ?: "font.ttf").replace(Regex("[^A-Za-z0-9._-]"), "_")
                if (!(name.endsWith(".ttf", true) || name.endsWith(".otf", true))) { msg.toast("Choose a .ttf or .otf font"); return@launch }
                val dir = File(ctx.filesDir, "fonts").also { it.mkdirs() }
                val f = File(dir, name)
                ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                try { Typeface.createFromFile(f) } catch (e: Exception) { f.delete(); msg.toast("That font file could not be loaded"); return@launch }
                update { it.copy(font = "custom:$name") }
                msg.toast("Font imported")
            } catch (e: Exception) { msg.toast("Font import failed") }
        }
    }

    fun customFonts(): List<String> = File(ctx.filesDir, "fonts").listFiles()?.map { it.name }?.sorted() ?: emptyList()
}
