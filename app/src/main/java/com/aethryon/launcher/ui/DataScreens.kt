package com.aethryon.launcher.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.db.ProfileEntity
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.domain.BackupCodec
import com.aethryon.launcher.feature.NeedPassword
import com.aethryon.launcher.feature.ParsedBackup
import com.aethryon.launcher.feature.RestoreSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
internal fun SConfirm(label: String, desc: String? = null, confirmText: String = "Delete", onConfirm: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    if (!ask) SLink(label, desc) { ask = true }
    else Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$label?", Modifier.weight(1f))
        TextButton(onClick = { onConfirm(); ask = false }) { Text(confirmText) }
        TextButton(onClick = { ask = false }) { Text("Cancel") }
    }
}

// ------------------------------------------------------------------ Profiles
@Composable
fun ProfilesScreen(vm: MainViewModel, s: LauncherSettings) {
    val profiles by vm.profiles.profiles.collectAsStateWithLifecycle(emptyList())
    var newName by remember { mutableStateOf("") }
    var rename by remember { mutableStateOf<ProfileEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<ProfileEntity?>(null) }
    var exportTarget by remember { mutableStateOf<ProfileEntity?>(null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { vm.profiles.importFrom(it) } }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { u -> u?.let { uri -> exportTarget?.let { vm.profiles.exportTo(uri, it) } } }
    LaunchedEffect(Unit) { vm.profiles.seedPresets() }

    SPage("Profiles", onBack = { vm.overlay = Overlay.SETTINGS }) {
        Text("A profile remembers your layout, theme, icons, animation, drawer, search, dashboard, favorites and which categories are shown. Switching never changes Do Not Disturb or other protected system settings.", fontSize = 12.sp)
        profiles.forEach { p ->
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(p.name + (if (p.id == s.activeProfileId) "  ·  active" else "") + (if (p.isDefault) "  ·  default" else ""), fontSize = 17.sp)
                    Text(p.kind.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 12.sp)
                    Row { TextButton(onClick = { vm.activateProfile(p) }) { Text("Switch") }; TextButton(onClick = { preview = p }) { Text("Preview") }; TextButton(onClick = { vm.profiles.updateFromCurrent(p) }) { Text("Save current") } }
                    Row {
                        TextButton(onClick = { rename = p; renameText = p.name }) { Text("Rename") }
                        TextButton(onClick = { vm.profiles.duplicate(p) }) { Text("Duplicate") }
                        TextButton(onClick = { exportTarget = p; exporter.launch(p.name.replace(' ', '_') + ".aethprofile.txt") }) { Text("Export") }
                    }
                    Row {
                        if (!p.isDefault) TextButton(onClick = { vm.profiles.setDefault(p) }) { Text("Make default") }
                        if (profiles.size > 1) TextButton(onClick = { vm.profiles.delete(p) }) { Text("Delete") }
                    }
                }
            }
        }
        SHeader("New profile")
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text("Name") }, modifier = Modifier.weight(1f))
            TextButton(onClick = { vm.profiles.create(newName); newName = "" }) { Text("Create from current") }
        }
        OutlinedButton(onClick = { importer.launch(arrayOf("*/*")) }) { Text("Import profile file") }
    }

    rename?.let { p ->
        AlertDialog(onDismissRequest = { rename = null }, title = { Text("Rename profile") },
            text = { OutlinedTextField(renameText, { renameText = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.profiles.rename(p, renameText); rename = null }) { Text("Save") } })
    }
    preview?.let { p ->
        AlertDialog(onDismissRequest = { preview = null }, title = { Text(p.name) },
            text = { Column { vm.profiles.describe(p).forEach { Text("• $it", fontSize = 14.sp) } } },
            confirmButton = { TextButton(onClick = { vm.activateProfile(p); preview = null }) { Text("Switch") } },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("Close") } })
    }
}

