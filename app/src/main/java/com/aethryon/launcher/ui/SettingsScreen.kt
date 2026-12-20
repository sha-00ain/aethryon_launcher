package com.aethryon.launcher.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.apps.DefaultLauncher
import com.aethryon.launcher.data.settings.*

@Composable
private fun Header(t: String) { Text(t, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, modifier = Modifier.padding(top = 22.dp, bottom = 6.dp)) }

@Composable
private fun SwitchRow(title: String, desc: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontSize = 16.sp); desc?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) } }
        Switch(checked, onChange)
    }
}

@Composable
private fun SliderRow(title: String, value: Int, range: IntRange, onDone: (Int) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(Modifier.padding(vertical = 4.dp)) {
        Text("$title: ${v.toInt()}", fontSize = 15.sp)
        Slider(v, { v = it }, valueRange = range.first.toFloat()..range.last.toFloat(), steps = (range.last - range.first - 1).coerceAtLeast(0),
            onValueChangeFinished = { onDone(v.toInt()) })
    }
}

@Composable
private fun <T> ChoiceRow(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(title, fontSize = 15.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { o -> FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) }) }
        }
    }
}

@Composable
private fun LinkRow(title: String, desc: String? = null, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp)) {
        Text(title, fontSize = 16.sp); desc?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) }
    }
}

private val webPresets = listOf(
    "DuckDuckGo" to "https://duckduckgo.com/?q=%s",
    "Google" to "https://www.google.com/search?q=%s",
    "Bing" to "https://www.bing.com/search?q=%s",
    "Brave" to "https://search.brave.com/search?q=%s",
    "Startpage" to "https://www.startpage.com/do/search?q=%s"
)

