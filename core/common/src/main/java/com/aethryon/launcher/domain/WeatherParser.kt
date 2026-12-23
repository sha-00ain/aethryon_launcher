package com.aethryon.launcher.domain

import org.json.JSONArray
import org.json.JSONObject

data class WeatherDay(val date: String, val maxC: Double, val minC: Double, val code: Int)
data class WeatherData(val city: String, val tempC: Double, val code: Int, val days: List<WeatherDay>, val time: Long)

object WeatherParser {
    /** Parses an Open-Meteo forecast response. Returns null when the payload is unusable. */
    fun parse(json: String, city: String, now: Long): WeatherData? = try {
        val o = JSONObject(json)
        val cur = o.getJSONObject("current")
        val d = o.getJSONObject("daily")
        val t = d.getJSONArray("time"); val mx = d.getJSONArray("temperature_2m_max")
        val mn = d.getJSONArray("temperature_2m_min"); val wc = d.getJSONArray("weather_code")
        val days = (0 until minOf(t.length(), 4)).map { WeatherDay(t.getString(it), mx.getDouble(it), mn.getDouble(it), wc.getInt(it)) }
        WeatherData(city, cur.getDouble("temperature_2m"), cur.getInt("weather_code"), days, now)
    } catch (e: Exception) { null }

    fun toCache(w: WeatherData): String {
        val o = JSONObject().put("city", w.city).put("temp", w.tempC).put("code", w.code).put("time", w.time)
        val a = JSONArray()
        w.days.forEach { a.put(JSONObject().put("d", it.date).put("max", it.maxC).put("min", it.minC).put("code", it.code)) }
        return o.put("days", a).toString()
    }

    fun fromCache(s: String?): WeatherData? = try {
        if (s.isNullOrBlank()) null else {
            val o = JSONObject(s)
            val a = o.getJSONArray("days")
            WeatherData(o.getString("city"), o.getDouble("temp"), o.getInt("code"),
                (0 until a.length()).map { val x = a.getJSONObject(it); WeatherDay(x.getString("d"), x.getDouble("max"), x.getDouble("min"), x.getInt("code")) },
                o.getLong("time"))
        }
    } catch (e: Exception) { null }

    fun describe(code: Int): String = when (code) {
        0 -> "Clear"; 1, 2 -> "Mostly clear"; 3 -> "Overcast"; 45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"; 61, 63, 65, 66, 67 -> "Rain"; 71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"; 85, 86 -> "Snow showers"; 95, 96, 99 -> "Thunderstorm"; else -> "Unknown"
    }

    fun format(tempC: Double, fahrenheit: Boolean): String =
        if (fahrenheit) "${Math.round(tempC * 9 / 5 + 32)}°F" else "${Math.round(tempC)}°C"
}
