package com.aethryon.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import com.aethryon.launcher.domain.WidgetStyle
import com.aethryon.launcher.data.settings.DrawerSort
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.db.Container
import com.aethryon.launcher.data.db.ItemType
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.data.settings.LayoutMode
import com.aethryon.launcher.domain.Workspace

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    Text(text, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp))
}

@Composable
fun Dialogs(vm: MainViewModel, s: LauncherSettings) {
    val items by vm.homeItems.collectAsStateWithLifecycle()
    val appMap by vm.appByKey.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    val canRedo by vm.canRedo.collectAsStateWithLifecycle()
    val cats by vm.customCategories.collectAsStateWithLifecycle()
    val assigns by vm.assignments.collectAsStateWithLifecycle()
    val notifs by vm.notifications.collectAsStateWithLifecycle()
    val excluded by vm.excluded.collectAsStateWithLifecycle()

    // ----- app action sheet -----
    vm.sheetApp?.let { app ->
        val shortcuts = remember(app.key) { vm.shortcutsFor(app) }
        AlertDialog(
            onDismissRequest = { vm.sheetApp = null },
            title = { Text(app.label) },
            confirmButton = {},
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    shortcuts.forEach { sc -> MenuItem(sc.shortLabel?.toString() ?: "Shortcut") { vm.startShortcut(sc); vm.sheetApp = null; vm.overlay = Overlay.NONE } }
                    if (s.notifPreviews) notifs.filter { it.pkg == app.packageName && !it.summary }.take(3).forEach { n ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text((n.title ?: "") + (n.text?.let { " · $it" } ?: ""), fontSize = 12.sp, maxLines = 2, modifier = Modifier.weight(1f))
                            if (n.clearable) TextButton(onClick = { vm.dismissNotification(n.key) }) { Text("✕") }
                        }
                    }
                    MenuItem("App info") { vm.openAppInfo(app); vm.sheetApp = null }
                    MenuItem("Uninstall") { vm.uninstall(app); vm.sheetApp = null }
                    MenuItem("Add to home screen") { vm.addAppToHome(app); vm.sheetApp = null }
                    MenuItem("Add to dock") { vm.addAppToDock(app); vm.sheetApp = null }
                    MenuItem(if (vm.isFavorite(app)) "Remove from favorites" else "Add to favorites") { vm.toggleFavorite(app); vm.sheetApp = null }
                    MenuItem("Customize icon and label…") { vm.customizeApp = app; vm.sheetApp = null }
                    MenuItem("Rename") { vm.renameApp = app; vm.sheetApp = null }
                    MenuItem("Categories…") { vm.categoryApp = listOf(app); vm.sheetApp = null }
                    MenuItem("Search alias…") { vm.aliasApp = app; vm.sheetApp = null }
                    MenuItem(if (app.key in excluded) "Include in search" else "Exclude from search") { vm.setExcluded(app.key, app.key !in excluded); vm.sheetApp = null }
                    MenuItem("Notification settings") { vm.openAppNotifSettings(app); vm.sheetApp = null }
                    if (s.drawerSort == DrawerSort.CUSTOM) {
                        MenuItem("Move earlier in drawer") { vm.moveCustom(app, -1) }
                        MenuItem("Move later in drawer") { vm.moveCustom(app, 1) }
                    }
                    MenuItem("Hide from Aethryon") { vm.hide(app); vm.sheetApp = null }
                    MenuItem("Select multiple") { vm.selection = setOf(app.key); vm.sheetApp = null }
                }
            }
        )
    }

    vm.customizeApp?.let { app -> AppCustomizeDialog(vm, app) { vm.customizeApp = null } }

    // ----- search alias -----
    vm.aliasApp?.let { app ->
        var text by remember(app.key) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.aliasApp = null },
            title = { Text("Search alias for ${app.label}") },
            text = { OutlinedTextField(text, { text = it }, singleLine = true, label = { Text("Alias, e.g. \"cam\"") }) },
            confirmButton = { TextButton(onClick = { vm.setAlias(app, text); vm.aliasApp = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { vm.aliasApp = null }) { Text("Cancel") } }
        )
    }

    // ----- rename -----
    vm.renameApp?.let { app ->
        var text by remember(app.key) { mutableStateOf(app.label) }
        AlertDialog(
            onDismissRequest = { vm.renameApp = null },
            title = { Text("Rename app") },
            text = { OutlinedTextField(text, { text = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.setLabel(app, text); vm.renameApp = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { vm.setLabel(app, ""); vm.renameApp = null }) { Text("Reset") } }
        )
    }

    // ----- category assignment -----
    if (vm.categoryApp.isNotEmpty()) {
        val targets = vm.categoryApp
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.categoryApp = emptyList(); vm.selection = emptySet() },
            title = { Text("Categories") },
            confirmButton = { TextButton(onClick = { vm.categoryApp = emptyList(); vm.selection = emptySet() }) { Text("Done") } },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    cats.forEach { c ->
                        val all = targets.all { t -> assigns.any { it.key == t.key && it.categoryId == c.id } }
                        Row(Modifier.fillMaxWidth().clickable { vm.setCategory(targets, c.id, !all) }, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Checkbox(checked = all, onCheckedChange = { vm.setCategory(targets, c.id, it) })
                            Text(c.name)
                        }
                    }
                    OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text("New category") }, modifier = Modifier.padding(top = 8.dp))
                    TextButton(onClick = { vm.createCategory(newName); newName = "" }) { Text("Create") }
                }
            }
        )
    }

    // ----- home screen menu -----
    if (vm.homeMenu) {
        AlertDialog(
            onDismissRequest = { vm.homeMenu = false },
            title = { Text("Home screen") },
            confirmButton = {},
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    MenuItem("Add page") { vm.addPage(); vm.homeMenu = false }
                    MenuItem("Remove last page") { vm.removeLastPage(); vm.homeMenu = false }
                    if (canUndo) MenuItem("Undo") { vm.undo(); vm.homeMenu = false }
                    if (canRedo) MenuItem("Redo") { vm.redo(); vm.homeMenu = false }
                    MenuItem("Add widget") { vm.openWidgetPicker("HOME"); vm.homeMenu = false }
                    MenuItem("Widget panel") { vm.overlay = Overlay.WIDGET_PANEL; vm.homeMenu = false }
                    MenuItem("Quick panel") { vm.overlay = Overlay.QUICK_PANEL; vm.homeMenu = false }
                    MenuItem("Dashboard") { vm.overlay = Overlay.DASHBOARD; vm.homeMenu = false }
                    MenuItem("Themes") { vm.overlay = Overlay.THEMES; vm.homeMenu = false }
                    MenuItem("Add website shortcut") { vm.shortcutDialog = true; vm.homeMenu = false }
                    MenuItem("Shortcuts and gestures") { vm.overlay = Overlay.SHORTCUTS; vm.homeMenu = false }
                    MenuItem(if (s.locked) "Unlock home screen" else "Lock home screen") { vm.set(Keys.locked, !s.locked); vm.homeMenu = false }
                    MenuItem("Layouts") { vm.overlay = Overlay.LAYOUTS; vm.homeMenu = false }
                    MenuItem("Settings") { vm.overlay = Overlay.SETTINGS; vm.homeMenu = false }
                }
            }
        )
    }

    // ----- website shortcut -----
    if (vm.shortcutDialog) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { vm.shortcutDialog = false },
            title = { Text("Website shortcut") },
            text = {
                Column {
                    OutlinedTextField(title, { title = it }, singleLine = true, label = { Text("Name") })
                    OutlinedTextField(url, { url = it }, singleLine = true, label = { Text("URL") }, modifier = Modifier.padding(top = 8.dp))
                }
            },
            confirmButton = { TextButton(onClick = { vm.addWebShortcut(title, url); vm.shortcutDialog = false }) { Text("Add") } },
            dismissButton = { TextButton(onClick = { vm.shortcutDialog = false }) { Text("Cancel") } }
        )
    }

    // ----- home item menu -----
    vm.homeItemMenu?.let { item ->
        val app = item.component?.let { appMap[it] }
        val shortcuts = remember(item.id) { app?.let { vm.shortcutsFor(it) } ?: emptyList() }
        AlertDialog(
            onDismissRequest = { vm.homeItemMenu = null },
            title = { Text(app?.label ?: item.title ?: if (item.type == ItemType.WIDGET || item.type == ItemType.WIDGET_STACK) "Widget" else "Item") },
            confirmButton = {},
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    when (item.type) {
                        ItemType.FOLDER -> {
                            MenuItem("Open") { vm.openFolderId = item.id; vm.homeItemMenu = null }
                            MenuItem("Dissolve folder") { vm.deleteFolder(item.id); vm.homeItemMenu = null }
                        }
                        ItemType.WIDGET, ItemType.WIDGET_STACK -> {
                            if (item.container == Container.DESKTOP) MenuItem("Edit by dragging") { vm.widgetEditId = item.id; vm.homeItemMenu = null }
                            MenuItem("Resize / move (buttons)") { vm.widgetEditItem = item; vm.homeItemMenu = null }
                            MenuItem("Appearance") { vm.widgetStyleItem = item; vm.homeItemMenu = null }
                            if (item.type == ItemType.WIDGET && item.container == Container.DESKTOP) MenuItem("Stack with other widgets") { vm.makeStack(item.id); vm.homeItemMenu = null }
                            if (item.type == ItemType.WIDGET_STACK) {
                                MenuItem("Add widget to stack") { vm.openWidgetPicker("STACK", item.id); vm.homeItemMenu = null }
                                MenuItem("Next widget in stack") { vm.cycleStack(item.id, 1) }
                            }
                            if (item.type == ItemType.WIDGET && vm.widgets.info(item.widgetId) == null) MenuItem("Rebind widget") { vm.rebindWidget(item); vm.homeItemMenu = null }
                        }
                        ItemType.APP -> if (app != null) {
                            shortcuts.forEach { sc -> MenuItem(sc.shortLabel?.toString() ?: "Shortcut") { vm.startShortcut(sc); vm.homeItemMenu = null } }
                            MenuItem("App info") { vm.openAppInfo(app); vm.homeItemMenu = null }
                            MenuItem("Uninstall") { vm.uninstall(app); vm.homeItemMenu = null }
                        }
                    }
                    if (item.container == Container.FOLDER) MenuItem("Move to home screen") { vm.removeFromFolder(item.id); vm.homeItemMenu = null }
                    MenuItem("Remove from home screen") { vm.removeItem(item.id); vm.homeItemMenu = null }
                }
            }
        )
    }

    // ----- folder view -----
    vm.openFolderId?.let { fid ->
        val folder = items.find { it.id == fid }
        if (folder == null) { vm.openFolderId = null } else {
            val children = Workspace.folderChildren(items, fid)
            var name by remember(fid) { mutableStateOf(folder.title ?: "Folder") }
            Dialog(onDismissRequest = { vm.renameFolder(fid, name); vm.openFolderId = null }) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(16.dp)) {
                        OutlinedTextField(name, { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { vm.renameFolder(fid, name) }),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done))
                        LazyVerticalGrid(GridCells.Fixed(3), modifier = Modifier.heightIn(max = 360.dp).padding(top = 8.dp)) {
                            items(children, key = { it.id }) { c ->
                                val a = c.component?.let { appMap[it] }
                                if (a != null) AppCell(vm, a, 48.dp, true, 12, MaterialTheme.colorScheme.onSurface,
                                    onClick = { vm.openFolderId = null; vm.launchApp(a) }, onLongClick = { vm.homeItemMenu = c })
                            }
                        }
                        Row {
                            TextButton(onClick = { vm.deleteFolder(fid) }) { Text("Dissolve") }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { vm.renameFolder(fid, name); vm.openFolderId = null }) { Text("Close") }
                        }
                    }
                }
            }
        }
    }

    // ----- widget size / move -----
    vm.widgetEditItem?.let { w0 ->
        val w = items.find { it.id == w0.id }
        if (w == null) { vm.widgetEditItem = null } else {
            val panel = w.container == Container.PANEL
            AlertDialog(
                onDismissRequest = { vm.widgetEditItem = null },
                title = { Text("Resize / move") },
                confirmButton = { TextButton(onClick = { vm.widgetEditItem = null }) { Text("Done") } },
                text = {
                    Column {
                        if (!panel) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Width ${w.spanX}", Modifier.weight(1f))
                            TextButton(onClick = { vm.resizeWidget(w.id, -1, 0) }) { Text("−") }
                            TextButton(onClick = { vm.resizeWidget(w.id, 1, 0) }) { Text("+") }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Height ${w.spanY}", Modifier.weight(1f))
                            TextButton(onClick = { vm.resizeWidget(w.id, 0, -1) }) { Text("−") }
                            TextButton(onClick = { vm.resizeWidget(w.id, 0, 1) }) { Text("+") }
                        }
                        Text(if (panel) "Order in panel" else "Move", modifier = Modifier.padding(top = 8.dp))
                        Row {
                            if (!panel) TextButton(onClick = { vm.moveWidget(w.id, -1, 0) }) { Text("←") }
                            TextButton(onClick = { vm.moveWidget(w.id, 0, -1) }) { Text("↑") }
                            TextButton(onClick = { vm.moveWidget(w.id, 0, 1) }) { Text("↓") }
                            if (!panel) TextButton(onClick = { vm.moveWidget(w.id, 1, 0) }) { Text("→") }
                        }
                    }
                }
            )
        }
    }

    // ----- widget appearance -----
    vm.widgetStyleItem?.let { w0 ->
        val w = items.find { it.id == w0.id }
        if (w == null) { vm.widgetStyleItem = null } else {
            val st = WidgetStyle.parse(w.extra)
            var pad by remember(w.id) { mutableFloatStateOf(st.padDp.toFloat()) }
            var radius by remember(w.id) { mutableFloatStateOf(st.radiusDp.toFloat()) }
            AlertDialog(
                onDismissRequest = { vm.widgetStyleItem = null },
                title = { Text("Widget appearance") },
                confirmButton = { TextButton(onClick = { vm.widgetStyleItem = null }) { Text("Done") } },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text("Spacing: ${pad.toInt()} dp")
                        Slider(pad, { pad = it }, valueRange = 0f..32f, onValueChangeFinished = { vm.updateWidgetStyle(w.id, WidgetStyle.parse(w.extra).copy(padDp = pad.toInt())) })
                        Text("Corner radius: ${radius.toInt()} dp")
                        Slider(radius, { radius = it }, valueRange = 0f..48f, onValueChangeFinished = { vm.updateWidgetStyle(w.id, WidgetStyle.parse(w.extra).copy(radiusDp = radius.toInt())) })
                        Text("Background")
                        Row {
                            listOf("None" to 0L, "Dim" to 0x66000000L, "Light" to 0x44FFFFFFL, "Dark" to 0xFF1B1340L, "White" to 0xFFFFFFFFL).forEach { (n, c) ->
                                TextButton(onClick = { vm.updateWidgetStyle(w.id, WidgetStyle.parse(w.extra).copy(bg = c)) }) { Text(n, fontSize = 12.sp) }
                            }
                        }
                        Text("Not every widget supports a custom background; the box is drawn behind the widget.", fontSize = 11.sp)
                    }
                }
            )
        }
    }
}
