package com.aethryon.launcher

import com.aethryon.launcher.data.settings.AnimConfig
import com.aethryon.launcher.data.settings.IconConfig
import com.aethryon.launcher.data.settings.ThemeConfig
import com.aethryon.launcher.domain.*
import org.junit.Assert.*
import org.junit.Test

class KVTest {
    @Test fun roundTripWithAwkwardValues() {
        val m = mapOf("a=b" to "x\ny=z", "plain" to "v", "slash" to "a\\b")
        assertEquals(m, KV.decode(KV.encode(m)))
    }
    @Test fun nestedEncodingSurvives() {
        val inner = KV.encode(mapOf("k" to "1", "j" to "2"))
        val outer = KV.encode(mapOf("config" to inner))
        assertEquals(mapOf("k" to "1", "j" to "2"), KV.decode(KV.decode(outer)["config"]))
    }
    @Test fun emptyAndNull() { assertTrue(KV.decode(null).isEmpty()); assertTrue(KV.decode("").isEmpty()) }
}

class CryptoTest {
    @Test fun roundTrip() {
        val enc = Crypto.encrypt("hello backup".toByteArray(), "secret1".toCharArray())
        assertTrue(Crypto.isEncrypted(enc))
        assertEquals("hello backup", Crypto.decrypt(enc, "secret1".toCharArray())!!.toString(Charsets.UTF_8))
    }
    @Test fun wrongPasswordFails() {
        val enc = Crypto.encrypt("data".toByteArray(), "right-pass".toCharArray())
        assertNull(Crypto.decrypt(enc, "wrong-pass".toCharArray()))
    }
    @Test fun tamperedDataFails() {
        val enc = Crypto.encrypt("data".toByteArray(), "right-pass".toCharArray())
        enc[enc.size - 3] = (enc[enc.size - 3].toInt() xor 1).toByte()
        assertNull(Crypto.decrypt(enc, "right-pass".toCharArray()))
    }
    @Test fun plainTextIsNotEncrypted() { assertFalse(Crypto.isEncrypted("{}".toByteArray())) }
}

class BackupCodecTest {
    @Test fun wrapUnwrap() {
        val (v, p) = BackupCodec.unwrap(BackupCodec.wrap("{\"a\":1}", 5L, "1.0"))
        assertEquals(1, v); assertEquals("{\"a\":1}", p)
    }
    @Test fun notABackup() {
        assertThrows(BackupCodec.BackupException::class.java) { BackupCodec.unwrap("not json") }
        assertThrows(BackupCodec.BackupException::class.java) { BackupCodec.unwrap("{\"format\":\"other\"}") }
    }
    @Test fun tamperedPayloadRejected() {
        val t = BackupCodec.wrap("{\"a\":1}", 5L, "1.0").replace("\\\"a\\\":1", "\\\"a\\\":2")
        assertThrows(BackupCodec.BackupException::class.java) { BackupCodec.unwrap(t) }
    }
    @Test fun newerVersionRejected() {
        val t = org.json.JSONObject(BackupCodec.wrap("{}", 1L, "x")).put("version", 99).toString()
        val e = assertThrows(BackupCodec.BackupException::class.java) { BackupCodec.unwrap(t) }
        assertTrue(e.message!!.contains("newer"))
    }
}