@Composable
fun SettingsScreen(vm: MainViewModel, s: LauncherSettings) {
    val ctx = LocalContext.current
    var customUrl by remember(s.webProviderUrl) { mutableStateOf(s.webProviderUrl) }
    var customName by remember(s.webProviderName) { mutableStateOf(s.webProviderName) }
    var isDefault by remember { mutableStateOf(DefaultLauncher.isDefault(ctx)) }
    var confirmReset by remember { mutableStateOf(false) }
    val homeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { isDefault = DefaultLauncher.isDefault(ctx) }
    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.contactsPermissionChanged() }
    var contactsOk by remember { mutableStateOf(vm.hasContactsPermission()) }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.overlay = Overlay.NONE }) { Text("‹ Back") }
            Text("Settings", fontSize = 22.sp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            run {
                Header("General")
                LinkRow("Default launcher", if (isDefault) "Aethryon is your home app" else "Not default. Tap to choose Aethryon.") {
                    homeLauncher.launch(DefaultLauncher.requestIntent(ctx))
                }
                ChoiceRow("Theme", ThemeMode.values().toList(), s.theme, { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }) { vm.set(Keys.theme, it.name) }

                Header("Layout")
                LinkRow("Layout: ${s.layout.title}", "Change layout and see previews") { vm.overlay = Overlay.LAYOUTS }
                s.previousLayout?.let { p -> LinkRow("Restore previous layout (${p.title})") { vm.restorePreviousLayout() } }
                LinkRow("Reset ${s.layout.title} appearance settings", "Keeps your apps, folders and favorites") { vm.resetLayoutSettings(s.layout) }

                Header("Classic / Hybrid home screen")
                SliderRow("Rows", s.rows, 3..8) { vm.setGrid(it, s.cols) }
                SliderRow("Columns", s.cols, 3..6) { vm.setGrid(s.rows, it) }
                SliderRow("Icon size (dp)", s.iconSizeDp, 36..80) { vm.set(Keys.iconSizeDp, it) }
                SwitchRow("Show labels", null, s.showLabels) { vm.set(Keys.showLabels, it) }
                SliderRow("Label size (sp)", s.labelSizeSp, 9..16) { vm.set(Keys.labelSizeSp, it) }
                SliderRow("Cell padding (dp)", s.cellPaddingDp, 0..16) { vm.set(Keys.cellPaddingDp, it) }
                SliderRow("Screen padding (dp)", s.screenPaddingDp, 0..32) { vm.set(Keys.screenPaddingDp, it) }
                SwitchRow("Lock home screen", "Prevents moving or removing items", s.locked) { vm.set(Keys.locked, it) }
                LinkRow("Clear home screen arrangement", "You can undo this from the home screen menu") { vm.clearWorkspace() }

                Header("Minimal layout")
                SliderRow("Font size (sp)", s.minimalFontSp, 16..40) { vm.set(Keys.minimalFontSp, it) }
                SwitchRow("Show icons", null, s.minimalShowIcons) { vm.set(Keys.minimalShowIcons, it) }
                SliderRow("Icon size (dp)", s.minimalIconDp, 24..56) { vm.set(Keys.minimalIconDp, it) }
                SliderRow("Item spacing (dp)", s.minimalSpacingDp, 0..28) { vm.set(Keys.minimalSpacingDp, it) }
                SwitchRow("Show clock", null, s.minimalShowClock) { vm.set(Keys.minimalShowClock, it) }
                SwitchRow("Show date", null, s.minimalShowDate) { vm.set(Keys.minimalShowDate, it) }
                SwitchRow("24-hour clock", null, s.minimal24h) { vm.set(Keys.minimal24h, it) }

                Header("Smart layout")
                SliderRow("Columns", s.smartColumns, 3..6) { vm.set(Keys.smartColumns, it) }

                Header("App drawer")
                ChoiceRow("Default view", DrawerMode.values().toList(), s.drawerMode, { it.title }) { vm.set(Keys.drawerMode, it.name) }
                SliderRow("Grid columns", s.drawerColumns, 3..6) { vm.set(Keys.drawerColumns, it) }
                LinkRow("Hidden apps", "Restore apps you hid") { vm.overlay = Overlay.HIDDEN_APPS }

                Header("Categories")
                SwitchRow("Automatic categorization", "Uses app metadata only, computed locally", s.autoCategorize) { vm.set(Keys.autoCategorize, it) }
                LinkRow("Manage categories", "Create, rename, reorder and delete") { vm.overlay = Overlay.CATEGORIES }

                Header("Search providers")
                SwitchRow("Apps", null, s.searchApps) { vm.set(Keys.searchApps, it) }
                SwitchRow("Contacts", if (contactsOk) "Permission granted" else "Needs contacts permission", s.searchContacts) {
                    vm.set(Keys.searchContacts, it)
                    if (it && !vm.hasContactsPermission()) contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                }
                if (!contactsOk) LinkRow("Grant contacts permission") { contactsLauncher.launch(Manifest.permission.READ_CONTACTS); contactsOk = vm.hasContactsPermission() }
                SwitchRow("System settings", null, s.searchSettings) { vm.set(Keys.searchSettings, it) }
                SwitchRow("Calculator", null, s.searchCalculator) { vm.set(Keys.searchCalculator, it) }
                SwitchRow("Web search", null, s.searchWeb) { vm.set(Keys.searchWeb, it) }
                SwitchRow("Search history", "Stored only on this device", s.searchHistory) { vm.set(Keys.searchHistory, it) }
                SwitchRow("Open keyboard automatically", null, s.keyboardAutoOpen) { vm.set(Keys.keyboardAutoOpen, it) }
                ChoiceRow("Web provider", webPresets, webPresets.firstOrNull { it.second == s.webProviderUrl } ?: ("Custom" to s.webProviderUrl), { it.first }) {
                    vm.set(Keys.webProviderName, it.first); vm.set(Keys.webProviderUrl, it.second)
                }
                OutlinedTextField(customName, { customName = it }, singleLine = true, label = { Text("Custom provider name") }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                OutlinedTextField(customUrl, { customUrl = it }, singleLine = true, label = { Text("Custom URL (use %s for the query)") }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                TextButton(onClick = {
                    if (customUrl.contains("%s") && (customUrl.startsWith("https://") || customUrl.startsWith("http://")) && customName.isNotBlank()) {
                        vm.set(Keys.webProviderName, customName.trim()); vm.set(Keys.webProviderUrl, customUrl.trim())
                    }
                }) { Text("Save custom provider") }
                LinkRow("Clear search history") { vm.clearSearchHistory() }

                Header("Reset")
                if (!confirmReset) LinkRow("Reset all settings", "Apps, folders and favorites are kept") { confirmReset = true }
                else Row { TextButton(onClick = { vm.resetAllSettings(); confirmReset = false }) { Text("Confirm reset") }; TextButton(onClick = { confirmReset = false }) { Text("Cancel") } }

                Header("About")
                Text("Aethryon 0.2.0 · free, no ads, no tracking. Gestures, widgets and notifications arrive in the next build step.", fontSize = 13.sp)
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun LayoutsScreen(vm: MainViewModel, s: LauncherSettings) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.overlay = Overlay.NONE }) { Text("‹ Back") }
            Text("Layouts", fontSize = 22.sp)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(LayoutMode.values().toList()) { m ->
                Row(
                    Modifier.fillMaxWidth().border(2.dp, if (m == s.layout) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
                        .clickable { vm.switchLayout(m); vm.overlay = Overlay.NONE }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LayoutPreview(m, Modifier.size(width = 64.dp, height = 110.dp))
                    Spacer(Modifier.width(16.dp))
                    Column { Text(m.title + if (m == s.layout) "  (current)" else "", fontSize = 18.sp); Text(m.description, fontSize = 13.sp) }
                }
            }
            item { s.previousLayout?.let { p -> TextButton(onClick = { vm.restorePreviousLayout(); vm.overlay = Overlay.NONE }) { Text("Restore previous layout (${p.title})") } } }
        }
    }
}

