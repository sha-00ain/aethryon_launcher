package com.aethryon.launcher

import com.aethryon.launcher.domain.Matching
import org.junit.Assert.*
import org.junit.Test

class MatchingTest {
    @Test fun prefixBeatsSubstring() { assertTrue(Matching.score("cam", "Camera") > Matching.score("cam", "Scam alert")) }
    @Test fun exactIsBest() { assertEquals(100.0, Matching.score("maps", "Maps"), 0.0) }
    @Test fun wordPrefix() { assertTrue(Matching.score("store", "Play Store") >= 80.0) }
    @Test fun subsequence() { assertTrue(Matching.score("gml", "Gmail") > 0) }
    @Test fun typoTolerance() { assertTrue(Matching.score("chorme", "Chrome") > 0) }
    @Test fun unrelatedIsZero() { assertEquals(0.0, Matching.score("xyz", "Camera"), 0.0) }
    @Test fun levenshtein() { assertEquals(1, Matching.levenshtein("kitten", "kittan")) }
}
