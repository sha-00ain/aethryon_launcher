package com.aethryon.launcher.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.domain.Calculator
import com.aethryon.launcher.domain.WeatherParser
import java.text.DateFormat
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.util.Date

private val ALL_CARDS = listOf("CLOCK" to "Clock and date", "WEATHER" to "Weather", "AGENDA" to "Agenda", "BATTERY" to "Battery",
    "SUGGESTED" to "Suggested apps", "NOTES" to "Quick notes", "CONTACTS" to "Contact shortcuts", "USAGE" to "App usage", "CALC" to "Calculator", "ACTIONS" to "Action cards")

// ------------------------------------------------------------------ Smart intelligence
@Composable
fun SmartScreen(vm: MainViewModel, s: LauncherSettings) {
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val apps by vm.allApps.collectAsStateWithLifecycle()
    val pv by vm.permissionVersion.collectAsStateWithLifecycle()
    val usageOk = remember(pv) { vm.smart.usage.granted() }
    var exclude by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    SPage("Smart intelligence", onBack = { vm.overlay = Overlay.SETTINGS }) {
        Text("Everything here runs on this device. Aethryon keeps small per-hour launch counts only, never sends them anywhere, and never invents random suggestions.", fontSize = 12.sp)
        SSwitch("Recommendations", "Show suggested apps", s.smartRecommendations) { vm.set(Keys.smartRecommendations, it) }
        SSwitch("Usage learning", "Count launches by time of day to rank suggestions", s.smartLearning) { vm.set(Keys.smartLearning, it) }
        SSlider("Suggestions shown", s.smartCount, 3..8) { vm.set(Keys.smartCount, it) }
        SHeader("Where suggestions appear")
        SSwitch("Search (empty state)", null, s.smartInSearch) { vm.set(Keys.smartInSearch, it) }
        SSwitch("Home screen (Minimal and Hybrid)", null, s.smartOnHome) { vm.set(Keys.smartOnHome, it) }
        SSwitch("Quick panel", null, s.smartInQuick) { vm.set(Keys.smartInQuick, it) }
        SSwitch("Adaptive favorites", "Show frequently used apps that are not favorites yet", s.smartAdaptiveFavorites) { vm.set(Keys.smartAdaptiveFavorites, it) }
        SSwitch("Smart category order", "Order Smart layout sections by use", s.smartCategorySort) { vm.set(Keys.smartCategorySort, it) }

        SHeader("Usage access (optional)")
        Text(if (usageOk) "Granted. Android's foreground history is folded into the local counts at most every 6 hours." else "Not granted. Aethryon only learns from launches made inside it.", fontSize = 13.sp)
        OutlinedButton(onClick = { vm.openUsageAccessSettings() }, modifier = Modifier.padding(top = 6.dp)) { Text(if (usageOk) "Manage usage access" else "Grant usage access") }

        SHeader("Excluded apps")
        Text(if (s.smartExcluded.isEmpty()) "None" else apps.filter { it.key in s.smartExcluded }.joinToString { it.label }, fontSize = 13.sp)
        OutlinedButton(onClick = { exclude = true }) { Text("Choose apps to exclude") }

        SHeader("Right now")
        Text(if (suggestions.isEmpty()) "No suggestions yet. They appear after you use some apps." else suggestions.joinToString { it.label }, fontSize = 13.sp)

        SHeader("Data")
        if (!confirmClear) OutlinedButton(onClick = { confirmClear = true }) { Text("Delete learning data") }
        else Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Delete all counts?", Modifier.weight(1f))
            TextButton(onClick = { vm.smart.clearLearning(); confirmClear = false }) { Text("Delete") }
            TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
        }
        SResetRow("intelligence settings") { vm.resetSection("smart"); vm.smart.clearLearning() }
    }

    if (exclude) AlertDialog(
        onDismissRequest = { exclude = false }, title = { Text("Exclude from learning") },
        confirmButton = { TextButton(onClick = { exclude = false }) { Text("Done") } },
        text = {
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(apps, key = { it.key }) { a ->
                    val on = a.key in s.smartExcluded
                    Row(Modifier.fillMaxWidth().clickable { vm.set(Keys.smartExcluded, if (on) s.smartExcluded - a.key else s.smartExcluded + a.key) }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(on, { vm.set(Keys.smartExcluded, if (it) s.smartExcluded + a.key else s.smartExcluded - a.key) }); Text(a.label)
                    }
                }
            }
        }
    )
}

