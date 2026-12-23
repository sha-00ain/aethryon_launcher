package com.aethryon.launcher.feature

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.db.AethryonDatabase
import com.aethryon.launcher.data.db.AppIconOverrideEntity
import com.aethryon.launcher.data.icons.IconManager
import com.aethryon.launcher.data.settings.IconConfig
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.SettingsStore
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
class IconController @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val store: SettingsStore,
    private val db: AethryonDatabase,
    val manager: IconManager,
    private val msg: Messenger
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val overrides = db.iconOverrideDao().observe()

    fun update(transform: (IconConfig) -> IconConfig) {
        scope.launch { store.set(Keys.icons, transform(store.settings.first().icons).encode()) }
    }

    fun selectPack(pkg: String) = update { it.copy(pack = pkg) }
    fun refreshPacks() = manager.refreshPacks()

    private fun decodeScaled(uri: Uri, max: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > max * 2 || bounds.outHeight / sample > max * 2) sample *= 2
        val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val ratio = max.toFloat() / maxOf(bmp.width, bmp.height)
        return if (ratio < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt().coerceAtLeast(1), (bmp.height * ratio).toInt().coerceAtLeast(1), true) else bmp
    }

    fun setImage(app: AppInfo, uri: Uri) {
        scope.launch {
            try {
                val bmp = decodeScaled(uri, 256)
                if (bmp == null) { msg.toast("That image could not be read (use PNG, JPEG or WebP)"); return@launch }
                val dir = File(ctx.filesDir, "icons").also { it.mkdirs() }
                val f = File(dir, "i" + Math.abs(app.key.hashCode()) + ".png")
                f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                db.iconOverrideDao().set(AppIconOverrideEntity(app.key, "IMAGE", f.absolutePath))
            } catch (e: Exception) { msg.toast("Could not set icon") }
        }
    }

    fun setFromPack(app: AppInfo, drawable: String) { scope.launch { db.iconOverrideDao().set(AppIconOverrideEntity(app.key, "PACK", drawable)) } }
    fun reset(app: AppInfo) { scope.launch { db.iconOverrideDao().clear(app.key) } }
    fun resetAll() { scope.launch { db.iconOverrideDao().clearAll(); msg.toast("All custom icons reset") } }
}
