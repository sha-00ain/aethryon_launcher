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
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.aethryon.launcher.domain.Matching

import com.aethryon.launcher.data.settings.*

// ======================================================================= shared kit
@Composable internal fun SHeader(t: String) { Text(t, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, modifier = Modifier.padding(top = 22.dp, bottom = 6.dp)) }

@Composable
internal fun SSwitch(title: String, desc: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontSize = 16.sp); desc?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) } }
        Switch(checked, onChange)
    }
}

@Composable
internal fun SSlider(title: String, value: Int, range: IntRange, unit: String = "", onDone: (Int) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(Modifier.padding(vertical = 4.dp)) {
        Text("$title: ${v.toInt()}$unit", fontSize = 15.sp)
        Slider(v, { v = it }, valueRange = range.first.toFloat()..range.last.toFloat(), steps = (range.last - range.first - 1).coerceAtLeast(0),
            onValueChangeFinished = { onDone(v.toInt()) })
    }
}

@Composable
internal fun <T> SChoice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(title, fontSize = 15.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { o -> FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) }) }
        }
    }
}

@Composable
internal fun SLink(title: String, desc: String? = null, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp)) {
        Text(title, fontSize = 16.sp); desc?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) }
    }
}

@Composable
internal fun SResetRow(what: String, onConfirm: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    if (!ask) SLink("Reset $what", "Restores defaults for this section only") { ask = true }
    else Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Reset $what?", Modifier.weight(1f))
        TextButton(onClick = { onConfirm(); ask = false }) { Text("Reset") }
        TextButton(onClick = { ask = false }) { Text("Cancel") }
    }
}

@Composable
internal fun SPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            Text(title, fontSize = 22.sp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            content()
            Spacer(Modifier.height(32.dp))
        }
    }
}

internal fun parseHexColor(s: String): Long? {
    val h = s.trim().removePrefix("#")
    val v = h.toLongOrNull(16) ?: return null
    return when (h.length) { 6 -> 0xFF000000L or v; 8 -> v; else -> null }
}

private val swatches = listOf(0xFFB9A6FFL, 0xFF5B46C9L, 0xFF4FC3F7L, 0xFF81C784L, 0xFFFFD54FL, 0xFFFF8A65L, 0xFFD81B60L, 0xFF7E57C2L,
    0xFF000000L, 0xFF12101CL, 0xFF1B1340L, 0xFF424242L, 0xFF9E9E9EL, 0xFFEEEEEEL, 0xFFFBF9FFL, 0xFFFFFFFFL)

@Composable
internal fun ColorRow(title: String, value: Long, autoLabel: String = "Auto", onChange: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(if (value == 0L) MaterialTheme.colorScheme.surfaceVariant else Color(value)), contentAlignment = Alignment.Center) {
            if (value == 0L) Text("A", fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            Text(if (value == 0L) autoLabel else "#" + java.lang.Long.toHexString(value).uppercase().padStart(8, '0'), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        }
    }
    if (open) {
        var hex by remember { mutableStateOf(if (value == 0L) "" else java.lang.Long.toHexString(value).uppercase().padStart(8, '0')) }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            confirmButton = { TextButton(onClick = { parseHexColor(hex)?.let { onChange(it); open = false } }) { Text("Apply") } },
            dismissButton = { Row { TextButton(onClick = { onChange(0L); open = false }) { Text(autoLabel) }; TextButton(onClick = { open = false }) { Text("Cancel") } } },
            text = {
                Column {
                    OutlinedTextField(hex, { hex = it }, singleLine = true, label = { Text("Hex, e.g. 5B46C9 or FF5B46C9") })
                    Spacer(Modifier.height(8.dp))
                    swatches.chunked(8).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                            row.forEach { c -> Box(Modifier.size(28.dp).clip(CircleShape).background(Color(c)).clickable { hex = java.lang.Long.toHexString(c).uppercase() }) }
                        }
                    }
                }
            }
        )
    }
}

