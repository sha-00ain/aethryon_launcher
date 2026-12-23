package com.aethryon.launcher.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.db.Container
import com.aethryon.launcher.data.db.ItemType
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.domain.SystemSettings
import com.aethryon.launcher.domain.WidgetStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------- Quick panel
@Composable
fun QuickPanel(vm: MainViewModel, s: LauncherSettings) {
    val favs by vm.favorites.collectAsStateWithLifecycle()
    val freq by vm.frequentApps.collectAsStateWithLifecycle()
    val recent by vm.recentApps.collectAsStateWithLifecycle()
    val notifs by vm.notifications.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val suggested by vm.suggestions.collectAsStateWithLifecycle()
    val color = MaterialTheme.colorScheme.onSurface

    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable { vm.overlay = Overlay.NONE }) {
        Surface(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.8f).clickable(enabled = false) {},
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = LocalTokens.current.panelAlpha)
        ) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).verticalScroll(rememberScrollState()).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Quick panel", fontSize = 20.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.overlay = Overlay.SEARCH }) { Text("Search") }
                    TextButton(onClick = { vm.overlay = Overlay.WIDGET_PANEL }) { Text("Widgets") }
                }
                if (s.quickActions) {
                    Section("Launcher actions")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val actions = listOf(
                            "All apps" to { vm.overlay = Overlay.DRAWER }, "Layouts" to { vm.overlay = Overlay.LAYOUTS },
                            "Settings" to { vm.overlay = Overlay.SETTINGS }, "Gestures" to { vm.overlay = Overlay.GESTURES },
                            "Shortcuts" to { vm.overlay = Overlay.SHORTCUTS }, "Dashboard" to { vm.overlay = Overlay.DASHBOARD },
                            "Notes" to { vm.openNotesApp() }, "Themes" to { vm.overlay = Overlay.THEMES }
                        )
                        items(actions) { (n, a) -> AssistChip(onClick = a, label = { Text(n) }) }
                    }
                }
                if (s.smartInQuick && suggested.isNotEmpty()) { Section("Suggested"); AppStrip(vm, suggested, color) }
                if (s.quickFavorites && favs.isNotEmpty()) { Section("Favorites"); AppStrip(vm, favs.take(12), color) }
                if (s.quickFrequent && freq.isNotEmpty()) { Section("Frequently used"); AppStrip(vm, freq.take(12), color) }
                if (s.quickRecent && recent.isNotEmpty()) { Section("Recent"); AppStrip(vm, recent.take(12), color) }
                if (s.quickShortcuts) {
                    val top = (freq.ifEmpty { favs }).take(3)
                    val shortcuts = remember(top) { top.flatMap { a -> vm.shortcutsFor(a).take(3).map { a to it } } }
                    if (shortcuts.isNotEmpty()) {
                        Section("App shortcuts")
                        shortcuts.forEach { (a, sc) ->
                            Text("${sc.shortLabel ?: sc.id}  ·  ${a.label}", color = color, modifier = Modifier.fillMaxWidth().clickable { vm.startShortcut(sc); vm.overlay = Overlay.NONE }.padding(vertical = 8.dp))
                        }
                    }
                }
                if (s.quickDeviceSettings) {
                    Section("Device settings")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SystemSettings.quick) { e -> AssistChip(onClick = { vm.runAction("SYS:" + e.action) }, label = { Text(e.name) }) }
                    }
                    Text("Android does not let launchers flip system toggles directly; these open the matching settings page.", fontSize = 11.sp, color = color.copy(alpha = 0.6f), modifier = Modifier.padding(top = 4.dp))
                }
                if (s.quickNotifications) {
                    Section("Notifications")
                    if (!vm.notifAccess) Text("Notification access is off. Enable it in Notification settings to see previews here.", fontSize = 13.sp, color = color.copy(alpha = 0.7f))
                    else if (notifs.isEmpty()) Text("No notifications.", fontSize = 13.sp)
                    notifs.filter { !it.summary }.take(5).forEach { n ->
                        val label = apps.firstOrNull { it.packageName == n.pkg }?.label ?: n.pkg
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { vm.launchPackage(n.pkg); vm.overlay = Overlay.NONE }) {
                                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                if (s.notifPreviews) Text((n.title ?: "") + (n.text?.let { " · $it" } ?: ""), maxLines = 2, fontSize = 13.sp)
                            }
                            if (n.clearable) TextButton(onClick = { vm.dismissNotification(n.key) }) { Text("Dismiss") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(t: String) { Text(t, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)) }

@Composable
private fun AppStrip(vm: MainViewModel, apps: List<com.aethryon.launcher.data.apps.AppInfo>, color: Color) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(apps, key = { it.key }) { a ->
            AppCell(vm, a, 48.dp, true, 11, color, Modifier.width(72.dp), onClick = { vm.launchApp(a); vm.overlay = Overlay.NONE }, onLongClick = { vm.sheetApp = a })
        }
    }
}

