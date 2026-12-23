package com.aethryon.launcher.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.db.ThemeEntity
import com.aethryon.launcher.data.settings.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ------------------------------------------------------------------ Themes
@Composable
fun ThemesScreen(vm: MainViewModel, s: LauncherSettings) {
    val saved by vm.themes.saved.collectAsStateWithLifecycle(emptyList())
    val cfg = s.appearance
    var saveName by remember { mutableStateOf("") }
    var exportTarget by remember { mutableStateOf<ThemeEntity?>(null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { vm.themes.importFrom(it) } }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { u -> u?.let { vm.themes.exportTo(it, exportTarget) } }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { vm.themes.importFont(it) } }
    val fonts = remember(cfg.font) { vm.themes.customFonts() }

    SPage("Themes", onBack = { vm.overlay = Overlay.SETTINGS }) {
        // live preview
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface)) {
            Box(Modifier.matchParentSize().background(LocalTokens.current.scrimBrush))
            Column(Modifier.padding(16.dp)) {
                Text("Preview", color = LocalTokens.current.homeText, fontSize = (22 * LocalTokens.current.headerScale).sp)
                Text("Sample label text", color = LocalTokens.current.homeText, fontSize = (12 * LocalTokens.current.labelScale).sp)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = {}) { Text("Button") }
                    FilterChip(selected = true, onClick = {}, label = { Text("Chip") })
                    Card { Text("Card", Modifier.padding(10.dp)) }
                }
            }
        }
        SChoice("Mode", ThemeMode.values().toList(), s.theme, { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }) { vm.themes.setMode(it) }
        SHeader("Presets")
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.foundation.lazy.items(ThemePresets.all) { (n, c) -> AssistChip(onClick = { vm.themes.applyPreset(c) }, label = { Text(n) }) }
        }

        SHeader("Colors")
        SSwitch("Dynamic colors", "Use Android 12+ wallpaper colors (not in Custom mode)", cfg.dynamic) { vm.themes.update { c -> c.copy(dynamic = it) } }
        ColorRow("Primary", cfg.primary) { v -> vm.themes.update { it.copy(primary = v) } }
        ColorRow("Secondary", cfg.secondary) { v -> vm.themes.update { it.copy(secondary = v) } }
        ColorRow("Accent", cfg.accent) { v -> vm.themes.update { it.copy(accent = v) } }
        ColorRow("Background", cfg.background) { v -> vm.themes.update { it.copy(background = v) } }
        ColorRow("Surface", cfg.surface) { v -> vm.themes.update { it.copy(surface = v) } }
        ColorRow("Text", cfg.onSurface) { v -> vm.themes.update { it.copy(onSurface = v) } }
        ColorRow("Home screen text", cfg.homeText, autoLabel = "White") { v -> vm.themes.update { it.copy(homeText = v) } }
        ColorRow("Gradient end (home)", cfg.gradientEnd, autoLabel = "None") { v -> vm.themes.update { it.copy(gradientEnd = v) } }

        SHeader("Surfaces")
        SSlider("Home overlay strength", cfg.scrimAlpha, 0..90, "%") { v -> vm.themes.update { it.copy(scrimAlpha = v) } }
        SSlider("Panel transparency (100 = solid)", cfg.panelAlpha, 40..100, "%") { v -> vm.themes.update { it.copy(panelAlpha = v) } }
        SSlider("Corner radius", cfg.cardRadius, 0..40, " dp") { v -> vm.themes.update { it.copy(cardRadius = v) } }
        if (s.experimentalBlur) SSwitch("Blur home behind panels", "Android 12+ only; works best with transparent panels", cfg.blur) { b -> vm.themes.update { it.copy(blur = b) } }

        SHeader("Typography")
        val families = listOf("default" to "System", "sans" to "Sans", "serif" to "Serif", "mono" to "Mono", "cursive" to "Cursive") + fonts.map { "custom:$it" to it }
        SChoice("Font", families, families.firstOrNull { it.first == cfg.font } ?: ("default" to "System"), { it.second }) { f -> vm.themes.update { it.copy(font = f.first) } }
        OutlinedButton(onClick = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*")) }) { Text("Import font (.ttf / .otf)") }
        SSlider("Font weight", cfg.fontWeight, 300..800) { v -> vm.themes.update { it.copy(fontWeight = v) } }
        SSlider("Text scale", cfg.textScale, 80..140, "%") { v -> vm.themes.update { it.copy(textScale = v) } }
        SSlider("App label size", cfg.labelScale, 70..150, "%") { v -> vm.themes.update { it.copy(labelScale = v) } }
        SSlider("Header size", cfg.headerScale, 70..150, "%") { v -> vm.themes.update { it.copy(headerScale = v) } }
        SSlider("Search text size", cfg.searchScale, 70..150, "%") { v -> vm.themes.update { it.copy(searchScale = v) } }

        SHeader("Saved themes")
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(saveName, { saveName = it }, singleLine = true, label = { Text("Name") }, modifier = Modifier.weight(1f))
            TextButton(onClick = { vm.themes.saveCurrent(saveName); saveName = "" }) { Text("Save current") }
        }
        if (saved.isEmpty()) Text("No saved themes yet.", fontSize = 13.sp)
        saved.forEach { t ->
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(t.name, fontSize = 16.sp)
                Row {
                    TextButton(onClick = { vm.themes.apply(t) }) { Text("Apply") }
                    TextButton(onClick = { vm.themes.overwrite(t) }) { Text("Update") }
                    TextButton(onClick = { vm.themes.duplicate(t) }) { Text("Duplicate") }
                    TextButton(onClick = { exportTarget = t; exporter.launch(t.name.replace(' ', '_') + ".aeththeme.txt") }) { Text("Export") }
                    TextButton(onClick = { vm.themes.delete(t) }) { Text("Delete") }
                }
            }
        }
        Row {
            OutlinedButton(onClick = { importer.launch(arrayOf("*/*")) }) { Text("Import theme") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { exportTarget = null; exporter.launch("aethryon-current.aeththeme.txt") }) { Text("Export current") }
        }
        SResetRow("theme") { vm.themes.reset() }
    }
}

