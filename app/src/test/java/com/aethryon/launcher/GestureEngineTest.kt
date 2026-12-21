package com.aethryon.launcher

import com.aethryon.launcher.domain.GestureEngine
import com.aethryon.launcher.domain.GestureType
import com.aethryon.launcher.domain.WidgetStyle
import org.junit.Assert.*
import org.junit.Test

class GestureEngineTest {
    @Test fun everyGestureHasADefault() {
        assertEquals(GestureType.values().size, GestureEngine.resolve(emptyMap()).size)
    }

    @Test fun overridesWin() {
        val r = GestureEngine.resolve(mapOf("TAP" to "OPEN_SEARCH"))
        assertEquals("OPEN_SEARCH", r[GestureType.TAP])
        assertEquals("OPEN_DRAWER", r[GestureType.SWIPE_UP])
    }

    @Test fun encodeDecodeRoundTrip() {
        val m = mapOf("TAP" to "URL:https://a.b/?q=1&x=2", "SWIPE_UP" to "NONE")
        assertEquals(m, GestureEngine.decode(GestureEngine.encode(m)))
        assertTrue(GestureEngine.decode(null).isEmpty())
        assertTrue(GestureEngine.decode("").isEmpty())
    }

    @Test fun detectsSameActionConflict() {
        val r = GestureEngine.resolve(mapOf("TAP" to "OPEN_DRAWER"))
        assertTrue(GestureEngine.conflicts(r).any { it.contains("Same action") })
    }

    @Test fun detectsTapDoubleTapConflict() {
        val r = GestureEngine.resolve(mapOf("TAP" to "OPEN_SEARCH", "DOUBLE_TAP" to "OPEN_SETTINGS"))
        assertTrue(GestureEngine.conflicts(r).any { it.contains("double-tap") })
    }

    @Test fun defaultsHaveNoSameActionConflict() {
        assertTrue(GestureEngine.conflicts(GestureEngine.defaults).none { it.contains("Same action") })
    }

    @Test fun partsSplitOnFirstColonOnly() {
        assertEquals("URL" to "https://x.y", GestureEngine.parts("URL:https://x.y"))
        assertEquals("OPEN_DRAWER" to "", GestureEngine.parts("OPEN_DRAWER"))
    }
}

class WidgetStyleTest {
    @Test fun roundTrip() {
        val s = WidgetStyle(8, 0x66000000L, 16, true)
        assertEquals(s, WidgetStyle.parse(s.encode()))
    }

    @Test fun garbageFallsBackToDefaults() {
        assertEquals(WidgetStyle(), WidgetStyle.parse("???"))
        assertEquals(WidgetStyle(), WidgetStyle.parse(null))
    }

    @Test fun valuesAreClamped() {
        assertEquals(32, WidgetStyle.parse("pad=999").padDp)
    }
}