// ======================================================================= settings hub
class SettingsCat(val key: String, val title: String, val desc: String, val overlay: Overlay?)

val SETTINGS_CATS = listOf(
    SettingsCat("general", "General", "Default launcher, theme mode, wallpaper", null),
    SettingsCat("home", "Home screen", "Grid, icon size, labels, lock", null),
    SettingsCat("layouts", "Layouts", "Choose a layout and tune each one", null),
    SettingsCat("drawer", "App drawer", "Views, sorting, columns", null),
    SettingsCat("categories", "Categories", "Automatic and custom categories, hidden apps", Overlay.CATEGORIES),
    SettingsCat("search", "Search", "Providers, priority, aliases, appearance, history", Overlay.SEARCH_SETTINGS),
    SettingsCat("gestures", "Gestures", "Taps, swipes, pinches and their actions", Overlay.GESTURES),
    SettingsCat("shortcuts", "Shortcuts", "Website, system and app shortcuts", Overlay.SHORTCUTS),
    SettingsCat("widgets", "Widgets", "Home widgets, panel, stacks, appearance", Overlay.WIDGETS_SETTINGS),
    SettingsCat("notifications", "Notifications", "Access, dots, previews, per-app", Overlay.NOTIFICATIONS),
    SettingsCat("themes", "Themes", "Colors, fonts, presets, saved themes", Overlay.THEMES),
    SettingsCat("icons", "Icons", "Shape, icon packs, per-app icons", Overlay.ICONS),
    SettingsCat("folders", "Folders", "Folder shape and background", null),
    SettingsCat("dock", "Dock", "Dock background, spacing, size, position", null),
    SettingsCat("animations", "Animations", "Speed, style, easing, reduced motion, haptics", Overlay.ANIMATIONS),
    SettingsCat("smart", "Smart intelligence", "Local suggestions and usage learning", Overlay.SMART),
    SettingsCat("productivity", "Productivity", "Weather, calendar, clock, dashboard, notes", Overlay.PRODUCTIVITY),
    SettingsCat("privacy", "Privacy", "Permissions, data, authentication", Overlay.PRIVACY),
    SettingsCat("backup", "Backup and restore", "Export, import, encryption", Overlay.BACKUP),
    SettingsCat("profiles", "Profiles", "Work, Study, Personal and custom profiles", Overlay.PROFILES),
    SettingsCat("performance", "Performance", "Startup, memory, cache and database", Overlay.PERFORMANCE),
    SettingsCat("advanced", "Advanced", "Integrations, system actions, validation, experiments", Overlay.ADVANCED),
    SettingsCat("about", "About", "Version, licenses, privacy statement", Overlay.ABOUT)
)

private class IndexEntry(val title: String, val keywords: String, val cat: String)