// ------------------------------------------------------------------ Productivity settings
@Composable
fun ProductivityScreen(vm: MainViewModel, s: LauncherSettings) {
    val apps by vm.allApps.collectAsStateWithLifecycle()
    val contacts by vm.productivity.contacts.collectAsStateWithLifecycle(emptyList())
    val cards by vm.productivity.cards.collectAsStateWithLifecycle(emptyList())
    val status by vm.productivity.weatherStatus.collectAsStateWithLifecycle()
    var city by remember(s.weatherCity) { mutableStateOf(s.weatherCity) }
    var appPick by remember { mutableStateOf("") }          // "calendar" | "notes"
    var cardTitle by remember { mutableStateOf("") }
    var cardAction by remember { mutableStateOf("") }
    var chooser by remember { mutableStateOf(false) }
    var calOk by remember { mutableStateOf(vm.productivity.calendar.hasPermission()) }
    val calPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        calOk = ok; vm.set(Keys.calendarEnabled, ok); vm.refreshPermissions()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val uri = r.data?.data
        if (r.resultCode == Activity.RESULT_OK && uri != null) {
            try {
                vm.appContext.contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null)?.use { c ->
                    if (c.moveToFirst()) vm.productivity.addContact(c.getString(0) ?: "", c.getString(1) ?: "")
                }
            } catch (e: Exception) { }
        }
    }
    var manualName by remember { mutableStateOf("") }
    var manualNumber by remember { mutableStateOf("") }
    val formats = listOf("EEEE, d MMMM", "d MMM yyyy", "EEE d/M", "yyyy-MM-dd", "MMMM d")
    val order = s.dashboardCards.split(",").filter { it.isNotBlank() }

    SPage("Productivity", onBack = { vm.overlay = Overlay.SETTINGS }) {
        SHeader("Clock and date")
        SSlider("Clock size", s.clockSizeSp, 32..96, " sp") { vm.set(Keys.clockSizeSp, it) }
        SChoice("Date format", formats, s.dateFormat, { it }) { vm.set(Keys.dateFormat, it) }
        SSwitch("Info strip on home", "Weather, next event and battery under the clock (Minimal and Hybrid)", s.infoStrip) { vm.set(Keys.infoStrip, it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.openAlarms() }) { Text("Alarms") }
            OutlinedButton(onClick = { vm.openTimers() }) { Text("Timers") }
        }

        SHeader("Calendar")
        SSwitch("Show upcoming events", if (calOk) "Calendar permission granted" else "Needs calendar permission", s.calendarEnabled) {
            if (it && !calOk) calPerm.launch(Manifest.permission.READ_CALENDAR) else vm.set(Keys.calendarEnabled, it)
        }
        SLink("Calendar app: " + (apps.firstOrNull { it.packageName == s.calendarApp }?.label ?: "system default"), "Used by calendar shortcuts") { appPick = "calendar" }

        SHeader("Weather")
        SSwitch("Show weather", "Optional. Uses open-meteo.com when enabled; nothing else needs the internet.", s.weatherEnabled) { vm.set(Keys.weatherEnabled, it) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(city, { city = it }, singleLine = true, label = { Text("City") }, modifier = Modifier.weight(1f))
            TextButton(onClick = { vm.productivity.setCity(city, s) }) { Text("Set") }
        }
        SSwitch("Fahrenheit", null, s.weatherFahrenheit) { vm.set(Keys.weatherFahrenheit, it) }
        Text(status.ifEmpty { if (s.weatherCity.isEmpty()) "No city set" else s.weatherCity }, fontSize = 12.sp)
        OutlinedButton(onClick = { vm.productivity.refresh(s.copy(weatherTime = 0L)) }) { Text("Refresh now") }

        SHeader("Notes")
        SLink("Notes app: " + (apps.firstOrNull { it.packageName == s.notesApp }?.label ?: "not set"), "Opened by the notes shortcut") { appPick = "notes" }

        SHeader("Contact shortcuts")
        contacts.forEach { c -> Row(verticalAlignment = Alignment.CenterVertically) { Text(c.name + "  " + c.number, Modifier.weight(1f)); TextButton(onClick = { vm.productivity.deleteContact(c.id) }) { Text("Remove") } } }
        OutlinedButton(onClick = { picker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)) }) { Text("Pick from contacts") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(manualName, { manualName = it }, singleLine = true, label = { Text("Name") }, modifier = Modifier.weight(1f))
            OutlinedTextField(manualNumber, { manualNumber = it }, singleLine = true, label = { Text("Number") }, modifier = Modifier.weight(1f))
        }
        TextButton(onClick = { vm.productivity.addContact(manualName, manualNumber); manualName = ""; manualNumber = "" }) { Text("Add manually") }

        SHeader("Dashboard cards")
        ALL_CARDS.forEach { (id, label) ->
            val on = id in order
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(on, { b -> vm.setDashboard(if (b) order + id else order - id) })
                Text(label, Modifier.weight(1f).padding(start = 12.dp))
                if (on) {
                    TextButton(onClick = { val i = order.indexOf(id); if (i > 0) vm.setDashboard(order.toMutableList().also { l -> l.removeAt(i); l.add(i - 1, id) }) }) { Text("↑") }
                    TextButton(onClick = { val i = order.indexOf(id); if (i < order.lastIndex) vm.setDashboard(order.toMutableList().also { l -> l.removeAt(i); l.add(i + 1, id) }) }) { Text("↓") }
                }
            }
        }
        OutlinedButton(onClick = { vm.overlay = Overlay.DASHBOARD }) { Text("Open dashboard") }

        SHeader("Action cards")
        cards.forEach { c -> Row(verticalAlignment = Alignment.CenterVertically) { Text(c.title, Modifier.weight(1f)); TextButton(onClick = { vm.productivity.deleteCard(c.id) }) { Text("Remove") } } }
        OutlinedTextField(cardTitle, { cardTitle = it }, singleLine = true, label = { Text("Card title") }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (cardAction.isEmpty()) "No action chosen" else com.aethryon.launcher.domain.GestureEngine.describe(cardAction) { vm.appLabelOf(it) }, Modifier.weight(1f), fontSize = 13.sp)
            TextButton(onClick = { chooser = true }) { Text("Choose action") }
        }
        TextButton(onClick = { vm.productivity.addCard(cardTitle, cardAction); cardTitle = ""; cardAction = "" }) { Text("Add card") }
        SResetRow("productivity settings") { vm.resetSection("productivity") }
    }

    if (appPick.isNotEmpty()) AlertDialog(
        onDismissRequest = { appPick = "" }, title = { Text(if (appPick == "calendar") "Calendar app" else "Notes app") },
        confirmButton = { TextButton(onClick = { appPick = "" }) { Text("Close") } },
        text = {
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                item { Text("None / system default", Modifier.fillMaxWidth().clickable { vm.set(if (appPick == "calendar") Keys.calendarApp else Keys.notesApp, ""); appPick = "" }.padding(vertical = 8.dp)) }
                items(apps, key = { it.key }) { a -> Text(a.label, Modifier.fillMaxWidth().clickable { vm.set(if (appPick == "calendar") Keys.calendarApp else Keys.notesApp, a.packageName); appPick = "" }.padding(vertical = 8.dp)) }
            }
        }
    )
    if (chooser) ActionChooser(vm, false, cardAction, "Card action", { cardAction = it }) { chooser = false }
}

