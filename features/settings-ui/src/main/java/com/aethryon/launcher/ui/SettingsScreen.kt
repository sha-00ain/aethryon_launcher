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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.aethryon.launcher.domain.Matching

import com.aethryon.launcher.data.settings.*

// ======================================================================= settings hub
class SettingsCat(val key: String, val title: String, val desc: String, val overlay: Overlay?, val icon: androidx.compose.ui.graphics.vector.ImageVector)

val SETTINGS_CATS = listOf(
    SettingsCat("general", "General", "Default launcher, theme mode, wallpaper", null, androidx.compose.material.icons.Icons.Filled.Tune),
    SettingsCat("home", "Home screen", "Grid, icon size, labels, lock", null, androidx.compose.material.icons.Icons.Filled.Home),
    SettingsCat("layouts", "Layouts", "Choose a layout and tune each one", null, androidx.compose.material.icons.Icons.Filled.Dashboard),
    SettingsCat("drawer", "App drawer", "Views, sorting, columns", null, androidx.compose.material.icons.Icons.Filled.Apps),
    SettingsCat("categories", "Categories", "Automatic and custom categories, hidden apps", Overlay.CATEGORIES, androidx.compose.material.icons.Icons.Filled.Category),
    SettingsCat("search", "Search", "Providers, priority, aliases, appearance, history", Overlay.SEARCH_SETTINGS, androidx.compose.material.icons.Icons.Filled.Search),
    SettingsCat("gestures", "Gestures", "Taps, swipes, pinches and their actions", Overlay.GESTURES, androidx.compose.material.icons.Icons.Filled.Gesture),
    SettingsCat("shortcuts", "Shortcuts", "Website, system and app shortcuts", Overlay.SHORTCUTS, androidx.compose.material.icons.Icons.Filled.Bolt),
    SettingsCat("widgets", "Widgets", "Home widgets, panel, stacks, appearance", Overlay.WIDGETS_SETTINGS, androidx.compose.material.icons.Icons.Filled.Widgets),
    SettingsCat("notifications", "Notifications", "Access, dots, previews, per-app", Overlay.NOTIFICATIONS, androidx.compose.material.icons.Icons.Filled.Notifications),
    SettingsCat("themes", "Themes", "Colors, fonts, presets, saved themes", Overlay.THEMES, androidx.compose.material.icons.Icons.Filled.Palette),
    SettingsCat("icons", "Icons", "Shape, icon packs, per-app icons", Overlay.ICONS, androidx.compose.material.icons.Icons.Filled.Style),
    SettingsCat("folders", "Folders", "Folder shape and background", null, androidx.compose.material.icons.Icons.Filled.Folder),
    SettingsCat("dock", "Dock", "Dock background, spacing, size, position", null, androidx.compose.material.icons.Icons.Filled.ViewAgenda),
    SettingsCat("animations", "Animations", "Speed, style, easing, reduced motion, haptics", Overlay.ANIMATIONS, androidx.compose.material.icons.Icons.Filled.Animation),
    SettingsCat("smart", "Smart intelligence", "Local suggestions and usage learning", Overlay.SMART, androidx.compose.material.icons.Icons.Filled.AutoAwesome),
    SettingsCat("productivity", "Productivity", "Weather, calendar, clock, dashboard, notes", Overlay.PRODUCTIVITY, androidx.compose.material.icons.Icons.Filled.Work),
    SettingsCat("privacy", "Privacy", "Permissions, data, authentication", Overlay.PRIVACY, androidx.compose.material.icons.Icons.Filled.PrivacyTip),
    SettingsCat("backup", "Backup and restore", "Export, import, encryption", Overlay.BACKUP, androidx.compose.material.icons.Icons.Filled.Backup),
    SettingsCat("profiles", "Profiles", "Work, Study, Personal and custom profiles", Overlay.PROFILES, androidx.compose.material.icons.Icons.Filled.Person),
    SettingsCat("performance", "Performance", "Startup, memory, cache and database", Overlay.PERFORMANCE, androidx.compose.material.icons.Icons.Filled.Speed),
    SettingsCat("advanced", "Advanced", "Integrations, system actions, validation, experiments", Overlay.ADVANCED, androidx.compose.material.icons.Icons.Filled.Build),
    SettingsCat("about", "About", "Version, licenses, privacy statement", Overlay.ABOUT, androidx.compose.material.icons.Icons.Filled.Info)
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
    if (c.overlay != null) settingsGo(vm, c.overlay) else vm.settingsPage = c.key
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
        TextField(q, { q = it }, singleLine = true, placeholder = { Text("Search settings") }, leadingIcon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Search, contentDescription = null) }, shape = androidx.compose.foundation.shape.RoundedCornerShape(50), colors = TextFieldDefaults.colors(focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent, unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
        if (q.isNotBlank()) {
            if (hits.isEmpty()) Text("No matching settings.", modifier = Modifier.padding(12.dp))
            hits.forEach { h ->
                val cat = SETTINGS_CATS.first { it.key == h.cat }
                SLink(h.title, "in " + cat.title) { openCategory(vm, cat) }
            }
        } else SETTINGS_CATS.forEach { c -> SNav(c.title, c.desc, c.icon) { openCategory(vm, c) } }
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
                SLink("Colors, fonts and presets", "Open Themes") { settingsGo(vm, Overlay.THEMES) }
                SResetRow("all settings") { vm.resetAllSettings() }
            }
            "home" -> {
                SSlider("Rows", s.rows, 3..12) { vm.setGrid(it, s.cols) }
                SSlider("Columns", s.cols, 3..12) { vm.setGrid(s.rows, it) }
                SSlider("Icon size", s.iconSizeDp, 36..80, " dp") { vm.set(Keys.iconSizeDp, it) }
                SSwitch("Show labels", null, s.showLabels) { vm.set(Keys.showLabels, it) }
                SSlider("Label lines", s.labelLines, 1..2) { vm.set(Keys.labelLines, it) }
                SSlider("Dock slots", s.dockSlots, 3..7) { vm.setDockSlots(it) }
                SSlider("Label size", s.labelSizeSp, 9..16, " sp") { vm.set(Keys.labelSizeSp, it) }
                SSlider("Cell padding", s.cellPaddingDp, 0..16, " dp") { vm.set(Keys.cellPaddingDp, it) }
                SSlider("Screen padding", s.screenPaddingDp, 0..32, " dp") { vm.set(Keys.screenPaddingDp, it) }
                SSwitch("Lock home screen", "Prevents moving or removing items", s.locked) { vm.set(Keys.locked, it) }
                SHeader("Search pill and header")
                SSwitch("Search pill", "A pill-shaped search bar next to the dock (Pixel style)", s.searchPill) { vm.set(Keys.searchPill, it) }
                SChoice("Pill shape", listOf("PILL", "ROUNDED", "SQUARE"), s.pillStyle, { it.lowercase().replaceFirstChar { c -> c.uppercase() } }) { vm.set(Keys.pillStyle, it) }
                SSwitch("Pill at the top", null, s.pillTop) { vm.set(Keys.pillTop, it) }
                SSwitch("Voice button in the pill", "Opens your voice assistant", s.pillMic) { vm.set(Keys.pillMic, it) }
                SSwitch("At a Glance header", "Date, weather and next event above the grid", s.atAGlance) { vm.set(Keys.atAGlance, it) }
                SHeader("Pages")
                SChoice("Page transition", listOf("DEFAULT", "ZOOM", "FADE", "STACK", "CUBE", "FLIP"), s.pageEffect, { it.lowercase().replaceFirstChar { c -> c.uppercase() } }) { vm.set(Keys.pageEffect, it) }
                SChoice("Page indicator", listOf("DOTS", "LINE", "NUMBER", "NONE"), s.indicatorStyle, { it.lowercase().replaceFirstChar { c -> c.uppercase() } }) { vm.set(Keys.indicatorStyle, it) }
                SSwitch("Infinite scroll", "Swiping past the last page wraps around to the first", s.infiniteScroll) { vm.set(Keys.infiniteScroll, it) }
                SSwitch("Folder covers", "Tap a folder to open its first app; swipe up on it to see the folder (Action Launcher style)", s.coverFolders) { vm.set(Keys.coverFolders, it) }
                SLink("Clear home screen arrangement", "You can undo this from the home screen menu") { vm.clearWorkspace() }
                SResetRow("home screen settings") { vm.resetSection("home") }
            }
            "layouts" -> {
                SLink("Layout: ${s.layout.title}", "Change layout and see previews") { settingsGo(vm, Overlay.LAYOUTS) }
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
                SSwitch("Suggested apps row", "Predicted apps at the top of the drawer", s.drawerSuggestions) { vm.set(Keys.drawerSuggestions, it) }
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
            BackButton(onClick = { settingsBack(vm) })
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
            BackButton(onClick = { settingsBack(vm) })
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
            BackButton(onClick = { settingsBack(vm) })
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