// ---------------------------------------------------------------- Widget panel (popup)
@Composable
fun WidgetPanel(vm: MainViewModel, s: LauncherSettings) {
    val items by vm.homeItems.collectAsStateWithLifecycle()
    var section by remember { mutableIntStateOf(0) }
    if (section >= s.panelSections) section = s.panelSections - 1
    val list = items.filter { it.container == Container.PANEL && it.page == section }.sortedBy { it.cellY }

    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable { vm.overlay = Overlay.NONE }) {
        Surface(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.8f).clickable(enabled = false) {},
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = LocalTokens.current.panelAlpha)
        ) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Widgets", fontSize = 20.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.openWidgetPicker("PANEL", section.toLong()) }) { Text("Add") }
                    TextButton(onClick = { vm.overlay = Overlay.WIDGETS_SETTINGS }) { Text("Manage") }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((0 until s.panelSections).toList()) { i ->
                        FilterChip(selected = i == section, onClick = { section = i }, label = { Text("Section ${i + 1}") })
                    }
                    item { AssistChip(onClick = { vm.addPanelSection() }, label = { Text("+") }) }
                }
                if (list.isEmpty()) Text("Nothing here yet. Tap Add to place a widget in this section.", modifier = Modifier.padding(16.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                    items(list.filter { !WidgetStyle.parse(it.extra).hidden }, key = { it.id }) { w ->
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            WidgetItem(vm, w, items, maxWidth, (w.spanY * 72).dp, Modifier.fillMaxWidth().height((w.spanY * 72).dp))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Widget picker
@Composable
fun WidgetPickerScreen(vm: MainViewModel) {
    val providers = remember { vm.widgets.providers() }
    var q by remember { mutableStateOf("") }
    val shown = remember(q, providers) {
        providers.filter { q.isBlank() || vm.widgets.label(it).contains(q, true) || vm.widgets.appLabel(it).contains(q, true) }
            .groupBy { vm.widgets.appLabel(it) }.toSortedMap()
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.overlay = if (vm.pickerTarget == "HOME") Overlay.NONE else Overlay.WIDGET_PANEL }) { Text("‹ Back") }
            Text("Add widget", fontSize = 22.sp)
        }
        OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Search widgets") }, modifier = Modifier.fillMaxWidth())
        if (shown.isEmpty()) Text("No widgets found.", modifier = Modifier.padding(16.dp))
        LazyColumn {
            shown.forEach { (app, list) ->
                item(key = "a$app") { Text(app, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }
                items(list, key = { it.provider.flattenToString() + it.hashCode() }) { info ->
                    val preview by produceState<ImageBitmap?>(null, info) {
                        value = withContext(Dispatchers.IO) {
                            vm.widgets.preview(info)?.let { d ->
                                val w = d.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(480) ?: 240
                                val h = d.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(480) ?: 160
                                try { d.toBitmap(w, h, Bitmap.Config.ARGB_8888).asImageBitmap() } catch (e: Exception) { null }
                            }
                        }
                    }
                    val (sx, sy) = vm.widgets.defaultSpan(info)
                    Row(Modifier.fillMaxWidth().clickable { vm.addWidget(info) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(96.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            preview?.let { Image(it, null, Modifier.padding(4.dp).fillMaxSize()) } ?: Text("No preview", fontSize = 11.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(vm.widgets.label(info), fontSize = 16.sp)
                            Text("$sx × $sy" + if (vm.widgets.isResizable(info)) " · resizable" else "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Widget settings
@Composable
fun WidgetsSettingsScreen(vm: MainViewModel, s: LauncherSettings) {
    val items by vm.homeItems.collectAsStateWithLifecycle()
    val all = items.filter { it.type == ItemType.WIDGET || it.type == ItemType.WIDGET_STACK }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(16.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.overlay = Overlay.SETTINGS }) { Text("‹ Back") }
            Text("Widgets", fontSize = 22.sp)
        }
        Row(Modifier.fillMaxWidth().clickable { vm.set(Keys.showWidgetsOnHome, !s.showWidgetsOnHome) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Show widgets on home screen", Modifier.weight(1f)); Switch(s.showWidgetsOnHome, { vm.set(Keys.showWidgetsOnHome, it) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Widget panel sections: ${s.panelSections}", Modifier.weight(1f))
            TextButton(onClick = { vm.removePanelSection() }) { Text("−") }
            TextButton(onClick = { vm.addPanelSection() }) { Text("+") }
        }
        Row {
            Button(onClick = { vm.openWidgetPicker("HOME") }) { Text("Add to home") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { vm.openWidgetPicker("PANEL", 0) }) { Text("Add to panel") }
        }
        Text("Widgets are real Android app widgets hosted by Aethryon. Their data cannot be moved to another device, so after a restore they show \"unavailable\" with a Rebind button.", fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp))
        if (all.isEmpty()) Text("No widgets placed.")
        all.forEach { w ->
            val st = WidgetStyle.parse(w.extra)
            val provider = w.component?.let { android.content.ComponentName.unflattenFromString(it)?.packageName } ?: "Stack"
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text((if (w.type == ItemType.WIDGET_STACK) "Widget stack" else provider) + "  ·  " + w.container.lowercase(), fontSize = 15.sp)
                Row {
                    TextButton(onClick = { vm.updateWidgetStyle(w.id, st.copy(hidden = !st.hidden)) }) { Text(if (st.hidden) "Show" else "Hide") }
                    TextButton(onClick = { vm.widgetStyleItem = w }) { Text("Appearance") }
                    if (w.container != Container.STACK) TextButton(onClick = { vm.widgetEditItem = w }) { Text("Size / move") }
                    TextButton(onClick = { vm.removeItem(w.id) }) { Text("Remove") }
                }
            }
        }
    }
}
