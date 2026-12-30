package com.aethryon.launcher.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.db.ItemType
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.data.settings.NotifMode
import com.aethryon.launcher.domain.SystemSettings

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BackButton(onClick = onBack)
        Text(title, fontSize = 22.sp)
    }
}

@Composable
private fun Toggle(title: String, desc: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontSize = 16.sp); desc?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) } }
        Switch(checked, null)
    }
}

// ---------------------------------------------------------------- Shortcuts
@Composable
fun ShortcutsScreen(vm: MainViewModel) {
    val items by vm.homeItems.collectAsStateWithLifecycle()
    val apps by vm.allApps.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf("") }
    var pickedApp by remember { mutableStateOf<AppInfo?>(null) }
    val shortcuts = items.filter { it.type == ItemType.SHORTCUT }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(16.dp).verticalScroll(rememberScrollState())) {
        TopBar("Shortcuts") { settingsBack(vm) }
        Text("Create shortcuts on your home screen. Shortcuts that other apps pin are added automatically while Aethryon is the default launcher.", fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.shortcutDialog = true }) { Text("Website") }
            OutlinedButton(onClick = { dialog = "sys" }) { Text("System") }
            OutlinedButton(onClick = { dialog = "appshortcut" }) { Text("App shortcut") }
            OutlinedButton(onClick = { dialog = "appaction" }) { Text("App action") }
        }
        Text("On your home screen", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
        if (shortcuts.isEmpty()) Text("No shortcuts yet.")
        shortcuts.forEach { sc ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { vm.runShortcut(sc.extra ?: "") }.padding(vertical = 8.dp)) {
                    Text(sc.title ?: "Shortcut", fontSize = 16.sp)
                    Text(sc.extra?.take(60) ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
                TextButton(onClick = { vm.removeItem(sc.id) }) { Text("Remove") }
            }
        }
    }

    if (dialog.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { dialog = ""; pickedApp = null },
            title = { Text(when (dialog) { "sys" -> "System shortcut"; "appshortcut" -> "App shortcut"; "appaction" -> "App action"; else -> "Shortcut" }) },
            confirmButton = { TextButton(onClick = { dialog = ""; pickedApp = null }) { Text("Close") } },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    when {
                        dialog == "sys" -> SystemSettings.entries.forEach { e ->
                            Text(e.name, Modifier.fillMaxWidth().clickable { vm.addShortcutItem(e.name, "sys:" + e.action); dialog = "" }.padding(vertical = 8.dp))
                        }
                        pickedApp == null -> apps.forEach { a -> Text(a.label, Modifier.fillMaxWidth().clickable { pickedApp = a }.padding(vertical = 8.dp)) }
                        dialog == "appshortcut" -> {
                            val a = pickedApp!!
                            val list = remember(a) { vm.shortcutsFor(a) }
                            if (list.isEmpty()) Text("No shortcuts available for ${a.label}. Aethryon must be the default launcher.")
                            list.forEach { sh -> Text(sh.shortLabel?.toString() ?: sh.id, Modifier.fillMaxWidth().clickable { vm.addShortcutItem(sh.shortLabel?.toString() ?: sh.id, "ashortcut:" + a.packageName + "|" + sh.id); dialog = ""; pickedApp = null }.padding(vertical = 8.dp)) }
                        }
                        else -> {
                            val a = pickedApp!!
                            Text("${a.label} info", Modifier.fillMaxWidth().clickable { vm.addShortcutItem("${a.label} info", "aaction:info|" + a.key); dialog = ""; pickedApp = null }.padding(vertical = 8.dp))
                            Text("${a.label} notifications", Modifier.fillMaxWidth().clickable { vm.addShortcutItem("${a.label} notifications", "aaction:notif|" + a.key); dialog = ""; pickedApp = null }.padding(vertical = 8.dp))
                        }
                    }
                }
            }
        )
    }
}