private val SETTINGS_INDEX = listOf(
    IndexEntry("Default launcher", "home app set default", "general"), IndexEntry("Wallpaper", "background picker", "general"),
    IndexEntry("Reset all settings", "factory defaults", "advanced"), IndexEntry("Theme mode", "dark light amoled system", "themes"),
    IndexEntry("Grid rows and columns", "size cells", "home"), IndexEntry("Icon size", "dp", "home"), IndexEntry("Show labels", "names text", "home"),
    IndexEntry("Lock home screen", "prevent edit", "home"), IndexEntry("Layout", "minimal classic smart hybrid niagara", "layouts"),
    IndexEntry("Restore previous layout", "undo switch", "layouts"), IndexEntry("Clock", "time date 24 hour", "layouts"),
    IndexEntry("Drawer view", "grid list alphabetical recent frequent favorites", "drawer"), IndexEntry("Sort apps", "newest custom order", "drawer"),
    IndexEntry("Hidden apps", "restore hide", "categories"), IndexEntry("Custom categories", "create rename order", "categories"),
    IndexEntry("Search providers", "contacts files shortcuts web", "search"), IndexEntry("Search history", "clear delete", "search"),
    IndexEntry("Web search provider", "google duckduckgo bing custom url", "search"), IndexEntry("Search aliases", "shortcut names", "search"),
    IndexEntry("Gestures", "swipe tap pinch double", "gestures"), IndexEntry("Gesture sensitivity", "threshold distance", "gestures"),
    IndexEntry("Website shortcut", "add url home", "shortcuts"), IndexEntry("Widgets", "add resize stack panel", "widgets"),
    IndexEntry("Notification dots", "badges count", "notifications"), IndexEntry("Notification access", "listener permission", "notifications"),
    IndexEntry("Colors", "primary accent background palette gradient", "themes"), IndexEntry("Fonts", "typography text scale weight import", "themes"),
    IndexEntry("Icon shape", "circle squircle teardrop mask", "icons"), IndexEntry("Icon pack", "nova adw theme", "icons"),
    IndexEntry("Folder shape", "folder background", "folders"), IndexEntry("Dock", "transparency spacing position", "dock"),
    IndexEntry("Animation speed", "duration easing reduced motion", "animations"), IndexEntry("Haptic feedback", "vibration", "animations"),
    IndexEntry("Recommendations", "suggested apps learning usage", "smart"), IndexEntry("Usage access", "permission statistics", "smart"),
    IndexEntry("Weather", "city forecast temperature", "productivity"), IndexEntry("Calendar", "events agenda", "productivity"),
    IndexEntry("Dashboard", "cards notes contacts", "productivity"), IndexEntry("Permissions", "audit status", "privacy"),
    IndexEntry("Biometric lock", "fingerprint protect settings", "privacy"), IndexEntry("Delete my data", "clear local data", "privacy"),
    IndexEntry("Backup", "export encrypted password", "backup"), IndexEntry("Restore", "import file", "backup"),
    IndexEntry("Profiles", "work study personal focus", "profiles"), IndexEntry("Startup time", "memory cache database", "performance"),
    IndexEntry("Troubleshooting", "diagnostics validate configuration", "advanced"), IndexEntry("Experimental", "blur", "advanced"),
    IndexEntry("Licenses", "third party version", "about")
)

internal fun openCategory(vm: MainViewModel, c: SettingsCat) {
    if (c.overlay != null) vm.overlay = c.overlay else vm.settingsPage = c.key
}

@Composable
fun SettingsScreen(vm: MainViewModel, s: LauncherSettings) {
    val page = vm.settingsPage
    if (page != null) { SettingsInlinePage(vm, s, page); return }
    var q by remember { mutableStateOf("") }
    val hits = remember(q) {
        if (q.isBlank()) emptyList() else SETTINGS_INDEX.map { it to Matching.score(q, it.title + " " + it.keywords) }
            .filter { it.second > 0 }.sortedByDescending { it.second }.take(12).map { it.first }
    }
    SPage("Settings", onBack = { vm.overlay = Overlay.NONE }) {
        OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Search settings") }, modifier = Modifier.fillMaxWidth())
        if (q.isNotBlank()) {
            if (hits.isEmpty()) Text("No matching settings.", modifier = Modifier.padding(12.dp))
            hits.forEach { h ->
                val cat = SETTINGS_CATS.first { it.key == h.cat }
                SLink(h.title, "in " + cat.title) { openCategory(vm, cat) }
            }
        } else SETTINGS_CATS.forEach { c -> SLink(c.title, c.desc) { openCategory(vm, c) } }
    }
}