// ------------------------------------------------------------------ Privacy
@Composable
fun PrivacyScreen(vm: MainViewModel, s: LauncherSettings) {
    val ctx = LocalContext.current
    val pv by vm.permissionVersion.collectAsStateWithLifecycle()
    var counts by remember { mutableStateOf<List<Pair<String, Int>>>(emptyList()) }
    var tick by remember { mutableIntStateOf(0) }
    val audit = remember(pv) { vm.permissionAudit() }
    LaunchedEffect(tick, pv) { counts = vm.dataCounts() }
    val contacts = remember(pv) { vm.hasContactsPermission() }
    val calendar = remember(pv) { vm.productivity.calendar.hasPermission() }
    val usage = remember(pv) { vm.smart.usage.granted() }
    val files = remember(pv) { vm.hasFilesPermission() }
    val contactsReq = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshPermissions() }
    val calReq = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshPermissions() }
    val filesReq = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { vm.refreshPermissions() }
    LaunchedEffect(Unit) { vm.refreshPermissions() }

    @Composable fun perm(name: String, on: Boolean, why: String, grant: (() -> Unit)?) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(name + "  ·  " + if (on) "on" else "off", fontSize = 15.sp); Text(why, fontSize = 12.sp) }
            if (!on && grant != null) TextButton(onClick = grant) { Text("Grant") } else if (on) TextButton(onClick = { vm.openAppDetails() }) { Text("Manage") }
        }
    }

    SPage("Privacy", onBack = { vm.overlay = Overlay.SETTINGS }) {
        Text("No account, no ads, no tracking. Everything is stored on this device. Optional features ask for permission only when you turn them on.", fontSize = 13.sp)

        SHeader("Permissions")
        perm("Notification access", vm.notifAccess, "Dots, counts and previews. Content stays in memory.", { vm.openNotificationAccessSettings() })
        perm("Usage access", usage, "Optional: improves suggestions. Counts stay local.", { vm.openUsageAccessSettings() })
        perm("Contacts", contacts, "Contact search and shortcuts.", { contactsReq.launch(Manifest.permission.READ_CONTACTS) })
        perm("Calendar", calendar, "Upcoming events on the dashboard.", { calReq.launch(Manifest.permission.READ_CALENDAR) })
        perm("Media files", files, "File search (media only).", { filesReq.launch(vm.filesPermissions()) })
        Text("To revoke a permission, use Manage (Android's app settings).", fontSize = 12.sp)

        SHeader("Optional features enabled")
        val on = buildList {
            if (s.smartLearning) add("Usage learning (local)"); if (s.weatherEnabled) add("Weather (contacts open-meteo.com)")
            if (s.calendarEnabled) add("Calendar events"); if (s.searchContacts) add("Contact search"); if (s.searchFiles) add("File search")
            if (s.notifMode.name != "OFF") add("Notification dots"); if (s.searchHistory) add("Search history")
        }
        Text(if (on.isEmpty()) "None" else on.joinToString("\n") { "• $it" }, fontSize = 13.sp)

        SHeader("Data stored on this device")
        counts.forEach { (n, c) -> Text("$n: $c", fontSize = 13.sp) }
        SConfirm("Delete search history") { vm.clearSearchHistory(); tick++ }
        SConfirm("Delete learning data", "Usage counters used for suggestions") { vm.smart.clearLearning(); tick++ }
        SConfirm("Delete quick notes") { vm.productivity.clearNotes(); tick++ }
        SConfirm("Delete contact shortcuts") { vm.productivity.clearContacts(); tick++ }
        SConfirm("Delete weather cache") { vm.productivity.clearWeatherCache() }
        SConfirm("Reset all custom icons") { vm.icons.resetAll() }

        SHeader("Search and learning controls")
        SLink("Search privacy", "Providers, history and exclusions") { vm.overlay = Overlay.SEARCH_SETTINGS }
        SLink("Usage learning", "Enable, exclude apps, delete data") { vm.overlay = Overlay.SMART }
        SLink("Hidden apps") { vm.overlay = Overlay.HIDDEN_APPS }
        Text("Hiding an app only removes it from Aethryon. It stays visible in Android settings and other launchers.", fontSize = 12.sp)

        SHeader("Authentication")
        Text("Uses your fingerprint, face or screen lock. If the device has no screen lock, protection cannot be enabled.", fontSize = 12.sp)
        SSwitch("Protect settings", null, s.protectSettings) { vm.setProtection(Keys.protectSettings, it) }
        SSwitch("Protect backup and restore", null, s.protectBackup) { vm.setProtection(Keys.protectBackup, it) }
        SSwitch("Protect hidden apps", null, s.protectHidden) { vm.setProtection(Keys.protectHidden, it) }
        OutlinedButton(onClick = { vm.requestAuth("Test authentication") }) { Text("Test authentication") }

        SHeader("Permission audit")
        Text("Declared by Aethryon (" + audit.size + "):", fontSize = 12.sp)
        audit.forEach { (n, g) -> Text((if (g) "✓ " else "○ ") + n, fontSize = 12.sp) }
        SResetRow("privacy settings") { vm.resetSection("privacy") }
    }
}