// ------------------------------------------------------------------ Icons
@Composable
fun IconsScreen(vm: MainViewModel, s: LauncherSettings) {
    val packs by vm.icons.manager.packs.collectAsStateWithLifecycle()
    val ovr by vm.icons.overrides.collectAsStateWithLifecycle(emptyList())
    val apps by vm.allApps.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf(false) }
    val c = s.icons
    LaunchedEffect(Unit) { vm.icons.refreshPacks() }

    SPage("Icons", onBack = { vm.overlay = Overlay.SETTINGS }) {
        SChoice("Shape", listOf("DEFAULT", "CIRCLE", "SQUIRCLE", "ROUNDED", "TEARDROP", "SQUARE"), c.shape,
            { it.lowercase().replaceFirstChar { x -> x.uppercase() } }) { v -> vm.icons.update { it.copy(shape = v) } }
        SSlider("Icon scale", c.scale, 60..130, "%") { v -> vm.icons.update { it.copy(scale = v) } }
        SSlider("Icon padding", c.padding, 0..30, "%") { v -> vm.icons.update { it.copy(padding = v) } }
        ColorRow("Icon background", c.bg, autoLabel = "None") { v -> vm.icons.update { it.copy(bg = v) } }
        SSwitch("Wrap legacy icons in the shape", "Older apps without adaptive icons", c.legacyWrap) { b -> vm.icons.update { it.copy(legacyWrap = b) } }

        SHeader("Icon packs")
        Text("Packs using the ADW / Nova format are detected automatically.", fontSize = 12.sp)
        Row(Modifier.fillMaxWidth().clickable { vm.icons.selectPack("") }.padding(vertical = 8.dp)) { Text((if (c.pack.isEmpty()) "● " else "○ ") + "None (system icons)") }
        packs.forEach { p -> Row(Modifier.fillMaxWidth().clickable { vm.icons.selectPack(p.pkg) }.padding(vertical = 8.dp)) { Text((if (c.pack == p.pkg) "● " else "○ ") + p.label) } }
        if (packs.isEmpty()) Text("No icon packs installed.", fontSize = 13.sp)
        SSwitch("Put unthemed apps on the pack's icon backs", "Fallback for apps the pack does not cover", c.packFallbackBack) { b -> vm.icons.update { it.copy(packFallbackBack = b) } }

        SHeader("Labels")
        SSwitch("Bold labels", null, c.labelBold) { b -> vm.icons.update { it.copy(labelBold = b) } }
        SSwitch("Capital letters", null, c.labelCaps) { b -> vm.icons.update { it.copy(labelCaps = b) } }

        SHeader("Per-app customization")
        SLink("Customize an app…", "Change its icon, label or visibility") { picking = true }
        ovr.forEach { o ->
            val app = apps.firstOrNull { it.key == o.key }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text((app?.label ?: o.key) + "  ·  " + o.type.lowercase(), Modifier.weight(1f))
                TextButton(onClick = { app?.let { vm.icons.reset(it) } }) { Text("Reset") }
            }
        }
        if (ovr.isNotEmpty()) TextButton(onClick = { vm.icons.resetAll() }) { Text("Reset all custom icons") }
        SResetRow("icon settings") { vm.resetSection("icons") }
    }

    if (picking) AlertDialog(
        onDismissRequest = { picking = false }, title = { Text("Choose app") },
        confirmButton = { TextButton(onClick = { picking = false }) { Text("Close") } },
        text = {
            androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 380.dp)) {
                androidx.compose.foundation.lazy.items(apps) { a -> Text(a.label, Modifier.fillMaxWidth().clickable { vm.customizeApp = a; picking = false }.padding(vertical = 8.dp)) }
            }
        }
    )
}

