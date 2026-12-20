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
    Text(text, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp))
}

@Composable
fun Dialogs(vm: MainViewModel, s: LauncherSettings) {
    val items by vm.homeItems.collectAsStateWithLifecycle()
    val appMap by vm.appByKey.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    val canRedo by vm.canRedo.collectAsStateWithLifecycle()
    val cats by vm.customCategories.collectAsStateWithLifecycle()
    val assigns by vm.assignments.collectAsStateWithLifecycle()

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
                    MenuItem("App info") { vm.openAppInfo(app); vm.sheetApp = null }
                    MenuItem("Uninstall") { vm.uninstall(app); vm.sheetApp = null }
                    MenuItem("Add to home screen") { vm.addAppToHome(app); vm.sheetApp = null }
                    MenuItem("Add to dock") { vm.addAppToDock(app); vm.sheetApp = null }
                    MenuItem(if (vm.isFavorite(app)) "Remove from favorites" else "Add to favorites") { vm.toggleFavorite(app); vm.sheetApp = null }
                    MenuItem("Rename") { vm.renameApp = app; vm.sheetApp = null }
                    MenuItem("Categories…") { vm.categoryApp = listOf(app); vm.sheetApp = null }
                    MenuItem("Hide from Aethryon") { vm.hide(app); vm.sheetApp = null }
                    MenuItem("Select multiple") { vm.selection = setOf(app.key); vm.sheetApp = null }
                }
            }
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
                    MenuItem("Add website shortcut") { vm.shortcutDialog = true; vm.homeMenu = false }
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
            title = { Text(app?.label ?: item.title ?: "Item") },
            confirmButton = {},
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    when (item.type) {
                        ItemType.FOLDER -> {
                            MenuItem("Open") { vm.openFolderId = item.id; vm.homeItemMenu = null }
                            MenuItem("Dissolve folder") { vm.deleteFolder(item.id); vm.homeItemMenu = null }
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
}