// ------------------------------------------------------------------ Backup & restore
@Composable
fun BackupScreen(vm: MainViewModel, s: LauncherSettings) {
    val scope = rememberCoroutineScope()
    var encrypt by remember { mutableStateOf(false) }
    var personal by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }
    var askPassword by remember { mutableStateOf(false) }
    var restorePw by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf<ParsedBackup?>(null) }
    var summary by remember { mutableStateOf<RestoreSummary?>(null) }

    fun tryOpen(bytes: ByteArray, pw: CharArray?) {
        scope.launch {
            try {
                val p = withContext(Dispatchers.Default) { vm.backup.open(bytes, pw) }
                parsed = p; summary = vm.backup.summarize(p); askPassword = false
            } catch (e: NeedPassword) { askPassword = true } catch (e: BackupCodec.BackupException) { message = e.message; askPassword = false } catch (e: Exception) { message = "Could not read this backup."; askPassword = false }
        }
    }

    val creator = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val text = vm.backup.create(personal)
                val bytes = withContext(Dispatchers.Default) { vm.backup.toBytes(text, if (encrypt) password.toCharArray() else null) }
                withContext(Dispatchers.IO) { vm.backup.writeTo(uri, bytes) }
                message = "Backup saved" + if (encrypt) " (encrypted)." else "."
            } catch (e: Exception) { message = "Backup failed." }
            busy = false
        }
    }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { vm.backup.readFrom(uri) }
                pendingBytes = bytes; tryOpen(bytes, null)
            } catch (e: Exception) { message = "Could not read the file." }
        }
    }

    SPage("Backup and restore", onBack = { vm.overlay = Overlay.SETTINGS }) {
        Text("Backups include launcher settings, layout, folders, dock, gestures, search, themes, icon settings, categories, hidden apps and profiles. They do not include app data, widgets' contents or custom icon images.", fontSize = 12.sp)
        SHeader("Create backup")
        SSwitch("Encrypt with a password", "AES-256. If you forget the password the backup cannot be opened.", encrypt) { encrypt = it }
        if (encrypt) OutlinedTextField(password, { password = it }, singleLine = true, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        SSwitch("Include notes and contact shortcuts", "Personal data. Off by default.", personal) { personal = it }
        Button(enabled = !busy && (!encrypt || password.length >= 6), onClick = { creator.launch("aethryon-backup" + (if (encrypt) ".aethbak" else ".json")) }) { Text("Create backup file") }
        if (encrypt && password.length < 6) Text("Use at least 6 characters.", fontSize = 12.sp)

        SHeader("Restore")
        Text("You will see a summary first and can cancel. Nothing changes until you confirm.", fontSize = 12.sp)
        Button(enabled = !busy, onClick = { opener.launch(arrayOf("*/*")) }) { Text("Choose backup file") }
        SConfirm("Undo last restore", "Puts back the setup from just before the last restore", "Undo") {
            scope.launch { message = try { if (vm.backup.undoLastRestore()) "Previous setup restored." else "Nothing to undo." } catch (e: Exception) { "Undo failed." } }
        }
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp)) }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
    }

    if (askPassword) AlertDialog(
        onDismissRequest = { askPassword = false }, title = { Text("Password required") },
        text = { OutlinedTextField(restorePw, { restorePw = it }, singleLine = true, visualTransformation = PasswordVisualTransformation(), label = { Text("Backup password") }) },
        confirmButton = { TextButton(onClick = { pendingBytes?.let { b -> tryOpen(b, restorePw.toCharArray()) } }) { Text("Open") } },
        dismissButton = { TextButton(onClick = { askPassword = false }) { Text("Cancel") } }
    )

    val sm = summary; val ps = parsed
    if (sm != null && ps != null) AlertDialog(
        onDismissRequest = { if (!busy) { summary = null; parsed = null } },
        title = { Text("Restore this backup?") },
        text = {
            Column {
                if (sm.created > 0) Text("Created " + DateFormat.getDateTimeInstance().format(Date(sm.created)), fontSize = 12.sp)
                Text("${sm.homeItems} home items, ${sm.favorites} favorites, ${sm.themes} themes, ${sm.profiles} profiles" + if (sm.hasPersonal) ", notes and contacts" else "", fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
                sm.warnings.forEach { Text("• $it", fontSize = 12.sp) }
                Text("This replaces your current launcher setup. A safety copy is kept so you can undo.", fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                scope.launch {
                    busy = true
                    message = try { vm.backup.apply(ps); "Restore complete." } catch (e: Exception) { e.message ?: "Restore failed." }
                    busy = false; summary = null; parsed = null; vm.refreshPermissions()
                }
            }) { Text("Restore") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = { summary = null; parsed = null }) { Text("Cancel") } }
    )
}