@Composable
private fun SettingsInlinePage(vm: MainViewModel, s: LauncherSettings, page: String) {
    val ctx = LocalContext.current
    val cat = SETTINGS_CATS.first { it.key == page }
    var isDefault by remember { mutableStateOf(DefaultLauncher.isDefault(ctx)) }
    val homeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { isDefault = DefaultLauncher.isDefault(ctx) }
    SPage(cat.title, onBack = { vm.settingsPage = null }) {
        when (page) {
            "general" -> {
                SLink("Default launcher", if (isDefault) "Aethryon is your home app" else "Not default. Tap to choose Aethryon.") { homeLauncher.launch(DefaultLauncher.requestIntent(ctx)) }
                SChoice("Theme mode", ThemeMode.values().toList(), s.theme, { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }) { vm.themes.setMode(it) }
                SLink("Wallpaper", "Open Android's wallpaper picker") { vm.openWallpaperPicker() }
                SLink("Colors, fonts and presets", "Open Themes") { vm.overlay = Overlay.THEMES }
                SResetRow("all settings") { vm.resetAllSettings() }
            }
            "home" -> {
                SSlider("Rows", s.rows, 3..8) { vm.setGrid(it, s.cols) }
                SSlider("Columns", s.cols, 3..6) { vm.setGrid(s.rows, it) }
                SSlider("Icon size", s.iconSizeDp, 36..80, " dp") { vm.set(Keys.iconSizeDp, it) }
                SSwitch("Show labels", null, s.showLabels) { vm.set(Keys.showLabels, it) }
                SSlider("Label size", s.labelSizeSp, 9..16, " sp") { vm.set(Keys.labelSizeSp, it) }
                SSlider("Cell padding", s.cellPaddingDp, 0..16, " dp") { vm.set(Keys.cellPaddingDp, it) }
                SSlider("Screen padding", s.screenPaddingDp, 0..32, " dp") { vm.set(Keys.screenPaddingDp, it) }
                SSwitch("Lock home screen", "Prevents moving or removing items", s.locked) { vm.set(Keys.locked, it) }
                SLink("Clear home screen arrangement", "You can undo this from the home screen menu") { vm.clearWorkspace() }
                SResetRow("home screen settings") { vm.resetSection("home") }
            }
            "layouts" -> {
                SLink("Layout: ${s.layout.title}", "Change layout and see previews") { vm.overlay = Overlay.LAYOUTS }
                s.previousLayout?.let { p -> SLink("Restore previous layout (${p.title})") { vm.restorePreviousLayout() } }
                SHeader("Minimal layout")
                SSlider("Font size", s.minimalFontSp, 16..40, " sp") { vm.set(Keys.minimalFontSp, it) }
                SSwitch("Show icons", null, s.minimalShowIcons) { vm.set(Keys.minimalShowIcons, it) }
                SSlider("Icon size", s.minimalIconDp, 24..56, " dp") { vm.set(Keys.minimalIconDp, it) }
                SSlider("Item spacing", s.minimalSpacingDp, 0..28, " dp") { vm.set(Keys.minimalSpacingDp, it) }
                SSwitch("Show clock", null, s.minimalShowClock) { vm.set(Keys.minimalShowClock, it) }
                SSwitch("Show date", null, s.minimalShowDate) { vm.set(Keys.minimalShowDate, it) }
                SSwitch("24-hour clock", null, s.minimal24h) { vm.set(Keys.minimal24h, it) }
                SHeader("Smart layout")
                SSlider("Columns", s.smartColumns, 3..6) { vm.set(Keys.smartColumns, it) }
                SResetRow("layout settings") { vm.resetSection("layouts") }
            }
            "drawer" -> {
                SChoice("Default view", DrawerMode.values().toList(), s.drawerMode, { it.title }) { vm.set(Keys.drawerMode, it.name) }
                SSlider("Grid columns", s.drawerColumns, 3..6) { vm.set(Keys.drawerColumns, it) }
                SChoice("Sort (grid and list views)", DrawerSort.values().toList(), s.drawerSort, { it.title }) { vm.set(Keys.drawerSort, it.name) }
                SResetRow("drawer settings") { vm.resetSection("drawer") }
            }
            "folders" -> { FolderSettings(vm, s); SResetRow("folder settings") { vm.resetSection("folders") } }
            "dock" -> { DockSettings(vm, s); SResetRow("dock settings") { vm.resetSection("dock") } }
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