// ---------------------------------------------------------------- Notifications
@Composable
fun NotificationsScreen(vm: MainViewModel, s: LauncherSettings) {
    val notifs by vm.notifications.collectAsStateWithLifecycle()
    val connected by vm.notifConnected.collectAsStateWithLifecycle()
    val apps by vm.allApps.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refreshPermissions() }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(16.dp).verticalScroll(rememberScrollState())) {
        TopBar("Notifications") { settingsBack(vm) }
        Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text(if (vm.notifAccess && connected) "Notification access: on" else if (vm.notifAccess) "Notification access: on, connecting…" else "Notification access: off", fontSize = 16.sp)
                Text("Dots, counts and previews need Android's notification access. Aethryon never enables it by itself, keeps notification text only in memory, and never sends it anywhere.", fontSize = 12.sp)
                Button(onClick = { vm.openNotificationAccessSettings() }, modifier = Modifier.padding(top = 8.dp)) { Text(if (vm.notifAccess) "Manage access" else "Grant access") }
            }
        }
        Text("Badge style", Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NotifMode.values().forEach { m -> FilterChip(selected = s.notifMode == m, onClick = { vm.set(Keys.notifMode, m.name) }, label = { Text(m.title) }) }
        }
        SChoice("Badge position", listOf("TOP_END", "TOP_START", "BOTTOM_END", "BOTTOM_START"), s.badgePos, { it.lowercase().split('_').joinToString(" ") { w -> w.replaceFirstChar { c -> c.uppercase() } } }) { vm.set(Keys.badgePos, it) }
        SSlider("Badge size", s.badgeSize, 6..16, " dp") { vm.set(Keys.badgeSize, it) }
        ColorRow("Badge color", s.badgeColor) { vm.set(Keys.badgeColor, if (it == 0L) 0xFFE5484DL else it) }
        Toggle("Show previews", "Title and text in the quick panel and app menus", s.notifPreviews) { vm.set(Keys.notifPreviews, it) }

        Text("Current notifications", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
        if (!vm.notifAccess) Text("Unavailable until access is granted.", fontSize = 13.sp)
        else if (notifs.isEmpty()) Text("None.", fontSize = 13.sp)
        notifs.groupBy { it.pkg }.forEach { (pkg, list) ->
            val label = apps.firstOrNull { it.packageName == pkg }?.label ?: pkg
            Text("$label (${list.count { !it.summary }.coerceAtLeast(1)})", fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
            list.filter { !it.summary }.forEach { n ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text((n.title ?: "") + (n.text?.let { " · $it" } ?: ""), fontSize = 12.sp, maxLines = 2, modifier = Modifier.weight(1f))
                    if (n.clearable) TextButton(onClick = { vm.dismissNotification(n.key) }) { Text("Dismiss") }
                }
            }
        }

        Text("Per-app notification dots", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
        apps.forEach { a ->
            Toggle(a.label, null, a.packageName !in s.notifDisabledApps) { vm.setNotifEnabled(a.packageName, it) }
        }
    }
}