class SmartEngineTest {
    private val now = 1_700_000_000_000L
    @Test fun slotsDistinguishWeekend() { assertEquals(9, SmartEngine.slot(9, false)); assertEquals(33, SmartEngine.slot(9, true)) }
    @Test fun timeOfDayMatters() {
        val morning = IntArray(48).also { it[SmartEngine.slot(8, false)] = 10 }
        val night = IntArray(48).also { it[SmartEngine.slot(22, false)] = 10 }
        val stats = mapOf("news" to SmartEngine.Stat(10, now), "game" to SmartEngine.Stat(10, now))
        val r = SmartEngine.recommend(listOf("news", "game"), stats, mapOf("news" to morning, "game" to night), now, 8, false, 2, emptySet())
        assertEquals("news", r.first())
    }
    @Test fun excludedAndUnknownAreSkipped() {
        val stats = mapOf("a" to SmartEngine.Stat(5, now))
        assertTrue(SmartEngine.recommend(listOf("a", "b"), stats, emptyMap(), now, 8, false, 5, setOf("a")).isEmpty())
    }
    @Test fun deterministic() {
        val stats = mapOf("a" to SmartEngine.Stat(3, now), "b" to SmartEngine.Stat(3, now))
        val r1 = SmartEngine.recommend(listOf("a", "b"), stats, emptyMap(), now, 8, false, 5, emptySet())
        val r2 = SmartEngine.recommend(listOf("b", "a"), stats, emptyMap(), now, 8, false, 5, emptySet())
        assertEquals(r1, r2)
    }
    @Test fun respectsLimit() {
        val stats = (1..10).associate { "k$it" to SmartEngine.Stat(it, now) }
        assertEquals(3, SmartEngine.recommend(stats.keys.toList(), stats, emptyMap(), now, 8, false, 3, emptySet()).size)
    }
}

class WeatherParserTest {
    private val json = """{"current":{"temperature_2m":21.4,"weather_code":3},
        "daily":{"time":["2026-01-01","2026-01-02"],"temperature_2m_max":[25.0,24.0],"temperature_2m_min":[15.0,14.0],"weather_code":[3,61]}}"""
    @Test fun parsesForecast() {
        val w = WeatherParser.parse(json, "Dhaka", 1L)!!
        assertEquals(21.4, w.tempC, 0.01); assertEquals(2, w.days.size); assertEquals("Dhaka", w.city)
    }
    @Test fun cacheRoundTrip() {
        val w = WeatherParser.parse(json, "Dhaka", 7L)!!
        assertEquals(w, WeatherParser.fromCache(WeatherParser.toCache(w)))
    }
    @Test fun garbageIsNull() { assertNull(WeatherParser.parse("nope", "x", 1L)); assertNull(WeatherParser.fromCache("nope")) }
    @Test fun formatsUnits() { assertEquals("21°C", WeatherParser.format(21.4, false)); assertEquals("70°F", WeatherParser.format(21.1, true)) }
}

class ConfigTest {
    @Test fun themeRoundTripAndClamp() {
        val c = ThemeConfig(primary = 0xFF112233L, font = "serif", textScale = 120)
        assertEquals(c, ThemeConfig.decode(c.encode()))
        assertEquals(140, ThemeConfig.decode(KV.encode(mapOf("textScale" to "999"))).textScale)
        assertEquals(ThemeConfig(), ThemeConfig.decode("garbage"))
    }
    @Test fun iconRoundTrip() {
        val c = IconConfig(shape = "CIRCLE", scale = 90, dockTop = true, pack = "x.y")
        assertEquals(c, IconConfig.decode(c.encode()))
        assertTrue(IconConfig().isPlain); assertFalse(c.isPlain)
    }
    @Test fun animRoundTripAndClamp() {
        val c = AnimConfig(speedPercent = 150, style = "FADE", haptics = false)
        assertEquals(c, AnimConfig.decode(c.encode()))
        assertEquals(200, AnimConfig.decode(KV.encode(mapOf("speed" to "5000"))).speedPercent)
    }
}

class ContrastTest {
    @Test fun blackOnWhiteIs21() { assertEquals(21.0, Contrast.ratio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01) }
    @Test fun sameColorIs1() { assertEquals(1.0, Contrast.ratio(0xFF336699.toInt(), 0xFF336699.toInt()), 0.001) }
    @Test fun readableOnPicksOppositeTone() {
        assertEquals(0xFFFFFFFF.toInt(), Contrast.readableOn(0xFF000000.toInt()))
        assertEquals(0xFF000000.toInt(), Contrast.readableOn(0xFFFFFFFF.toInt()))
        assertTrue(Contrast.ratio(Contrast.readableOn(0xFF777777.toInt()), 0xFF777777.toInt()) > 4.0)
    }
    @Test fun aaThreshold() { assertTrue(Contrast.ratio(0xFF767676.toInt(), 0xFFFFFFFF.toInt()) >= Contrast.AA_TEXT) }
}