// ------------------------------------------------------------------ Dashboard
@Composable
private fun DCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
fun DashboardScreen(vm: MainViewModel, s: LauncherSettings) {
    val weather by vm.productivity.weather.collectAsStateWithLifecycle()
    val agenda by vm.productivity.agenda.collectAsStateWithLifecycle()
    val battery by vm.productivity.batteryState.collectAsStateWithLifecycle()
    val notes by vm.productivity.notes.collectAsStateWithLifecycle(emptyList())
    val contacts by vm.productivity.contacts.collectAsStateWithLifecycle(emptyList())
    val cards by vm.productivity.cards.collectAsStateWithLifecycle(emptyList())
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()
    val stats by vm.launchStats.collectAsStateWithLifecycle()
    val apps by vm.allApps.collectAsStateWithLifecycle()
    var note by remember { mutableStateOf("") }
    var expr by remember { mutableStateOf("") }
    val calPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> vm.set(Keys.calendarEnabled, ok); vm.refreshPermissions() }
    LaunchedEffect(Unit) { vm.refreshPermissions() }

    SPage("Dashboard", onBack = { vm.overlay = Overlay.NONE }) {
        s.dashboardCards.split(",").filter { it.isNotBlank() }.forEach { id ->
            when (id) {
                "CLOCK" -> DCard("Today") {
                    ClockHeader(s, MaterialTheme.colorScheme.onSurface)
                    Text("Week " + LocalDate.now().get(IsoFields.WEEK_OF_WEEK_BASED_YEAR), fontSize = 12.sp)
                    Row { TextButton(onClick = { vm.openCalendarApp() }) { Text("Calendar") }; TextButton(onClick = { vm.openAlarms() }) { Text("Alarms") }; TextButton(onClick = { vm.openTimers() }) { Text("Timers") } }
                }
                "WEATHER" -> DCard("Weather") {
                    val w = weather
                    if (!s.weatherEnabled) Text("Weather is off. Enable it in Productivity settings.", fontSize = 13.sp)
                    else if (w == null) Text("No forecast yet.", fontSize = 13.sp)
                    else {
                        Text(w.city + "  " + WeatherParser.format(w.tempC, s.weatherFahrenheit) + "  " + WeatherParser.describe(w.code), fontSize = 18.sp)
                        w.days.drop(1).forEach { d -> Text(d.date + "  " + WeatherParser.format(d.minC, s.weatherFahrenheit) + " – " + WeatherParser.format(d.maxC, s.weatherFahrenheit) + "  " + WeatherParser.describe(d.code), fontSize = 12.sp) }
                        Text("Updated " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(w.time)), fontSize = 11.sp)
                    }
                }
                "AGENDA" -> DCard("Agenda") {
                    if (!s.calendarEnabled) { Text("Calendar events are off.", fontSize = 13.sp); TextButton(onClick = { calPerm.launch(Manifest.permission.READ_CALENDAR) }) { Text("Enable") } }
                    else if (agenda.isEmpty()) Text("No events in the next 7 days.", fontSize = 13.sp)
                    agenda.forEach { e -> Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(e.begin)) + "  " + e.title, Modifier.fillMaxWidth().clickable { vm.openEvent(e) }.padding(vertical = 4.dp), fontSize = 14.sp) }
                    TextButton(onClick = { vm.addEvent() }) { Text("Add event") }
                }
                "BATTERY" -> DCard("Battery") {
                    val b = battery
                    if (b == null) Text("Battery information is not available.", fontSize = 13.sp)
                    else { Text("${b.level}%" + if (b.charging) "  ·  charging" else "", fontSize = 18.sp); LinearProgressIndicator(progress = { b.level / 100f }, Modifier.fillMaxWidth().padding(top = 6.dp)) }
                }
                "SUGGESTED" -> DCard("Suggested apps") {
                    if (suggestions.isEmpty()) Text("Suggestions appear after you use some apps.", fontSize = 13.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suggestions, key = { it.key }) { a -> AppCell(vm, a, 44.dp, true, 11, MaterialTheme.colorScheme.onSurface, Modifier.width(70.dp), onClick = { vm.launchApp(a); vm.overlay = Overlay.NONE }, onLongClick = { vm.sheetApp = a }) }
                    }
                }
                "NOTES" -> DCard("Quick notes") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(note, { note = it }, singleLine = true, placeholder = { Text("New note") }, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.productivity.addNote(note); note = "" }) { Text("Add") }
                    }
                    notes.take(8).forEach { n -> Row(verticalAlignment = Alignment.CenterVertically) { Text(n.text, Modifier.weight(1f), fontSize = 14.sp); TextButton(onClick = { vm.productivity.deleteNote(n.id) }) { Text("✕") } } }
                    TextButton(onClick = { vm.openNotesApp() }) { Text("Open notes app") }
                }
                "CONTACTS" -> DCard("Contacts") {
                    if (contacts.isEmpty()) Text("Add contact shortcuts in Productivity settings.", fontSize = 13.sp)
                    contacts.forEach { c -> Row(verticalAlignment = Alignment.CenterVertically) { Text(c.name, Modifier.weight(1f)); TextButton(onClick = { vm.callNumber(c.number) }) { Text("Call") }; TextButton(onClick = { vm.messageContact(c.number) }) { Text("Message") } } }
                }
                "USAGE" -> DCard("App usage") {
                    val top = stats.sortedByDescending { it.count }.take(5)
                    if (top.isEmpty()) Text("No usage recorded yet.", fontSize = 13.sp)
                    val max = (top.firstOrNull()?.count ?: 1).coerceAtLeast(1)
                    top.forEach { st ->
                        val label = apps.firstOrNull { it.key == st.key }?.label ?: return@forEach
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(label, Modifier.width(110.dp), maxLines = 1, fontSize = 13.sp)
                            Box(Modifier.height(10.dp).fillMaxWidth(st.count.toFloat() / max * 0.7f).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.primary))
                            Text(" ${st.count}", fontSize = 12.sp)
                        }
                    }
                }
                "CALC" -> DCard("Calculator") {
                    OutlinedTextField(expr, { expr = it }, singleLine = true, placeholder = { Text("2*(3+4)") }, modifier = Modifier.fillMaxWidth())
                    val r = if (expr.isBlank()) null else Calculator.evaluate(expr)
                    Text(if (expr.isBlank()) "" else if (r == null) "Not a valid expression" else "= " + Calculator.format(r), fontSize = 20.sp, modifier = Modifier.padding(top = 4.dp))
                    TextButton(onClick = { vm.openCalculatorApp() }) { Text("Open calculator app") }
                }
                "ACTIONS" -> DCard("Actions") {
                    if (cards.isEmpty()) Text("Create action cards in Productivity settings.", fontSize = 13.sp)
                    cards.forEach { c -> OutlinedButton(onClick = { vm.runAction(c.action) }, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) { Text(c.title) } }
                }
                else -> {}
            }
        }
    }
}
