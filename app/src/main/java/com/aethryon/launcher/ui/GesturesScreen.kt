package com.aethryon.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.db.Container
import com.aethryon.launcher.data.db.ItemType
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.data.settings.LayoutMode
import com.aethryon.launcher.domain.GestureEngine
import com.aethryon.launcher.domain.GestureType
import com.aethryon.launcher.domain.SystemSettings

@Composable
fun GesturesScreen(vm: MainViewModel, s: LauncherSettings) {
    val map by vm.gestureMap.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<GestureType?>(null) }
    val conflicts = remember(map) { GestureEngine.conflicts(map) }
    var thr by remember(s.gestureThresholdDp) { mutableFloatStateOf(s.gestureThresholdDp.toFloat()) }
    var pinch by remember(s.pinchPercent) { mutableFloatStateOf(s.pinchPercent.toFloat()) }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(16.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.overlay = Overlay.SETTINGS }) { Text("‹ Back") }
            Text("Gestures", fontSize = 22.sp)
        }
        Text("Gestures work on Aethryon's own home screen. Android does not let a launcher intercept system gestures such as the navigation bar swipes.", fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        if (conflicts.isNotEmpty()) {
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Possible conflicts", color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
                    conflicts.forEach { Text("• $it", fontSize = 12.sp) }
                }
            }
        }
        GestureType.values().forEach { t ->
            val a = map[t] ?: GestureEngine.NONE
            Column(Modifier.fillMaxWidth().clickable { editing = t }.padding(vertical = 8.dp)) {
                Text(t.title, fontSize = 16.sp)
                Text(GestureEngine.describe(a) { vm.appLabelOf(it) } + "  ·  " + t.surface, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
            }
        }
        Text("Swipe distance: ${thr.toInt()} dp", modifier = Modifier.padding(top = 12.dp))
        Slider(thr, { thr = it }, valueRange = 32f..200f, onValueChangeFinished = { vm.set(Keys.gestureThresholdDp, thr.toInt()) })
        Text("Pinch sensitivity: ${pinch.toInt()}% change")
        Slider(pinch, { pinch = it }, valueRange = 10f..50f, onValueChangeFinished = { vm.set(Keys.pinchPercent, pinch.toInt()) })
        Row(Modifier.fillMaxWidth().clickable { vm.set(Keys.gestureAnimations, !s.gestureAnimations) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Animate screens opened by gestures", Modifier.weight(1f)); Switch(s.gestureAnimations, { vm.set(Keys.gestureAnimations, it) })
        }
        OutlinedButton(onClick = { vm.restoreGestureDefaults() }, modifier = Modifier.padding(top = 8.dp)) { Text("Restore default assignments") }
    }

    editing?.let { t ->
        ActionChooser(vm, t.name.endsWith("SWIPE_UP") && (t == GestureType.ITEM_SWIPE_UP || t == GestureType.FOLDER_SWIPE_UP), vm.actionFor(t), t.title, { vm.setGesture(t, it) }) { editing = null }
    }
}

/** Generic action chooser used by gestures and custom action cards. */
@Composable
fun ActionChooser(vm: MainViewModel, itemActions: Boolean, current: String, title: String, onPick: (String) -> Unit, onClose: () -> Unit) {
    val apps by vm.allApps.collectAsStateWithLifecycle()
    val items by vm.homeItems.collectAsStateWithLifecycle()
    var step by remember { mutableStateOf("main") }
    var url by remember { mutableStateOf("") }
    var shortcutApp by remember { mutableStateOf<com.aethryon.launcher.data.apps.AppInfo?>(null) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                fun pick(a: String) { onPick(a); onClose() }
                when (step) {
                    "main" -> {
                        GestureEngine.simpleActions.filter { itemActions || (it.first != "ITEM_MENU" && it.first != "OPEN_ITEM") }.forEach { (a, l) ->
                            Text((if (a == current) "✓ " else "") + l, modifier = Modifier.fillMaxWidth().clickable { pick(a) }.padding(vertical = 10.dp))
                        }
                        if (!itemActions) {
                            Text("Open an app…", Modifier.fillMaxWidth().clickable { step = "app" }.padding(vertical = 10.dp))
                            Text("Open an app shortcut…", Modifier.fillMaxWidth().clickable { step = "shortcutApp" }.padding(vertical = 10.dp))
                            Text("Open a website…", Modifier.fillMaxWidth().clickable { step = "url" }.padding(vertical = 10.dp))
                            Text("Open a system setting…", Modifier.fillMaxWidth().clickable { step = "sys" }.padding(vertical = 10.dp))
                            Text("Switch layout…", Modifier.fillMaxWidth().clickable { step = "layout" }.padding(vertical = 10.dp))
                            Text("Open a folder…", Modifier.fillMaxWidth().clickable { step = "folder" }.padding(vertical = 10.dp))
                        }
                        Text("Test current action", color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth().clickable { vm.runAction(current); onClose() }.padding(vertical = 10.dp))
                    }
                    "app" -> apps.forEach { a -> Text(a.label, Modifier.fillMaxWidth().clickable { pick("APP:" + a.key) }.padding(vertical = 8.dp)) }
                    "shortcutApp" -> apps.forEach { a -> Text(a.label, Modifier.fillMaxWidth().clickable { shortcutApp = a; step = "shortcut" }.padding(vertical = 8.dp)) }
                    "shortcut" -> {
                        val list = remember(shortcutApp) { shortcutApp?.let { vm.shortcutsFor(it) } ?: emptyList() }
                        if (list.isEmpty()) Text("No shortcuts available. Aethryon must be the default launcher and the app must publish shortcuts.")
                        list.forEach { sc -> Text(sc.shortLabel?.toString() ?: sc.id, Modifier.fillMaxWidth().clickable { pick("SHORTCUT:" + sc.`package` + "|" + sc.id) }.padding(vertical = 8.dp)) }
                    }
                    "url" -> {
                        OutlinedTextField(url, { url = it }, singleLine = true, label = { Text("https://…") })
                        TextButton(onClick = { if (url.isNotBlank()) pick("URL:" + (if (url.startsWith("http")) url else "https://$url")) }) { Text("Use this website") }
                    }
                    "sys" -> SystemSettings.entries.forEach { e -> Text(e.name, Modifier.fillMaxWidth().clickable { pick("SYS:" + e.action) }.padding(vertical = 8.dp)) }
                    "layout" -> LayoutMode.values().forEach { m -> Text(m.title, Modifier.fillMaxWidth().clickable { pick("LAYOUT:" + m.name) }.padding(vertical = 8.dp)) }
                    "folder" -> {
                        val folders = items.filter { it.type == ItemType.FOLDER && it.container != Container.FOLDER }
                        if (folders.isEmpty()) Text("No folders yet.")
                        folders.forEach { f -> Text(f.title ?: "Folder", Modifier.fillMaxWidth().clickable { pick("FOLDER:" + f.id) }.padding(vertical = 8.dp)) }
                    }
                }
            }
        }
    )
}