// ---------------------------------------------------------------- Search settings
@Composable
fun SearchSettingsScreen(vm: MainViewModel, s: LauncherSettings) {
    val providers by vm.webProviders.collectAsStateWithLifecycle()
    val aliases by vm.aliases.collectAsStateWithLifecycle()
    val excluded by vm.excluded.collectAsStateWithLifecycle()
    val apps by vm.allApps.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var kw by remember { mutableStateOf("") }
    var filesOk by remember { mutableStateOf(vm.hasFilesPermission()) }
    var contactsOk by remember { mutableStateOf(vm.hasContactsPermission()) }
    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { contactsOk = vm.hasContactsPermission(); vm.contactsPermissionChanged() }
    val filesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { filesOk = vm.hasFilesPermission(); vm.contactsPermissionChanged() }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(16.dp).verticalScroll(rememberScrollState())) {
        TopBar("Search") { settingsBack(vm) }

        Text("Providers", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
        Toggle("Apps", null, s.searchApps) { vm.set(Keys.searchApps, it) }
        Toggle("Contacts", if (contactsOk) "Permission granted" else "Needs contacts permission", s.searchContacts) {
            vm.set(Keys.searchContacts, it); if (it && !contactsOk) contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
        Toggle("App shortcuts", "Works while Aethryon is the default launcher", s.searchShortcuts) { vm.set(Keys.searchShortcuts, it) }
        Toggle("System settings", null, s.searchSettings) { vm.set(Keys.searchSettings, it) }
        Toggle("Calculator", null, s.searchCalculator) { vm.set(Keys.searchCalculator, it) }
        Toggle("Local files", if (filesOk) "Media files only (Android storage rules)" else "Needs media permission. Android only exposes media collections.", s.searchFiles) {
            vm.set(Keys.searchFiles, it); if (it && !filesOk) filesLauncher.launch(vm.filesPermissions())
        }
        Toggle("Web search", null, s.searchWeb) { vm.set(Keys.searchWeb, it) }
        Toggle("Search history", "Stored only on this device", s.searchHistory) { vm.set(Keys.searchHistory, it) }
        TextButton(onClick = { vm.clearSearchHistory() }) { Text("Clear search history") }

        Text("Provider priority", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp))
        s.providerOrder.split(',').forEach { k ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(k.lowercase().replaceFirstChar { it.uppercase() }, Modifier.weight(1f))
                TextButton(onClick = { vm.moveProvider(k, -1) }) { Text("↑") }
                TextButton(onClick = { vm.moveProvider(k, 1) }) { Text("↓") }
            }
        }

        Text("Web providers", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp))
        Text("Default: ${s.webProviderName}", fontSize = 13.sp)
        listOf("DuckDuckGo" to "https://duckduckgo.com/?q=%s", "Google" to "https://www.google.com/search?q=%s", "Bing" to "https://www.bing.com/search?q=%s", "Brave" to "https://search.brave.com/search?q=%s").forEach { (n, u) ->
            TextButton(onClick = { vm.set(Keys.webProviderName, n); vm.set(Keys.webProviderUrl, u) }) { Text("Use $n") }
        }
        providers.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.name + (if (p.keyword.isNotBlank()) "  (${p.keyword} …)" else ""), Modifier.weight(1f))
                TextButton(onClick = { vm.set(Keys.webProviderName, p.name); vm.set(Keys.webProviderUrl, p.url) }) { Text("Default") }
                TextButton(onClick = { vm.deleteWebProvider(p.id) }) { Text("Delete") }
            }
        }
        OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Provider name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(url, { url = it }, singleLine = true, label = { Text("URL with %s for the query") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(kw, { kw = it }, singleLine = true, label = { Text("Keyword (optional, e.g. \"w\")") }, modifier = Modifier.fillMaxWidth())
        TextButton(onClick = { vm.addWebProvider(name, url, kw); name = ""; url = ""; kw = "" }) { Text("Add provider") }

        Text("Aliases", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp))
        Text("Long-press an app and choose \"Search alias…\" to add one.", fontSize = 12.sp)
        aliases.forEach { a ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${a.alias} → ${apps.firstOrNull { it.key == a.key }?.label ?: "unavailable"}", Modifier.weight(1f))
                TextButton(onClick = { vm.deleteAlias(a.alias) }) { Text("Delete") }
            }
        }

        Text("Excluded from search", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp))
        if (excluded.isEmpty()) Text("None. Long-press an app and choose \"Exclude from search\".", fontSize = 12.sp)
        apps.filter { it.key in excluded }.forEach { a ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(a.label, Modifier.weight(1f)); TextButton(onClick = { vm.setExcluded(a.key, false) }) { Text("Include") }
            }
        }

        Text("Appearance", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp))
        Toggle("Group results by type", null, s.searchGroup) { vm.set(Keys.searchGroup, it) }
        Toggle("Show type filters", null, s.searchFilters) { vm.set(Keys.searchFilters, it) }
        Toggle("Square search field", null, s.searchSquare) { vm.set(Keys.searchSquare, it) }
        Toggle("Open keyboard automatically", null, s.keyboardAutoOpen) { vm.set(Keys.keyboardAutoOpen, it) }
        var maxPer by remember(s.searchMaxPerGroup) { mutableFloatStateOf(s.searchMaxPerGroup.toFloat()) }
        Text("Results per group: ${maxPer.toInt()}")
        Slider(maxPer, { maxPer = it }, valueRange = 3f..12f, onValueChangeFinished = { vm.set(Keys.searchMaxPerGroup, maxPer.toInt()) })
        var icon by remember(s.searchIconDp) { mutableFloatStateOf(s.searchIconDp.toFloat()) }
        Text("Icon size: ${icon.toInt()} dp")
        Slider(icon, { icon = it }, valueRange = 24f..64f, onValueChangeFinished = { vm.set(Keys.searchIconDp, icon.toInt()) })
        Spacer(Modifier.height(32.dp))
    }
}
