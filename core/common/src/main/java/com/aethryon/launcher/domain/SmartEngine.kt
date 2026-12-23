package com.aethryon.launcher.domain

import kotlin.math.exp

/** Local, explainable recommendation scoring. No network, no randomness. */
object SmartEngine {
    const val SLOTS = 48   // 24 hours x (weekday, weekend)

    fun slot(hour: Int, weekend: Boolean) = (if (weekend) 24 else 0) + hour.coerceIn(0, 23)

    /** Counts in the target hour plus half-weight neighbours (same day type). */
    fun smoothedSlot(buckets: IntArray, hour: Int, weekend: Boolean): Double {
        val base = if (weekend) 24 else 0
        fun at(h: Int) = buckets.getOrElse(base + Math.floorMod(h, 24)) { 0 }.toDouble()
        return at(hour) + 0.5 * at(hour - 1) + 0.5 * at(hour + 1)
    }

    fun score(slotWeight: Double, slotTotal: Double, count: Int, maxCount: Int, lastLaunch: Long, now: Long): Double {
        val timeShare = if (slotTotal > 0) slotWeight / slotTotal else 0.0
        val freq = if (maxCount > 0) count.toDouble() / maxCount else 0.0
        val hours = ((now - lastLaunch).coerceAtLeast(0)) / 3_600_000.0
        val recency = if (lastLaunch > 0) exp(-hours / 72.0) else 0.0
        return 0.5 * timeShare + 0.3 * freq + 0.2 * recency
    }

    data class Stat(val count: Int, val lastLaunch: Long)

    fun recommend(
        keys: List<String>, stats: Map<String, Stat>, buckets: Map<String, IntArray>,
        now: Long, hour: Int, weekend: Boolean, k: Int, excluded: Set<String>
    ): List<String> {
        val maxCount = stats.values.maxOfOrNull { it.count } ?: 0
        val smoothed = keys.associateWith { key -> buckets[key]?.let { smoothedSlot(it, hour, weekend) } ?: 0.0 }
        val total = smoothed.values.sum()
        return keys.filter { it !in excluded && stats.containsKey(it) }
            .map { key ->
                val st = stats.getValue(key)
                key to score(smoothed.getValue(key), total, st.count, maxCount, st.lastLaunch, now)
            }
            .filter { it.second > 0.0 }
            .sortedWith(compareByDescending<Pair<String, Double>> { it.second }.thenBy { it.first })
            .take(k).map { it.first }
    }
}
