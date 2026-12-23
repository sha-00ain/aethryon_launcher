package com.aethryon.launcher.data.system

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Process
import android.provider.CalendarContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.aethryon.launcher.domain.WeatherData
import com.aethryon.launcher.domain.WeatherParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

data class BatteryState(val level: Int, val charging: Boolean)
data class EventInfo(val id: Long, val title: String, val begin: Long, val end: Long, val allDay: Boolean)

@Singleton
class BatteryReader @Inject constructor(@ApplicationContext private val ctx: Context) {
    /** Reads the sticky broadcast once; no receiver is registered and nothing polls. */
    fun read(): BatteryState? {
        val i = try { ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) } catch (e: Exception) { null } ?: return null
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        if (level < 0 || scale <= 0) return null
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        return BatteryState(level * 100 / scale, charging)
    }
}

@Singleton
class CalendarRepository @Inject constructor(@ApplicationContext private val ctx: Context) {
    fun hasPermission() = ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun upcoming(limit: Int): List<EventInfo> {
        if (!hasPermission()) return emptyList()
        return try {
            val now = System.currentTimeMillis()
            val b = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(b, now); ContentUris.appendId(b, now + 7L * 24 * 3600 * 1000)
            val proj = arrayOf(CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END, CalendarContract.Instances.ALL_DAY)
            val out = ArrayList<EventInfo>()
            ctx.contentResolver.query(b.build(), proj, null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { c ->
                while (c.moveToNext() && out.size < limit) out += EventInfo(c.getLong(0), c.getString(1) ?: "(no title)", c.getLong(2), c.getLong(3), c.getInt(4) == 1)
            }
            out
        } catch (e: Exception) { emptyList() }
    }
}

@Singleton
class UsageAccess @Inject constructor(@ApplicationContext private val ctx: Context) {
    fun granted(): Boolean = try {
        val ao = ctx.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        ao.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) { false }

    fun settingsIntent() = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    fun foregroundEvents(since: Long, until: Long): List<Pair<String, Long>> {
        val out = ArrayList<Pair<String, Long>>()
        try {
            val usm = ctx.getSystemService(UsageStatsManager::class.java)
            val ev = usm.queryEvents(since, until)
            val e = UsageEvents.Event()
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e)
                @Suppress("DEPRECATION")
                if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND && e.packageName != ctx.packageName) out += e.packageName to e.timeStamp
            }
        } catch (e: Exception) { }
        return out
    }
}

/** Optional weather via Open-Meteo (no key, no account). Only called when the user enabled weather. */
@Singleton
class WeatherRepository @Inject constructor() {
    suspend fun geocode(city: String): Triple<Double, Double, String>? = withContext(Dispatchers.IO) {
        try {
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=" + URLEncoder.encode(city, "UTF-8") + "&count=1&language=en&format=json"
            val r = JSONObject(get(url)).optJSONArray("results")?.getJSONObject(0)
            if (r == null) null else Triple(r.getDouble("latitude"), r.getDouble("longitude"), r.getString("name"))
        } catch (e: Exception) { null }
    }

    suspend fun forecast(lat: Double, lon: Double, city: String): WeatherData? = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min&forecast_days=4&timezone=auto"
            WeatherParser.parse(get(url), city, System.currentTimeMillis())
        } catch (e: Exception) { null }
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000
        try {
            if (c.responseCode != 200) throw IOException("HTTP " + c.responseCode)
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }
}
