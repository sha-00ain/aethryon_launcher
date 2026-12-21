package com.aethryon.launcher

import android.content.pm.LauncherApps
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.aethryon.launcher.data.db.AethryonDatabase
import com.aethryon.launcher.data.db.Container
import com.aethryon.launcher.data.db.HomeItemEntity
import com.aethryon.launcher.data.db.ItemType
import com.aethryon.launcher.data.settings.SettingsStore
import com.aethryon.launcher.domain.Workspace
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Receives "pin shortcut" requests from other apps (only delivered while Aethryon is the default launcher). */
@AndroidEntryPoint
class PinShortcutActivity : ComponentActivity() {
    @Inject lateinit var db: AethryonDatabase
    @Inject lateinit var store: SettingsStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val la = getSystemService(LauncherApps::class.java)
        val req = try { la.getPinItemRequest(intent) } catch (e: Exception) { null }
        val info = if (req != null && req.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT) req.shortcutInfo else null
        if (req == null || info == null) { finish(); return }
        lifecycleScope.launch {
            val s = store.settings.first()
            val spot = Workspace.firstFree(db.homeDao().getAll(), s.pageCount, s.rows, s.cols)
            if (spot == null) {
                Toast.makeText(this@PinShortcutActivity, "Home screen is full", Toast.LENGTH_SHORT).show()
            } else if (req.accept()) {
                db.homeDao().insert(
                    HomeItemEntity(
                        container = Container.DESKTOP, page = spot.first, cellX = spot.second, cellY = spot.third,
                        type = ItemType.SHORTCUT, title = info.shortLabel?.toString() ?: "Shortcut",
                        extra = "ashortcut:" + info.`package` + "|" + info.id
                    )
                )
            }
            finish()
        }
    }
}
