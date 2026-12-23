package com.aethryon.launcher.ui

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aethryon.launcher.data.apps.DefaultLauncher
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ Performance
@Composable
fun PerformanceScreen(vm: MainViewModel, s: LauncherSettings) {
    val scope = rememberCoroutineScope()
    var bench by remember { mutableStateOf<Long?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    val rt = Runtime.getRuntime()
    val usedMb = (rt.totalMemory() - rt.freeMemory()) / 1_048_576
    val maxMb = rt.maxMemory() / 1_048_576
    val p = vm.perf
    val total = p.iconHits + p.iconMisses

    SPage("Performance", onBack = { vm.overlay = Overlay.SETTINGS }) {
        key(refresh) {
            SHeader("Measured on this device")
            Text("Cold start to first screen: " + (if (p.coldStartMs >= 0) "${p.coldStartMs} ms" else "not measured"), fontSize = 14.sp)
            Text("Last return to home: " + (if (p.lastResumeMs >= 0) "${p.lastResumeMs} ms" else "not measured"), fontSize = 14.sp)
            Text("App scan: " + (if (p.appScanMs >= 0) "${p.appScanMs} ms for ${p.appCount} apps" else "not measured"), fontSize = 14.sp)
            Text("Last search: " + (if (p.lastSearchMs >= 0) "${p.lastSearchMs} ms" else "no search yet"), fontSize = 14.sp)
            Text("Icon cache: ${p.iconHits} hits / ${p.iconMisses} misses" + if (total > 0) " (${p.iconHits * 100 / total}% hit)" else "", fontSize = 14.sp)
            Text("Memory in use: $usedMb of $maxMb MB", fontSize = 14.sp)
            Text("Database size: " + vm.dbSizeBytes() / 1024 + " KB", fontSize = 14.sp)
            bench?.let { Text("Search benchmark (5 runs): $it ms average", fontSize = 14.sp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            OutlinedButton(onClick = { refresh++ }) { Text("Refresh") }
            OutlinedButton(onClick = { scope.launch { bench = vm.benchmarkSearch() } }) { Text("Benchmark search") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.clearIconCache() }) { Text("Clear icon cache") }
            OutlinedButton(onClick = { vm.rescanApps() }) { Text("Rescan apps") }
        }
        SHeader("Background activity")
        Text("• No background services of its own.\n• Notification listener runs only if you grant access.\n• Usage import: at most once every 6 hours, only with Usage access.\n• Weather: at most hourly, only when enabled and the launcher is shown.\n• No polling, no wake locks, no location access.", fontSize = 13.sp)
        SHeader("Cache sizes")
        Text("Icons: up to 300 bitmaps in memory (rebuilt on demand).", fontSize = 13.sp)
    }
}

// ------------------------------------------------------------------ Advanced
@Composable
fun AdvancedScreen(vm: MainViewModel, s: LauncherSettings) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var problems by remember { mutableStateOf<List<String>?>(null) }
    var diag by remember { mutableStateOf("") }
    var showDiag by remember { mutableStateOf(false) }
    val isDefault = remember { DefaultLauncher.isDefault(ctx) }

    SPage("Advanced", onBack = { vm.overlay = Overlay.SETTINGS }) {
        SHeader("Integrations")
        SLink("Icon packs", "Nova / ADW compatible packs") { vm.overlay = Overlay.ICONS }
        SLink("Widgets", "Android app widgets") { vm.overlay = Overlay.WIDGETS_SETTINGS }
        SLink("Search providers", "Web providers and keywords") { vm.overlay = Overlay.SEARCH_SETTINGS }
        SLink("Calendar and notes apps", "Choose which apps the shortcuts open") { vm.overlay = Overlay.PRODUCTIVITY }
        SLink("Wallpaper", "Open Android's wallpaper picker") { vm.openWallpaperPicker() }

        SHeader("Android screens")
        Text("Each button only opens an Android screen. Nothing is changed unless you change it there.", fontSize = 12.sp)
        val actions = buildList {
            add("Android settings" to Settings.ACTION_SETTINGS)
            add("Aethryon app details" to "details")
            add("Accessibility settings" to Settings.ACTION_ACCESSIBILITY_SETTINGS)
            add("Notification access" to Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            add("Default apps" to Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            add("Battery optimization" to Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            add("Display settings" to Settings.ACTION_DISPLAY_SETTINGS)
            if (Build.VERSION.SDK_INT >= 29) {
                add("Internet panel" to Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                add("Volume panel" to Settings.Panel.ACTION_VOLUME)
                add("NFC panel" to Settings.Panel.ACTION_NFC)
            }
        }
        actions.forEach { (n, a) -> SLink(n) { if (a == "details") vm.openAppDetails() else vm.openSystemAction(a) } }

        SHeader("Experimental")
        SSwitch("Blur effects", "Adds a blur option to Themes (Android 12+)", s.experimentalBlur) { vm.set(Keys.experimentalBlur, it) }

        SHeader("Configuration")
        OutlinedButton(onClick = { scope.launch { problems = vm.validateConfig() } }) { Text("Validate configuration") }
        problems?.let { l -> Text(if (l.isEmpty()) "No problems found." else l.joinToString("\n") { "• $it" }, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }

        SHeader("Troubleshooting")
        Text(if (isDefault) "Aethryon is the default launcher." else "Aethryon is not the default launcher: shortcuts and the Home button will not use it.", fontSize = 13.sp)
        OutlinedButton(onClick = { scope.launch { diag = vm.diagnostics(); showDiag = true } }) { Text("Show diagnostics") }
        if (showDiag) {
            Text(diag, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            TextButton(onClick = { clipboard.setText(AnnotatedString(diag)) }) { Text("Copy diagnostics") }
            Text("Diagnostics contain device and counts only. No app names, contacts or notification text.", fontSize = 11.sp)
        }
        Text("If the Home button opens another launcher: Android Settings > Apps > Default apps > Home app. If notification dots stop appearing: allow Aethryon to run in the background / auto-start and exclude it from battery optimization (names vary by manufacturer).", fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))

        SHeader("Reset sections")
        listOf("home" to "Home screen", "layouts" to "Layouts", "drawer" to "App drawer", "categories" to "Categories", "search" to "Search",
            "gestures" to "Gestures", "notifications" to "Notifications", "themes" to "Themes", "icons" to "Icons", "folders" to "Folders",
            "dock" to "Dock", "animations" to "Animations", "smart" to "Smart intelligence", "productivity" to "Productivity", "privacy" to "Privacy")
            .forEach { (k, n) -> SResetRow(n) { vm.resetSection(k) } }
        SResetRow("all settings") { vm.resetAllSettings() }
    }
}

// ------------------------------------------------------------------ About
@Composable
fun AboutScreen(vm: MainViewModel, s: LauncherSettings) {
    val ctx = LocalContext.current
    val version = remember { try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName } catch (e: Exception) { "?" } }
    SPage("About", onBack = { vm.overlay = Overlay.SETTINGS }) {
        Text("Aethryon", fontSize = 32.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp))
        Text("Version $version", fontSize = 14.sp)
        Text("A free, private, customizable Android launcher. No ads, no subscriptions, no account, no tracking.", fontSize = 14.sp, modifier = Modifier.padding(vertical = 10.dp))
        SHeader("Privacy statement")
        Text("Aethryon works offline. Data stays on your device. The only network use is the optional weather feature (open-meteo.com), which sends the city's coordinates when you enable it. Notification text is never stored. Backups are files you create and keep.", fontSize = 13.sp)
        SHeader("Attribution")
        Text("Weather data by Open-Meteo.com (CC BY 4.0).", fontSize = 13.sp)
        SHeader("Open-source libraries")
        listOf(
            "Kotlin and kotlinx.coroutines", "AndroidX (Core, Activity, Lifecycle, Room, DataStore, Compose, Biometric, SplashScreen)",
            "Material 3 for Compose", "Dagger / Hilt"
        ).forEach { Text("• $it — Apache License 2.0", fontSize = 13.sp) }
        Text("Full notices are in THIRD_PARTY_NOTICES.md in the source repository.", fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        SHeader("Links")
        SLink("Privacy and data controls") { vm.overlay = Overlay.PRIVACY }
        SLink("Troubleshooting") { vm.overlay = Overlay.ADVANCED }
    }
}

// ------------------------------------------------------------------ Lock screen for protected areas
@Composable
fun LockedScreen(vm: MainViewModel) {
    LaunchedEffect(Unit) { vm.requestAuth() }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Locked", fontSize = 26.sp)
        Text("Authenticate to continue.", fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
        Button(onClick = { vm.requestAuth() }) { Text("Unlock") }
        TextButton(onClick = { vm.overlay = Overlay.NONE }) { Text("Cancel") }
    }
}