@Composable
fun FolderSettings(vm: MainViewModel, s: LauncherSettings) {
    val c = s.icons
    SChoice("Folder shape", listOf("CIRCLE", "ROUNDED", "SQUIRCLE", "TEARDROP", "SQUARE"), c.folderShape, { it.lowercase().replaceFirstChar { x -> x.uppercase() } }) { v -> vm.icons.update { it.copy(folderShape = v) } }
    ColorRow("Folder background", c.folderBg) { v -> vm.icons.update { it.copy(folderBg = if (v == 0L) 0xFFFFFFFFL else v) } }
    SSlider("Folder background opacity", c.folderAlpha, 0..100, "%") { v -> vm.icons.update { it.copy(folderAlpha = v) } }
    Text("Folder names follow the \"Show labels\" setting of the home screen.", fontSize = 12.sp)
}

@Composable
fun DockSettings(vm: MainViewModel, s: LauncherSettings) {
    val c = s.icons
    SSlider("Dock opacity", c.dockAlpha, 0..100, "%") { v -> vm.icons.update { it.copy(dockAlpha = v) } }
    ColorRow("Dock background", c.dockBg) { v -> vm.icons.update { it.copy(dockBg = if (v == 0L) 0xFFFFFFFFL else v) } }
    SSlider("Dock side spacing", c.dockPadding, 0..48, " dp") { v -> vm.icons.update { it.copy(dockPadding = v) } }
    SSlider("Dock icon size (0 = same as home)", c.dockIconDp, 0..96, " dp") { v -> vm.icons.update { it.copy(dockIconDp = v) } }
    SSwitch("Dock at the top", "Classic and Hybrid layouts", c.dockTop) { b -> vm.icons.update { it.copy(dockTop = b) } }
}

