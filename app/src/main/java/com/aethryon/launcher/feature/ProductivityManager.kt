package com.aethryon.launcher.feature

import com.aethryon.launcher.data.db.*
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.data.settings.SettingsStore
import com.aethryon.launcher.data.system.*
import com.aethryon.launcher.domain.WeatherData
import com.aethryon.launcher.domain.WeatherParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductivityManager @Inject constructor(
    private val store: SettingsStore,
    private val db: AethryonDatabase,
    private val weatherRepo: WeatherRepository,
    val calendar: CalendarRepository,
    private val battery: BatteryReader,
    private val msg: Messenger
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val weather = MutableStateFlow<WeatherData?>(null)
    val weatherStatus = MutableStateFlow("")
    val agenda = MutableStateFlow<List<EventInfo>>(emptyList())
    val batteryState = MutableStateFlow<BatteryState?>(null)
    val notes = db.productivityDao().observeNotes()
    val contacts = db.productivityDao().observeContacts()
    val cards = db.productivityDao().observeCards()

    /** Cheap, on-demand refresh (called when the launcher comes to the foreground). */
    fun refresh(s: LauncherSettings) {
        batteryState.value = battery.read()
        agenda.value = if (s.calendarEnabled) calendar.upcoming(4) else emptyList()
        if (!s.weatherEnabled) { weather.value = null; return }
        val cached = WeatherParser.fromCache(s.weatherCache)
        if (weather.value == null) weather.value = cached
        val lat = s.weatherLat.toDoubleOrNull(); val lon = s.weatherLon.toDoubleOrNull()
        if (lat == null || lon == null) { weatherStatus.value = "Set a city in Productivity settings"; return }
        if (cached != null && System.currentTimeMillis() - s.weatherTime < 60L * 60 * 1000) return
        scope.launch {
            val w = weatherRepo.forecast(lat, lon, s.weatherCity)
            if (w != null) {
                weather.value = w
                weatherStatus.value = "Updated"
                store.set(Keys.weatherCache, WeatherParser.toCache(w)); store.set(Keys.weatherTime, w.time)
            } else weatherStatus.value = if (cached != null) "Offline, showing saved forecast" else "No connection"
        }
    }

    fun setCity(name: String, s: LauncherSettings) {
        if (name.isBlank()) return
        scope.launch {
            val g = weatherRepo.geocode(name.trim())
            if (g == null) { msg.toast("City not found (needs an internet connection)"); return@launch }
            store.set(Keys.weatherCity, g.third); store.set(Keys.weatherLat, g.first.toString()); store.set(Keys.weatherLon, g.second.toString())
            store.set(Keys.weatherTime, 0L); store.set(Keys.weatherCache, "")
            weather.value = null
            refresh(s.copy(weatherCity = g.third, weatherLat = g.first.toString(), weatherLon = g.second.toString(), weatherTime = 0L, weatherCache = "", weatherEnabled = true))
        }
    }

    fun clearNotes() { scope.launch { db.productivityDao().clearNotes() } }
    fun clearContacts() { scope.launch { db.productivityDao().clearContacts() } }
    fun clearWeatherCache() { scope.launch { store.set(Keys.weatherCache, ""); store.set(Keys.weatherTime, 0L); weather.value = null } }
    fun addNote(text: String) { if (text.isNotBlank()) scope.launch { db.productivityDao().addNote(NoteEntity(text = text.trim(), time = System.currentTimeMillis())) } }
    fun deleteNote(id: Long) { scope.launch { db.productivityDao().deleteNote(id) } }
    fun addContact(name: String, number: String) { if (number.isNotBlank()) scope.launch { db.productivityDao().addContact(ContactShortcutEntity(name = name.ifBlank { number }, number = number)) } }
    fun deleteContact(id: Long) { scope.launch { db.productivityDao().deleteContact(id) } }
    fun addCard(title: String, action: String) { if (title.isNotBlank() && action.isNotBlank()) scope.launch { db.productivityDao().addCard(ActionCardEntity(title = title.trim(), action = action)) } }
    fun deleteCard(id: Long) { scope.launch { db.productivityDao().deleteCard(id) } }
}