@Composable
private fun LayoutPreview(m: LayoutMode, modifier: Modifier) {
    val fg = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier) {
        drawRoundRect(bg, size = size, cornerRadius = CornerRadius(14f, 14f))
        val w = size.width; val h = size.height
        when (m) {
            LayoutMode.MINIMAL -> {
                drawRoundRect(fg, Offset(w * 0.12f, h * 0.1f), Size(w * 0.5f, h * 0.07f), CornerRadius(4f, 4f))
                for (i in 0 until 4) drawRoundRect(fg.copy(alpha = 0.6f), Offset(w * 0.12f, h * (0.5f + i * 0.1f)), Size(w * (0.7f - i * 0.1f), h * 0.05f), CornerRadius(4f, 4f))
            }
            LayoutMode.CLASSIC -> {
                for (r in 0 until 4) for (c in 0 until 3) drawRoundRect(fg.copy(alpha = 0.7f), Offset(w * (0.12f + c * 0.28f), h * (0.08f + r * 0.18f)), Size(w * 0.2f, w * 0.2f), CornerRadius(8f, 8f))
                drawRoundRect(fg, Offset(w * 0.08f, h * 0.84f), Size(w * 0.84f, h * 0.1f), CornerRadius(10f, 10f))
            }
            LayoutMode.SMART -> {
                for (g in 0 until 3) {
                    drawRoundRect(fg, Offset(w * 0.1f, h * (0.08f + g * 0.3f)), Size(w * 0.3f, h * 0.03f), CornerRadius(3f, 3f))
                    for (c in 0 until 3) drawRoundRect(fg.copy(alpha = 0.6f), Offset(w * (0.1f + c * 0.28f), h * (0.14f + g * 0.3f)), Size(w * 0.2f, w * 0.2f), CornerRadius(8f, 8f))
                }
            }
            LayoutMode.HYBRID -> {
                drawRoundRect(fg, Offset(w * 0.12f, h * 0.08f), Size(w * 0.5f, h * 0.07f), CornerRadius(4f, 4f))
                for (c in 0 until 3) drawRoundRect(fg, Offset(w * (0.12f + c * 0.26f), h * 0.2f), Size(w * 0.18f, w * 0.18f), CornerRadius(8f, 8f))
                for (r in 0 until 2) for (c in 0 until 3) drawRoundRect(fg.copy(alpha = 0.6f), Offset(w * (0.12f + c * 0.28f), h * (0.42f + r * 0.18f)), Size(w * 0.2f, w * 0.2f), CornerRadius(8f, 8f))
            }
        }
    }
}

@Composable
fun HiddenAppsScreen(vm: MainViewModel) {
    val all by vm.allApps.collectAsStateWithLifecycle()
    val hidden by vm.hiddenKeys.collectAsStateWithLifecycle()
    val list = all.filter { it.key in hidden }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.overlay = Overlay.SETTINGS }) { Text("‹ Back") }
            Text("Hidden apps", fontSize = 22.sp)
        }
        Text("Hiding only removes an app from Aethryon. It stays visible in Android settings and other launchers.", fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        if (list.isEmpty()) Text("No hidden apps.")
        LazyColumn {
            items(list, key = { it.key }) { app ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(vm, app, 40.dp); Spacer(Modifier.width(12.dp))
                    Text(app.label, Modifier.weight(1f))
                    TextButton(onClick = { vm.unhide(app.key) }) { Text("Restore") }
                }
            }
        }
    }
}

@Composable
fun CategoriesScreen(vm: MainViewModel) {
    val cats by vm.customCategories.collectAsStateWithLifecycle()
    var newName by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<com.aethryon.launcher.data.db.CategoryEntity?>(null) }
    var editText by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.overlay = Overlay.SETTINGS }) { Text("‹ Back") }
            Text("Categories", fontSize = 22.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text("New category") }, modifier = Modifier.weight(1f))
            TextButton(onClick = { vm.createCategory(newName); newName = "" }) { Text("Add") }
        }
        Text("Assign apps by long-pressing an app and choosing \"Categories…\".", fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        LazyColumn {
            items(cats, key = { it.id }) { c ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(c.name, Modifier.weight(1f), fontSize = 17.sp)
                    TextButton(onClick = { vm.moveCategory(c, -1) }) { Text("↑") }
                    TextButton(onClick = { vm.moveCategory(c, 1) }) { Text("↓") }
                    TextButton(onClick = { editing = c; editText = c.name }) { Text("Rename") }
                    TextButton(onClick = { vm.deleteCategory(c.id) }) { Text("Delete") }
                }
            }
        }
    }
    editing?.let { c ->
        AlertDialog(
            onDismissRequest = { editing = null }, title = { Text("Rename category") },
            text = { OutlinedTextField(editText, { editText = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.renameCategory(c, editText); editing = null }) { Text("Save") } }
        )
    }
}