// ------------------------------------------------------------------ Per-app customization dialog
@Composable
fun AppCustomizeDialog(vm: MainViewModel, app: AppInfo, onClose: () -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { vm.icons.setImage(app, it) }; onClose() }
    var packGrid by remember { mutableStateOf(false) }
    val pack = vm.icons.manager.pack
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(app.label) },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        text = {
            Column {
                if (!packGrid) {
                    Row(verticalAlignment = Alignment.CenterVertically) { AppIcon(vm, app, 48.dp, badge = false) }
                    SLink("Choose image…", "PNG, JPEG or WebP") { picker.launch(arrayOf("image/*")) }
                    if (pack != null) SLink("Choose from icon pack…") { packGrid = true }
                    SLink("Reset icon") { vm.icons.reset(app); onClose() }
                    SLink("Rename label…") { vm.renameApp = app; onClose() }
                    SLink("Reset label") { vm.setLabel(app, ""); onClose() }
                    SLink("Hide from Aethryon") { vm.hide(app); onClose() }
                } else if (pack != null) {
                    LazyVerticalGrid(GridCells.Fixed(5), Modifier.heightIn(max = 320.dp)) {
                        items(pack.names.take(400)) { n ->
                            val bmp by produceState<ImageBitmap?>(null, n) {
                                value = withContext(Dispatchers.IO) { try { pack.drawable(n)?.toBitmap(96, 96, Bitmap.Config.ARGB_8888)?.asImageBitmap() } catch (e: Exception) { null } }
                            }
                            Box(Modifier.size(52.dp).padding(2.dp).clickable { vm.icons.setFromPack(app, n); onClose() }) { bmp?.let { Image(it, n, Modifier.fillMaxSize()) } }
                        }
                    }
                }
            }
        }
    )
}

// ------------------------------------------------------------------ Animations
@Composable
fun AnimationsScreen(vm: MainViewModel, s: LauncherSettings) {
    val a = s.anim
    var show by remember { mutableStateOf(true) }
    val anim = LocalAnim.current
    SPage("Animations", onBack = { vm.overlay = Overlay.SETTINGS }) {
        SSwitch("Animations", "Turn all launcher-controlled animation off", a.enabled) { b -> vm.update(Keys.anim, a.copy(enabled = b).encode()) }
        SSlider("Speed", a.speedPercent, 50..200, "%") { v -> vm.update(Keys.anim, a.copy(speedPercent = v).encode()) }
        SChoice("Transition style", listOf("SLIDE", "FADE", "SCALE"), a.style, { it.lowercase().replaceFirstChar { x -> x.uppercase() } }) { v -> vm.update(Keys.anim, a.copy(style = v).encode()) }
        SChoice("Easing", listOf("STANDARD", "LINEAR", "DECELERATE", "ACCELERATE"), a.easing, { it.lowercase().replaceFirstChar { x -> x.uppercase() } }) { v -> vm.update(Keys.anim, a.copy(easing = v).encode()) }
        SSwitch("Respect system animation settings", "System animation scale: ${vm.systemAnimScale}", a.followSystem) { b -> vm.update(Keys.anim, a.copy(followSystem = b).encode()) }
        SSwitch("Reduced motion", "Skips transitions and drag effects", a.reduced) { b -> vm.update(Keys.anim, a.copy(reduced = b).encode()) }
        SSwitch("Haptic feedback", "On drag start and gesture actions", a.haptics) { b -> vm.update(Keys.anim, a.copy(haptics = b).encode()) }
        SHeader("Preview")
        Button(onClick = { show = !show }) { Text(if (show) "Hide sample" else "Show sample") }
        Box(Modifier.fillMaxWidth().height(110.dp).padding(top = 8.dp)) {
            AnimatedVisibility(show, enter = anim.enter(), exit = anim.exit()) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Text("Sample panel", color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
        Text(if (anim.enabled) "Animations are active." else "Animations are currently off (setting or system reduced motion).", fontSize = 12.sp)
        SResetRow("animation settings") { vm.resetSection("animations") }
    }
}
