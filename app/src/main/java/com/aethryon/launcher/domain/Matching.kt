package com.aethryon.launcher.domain

/** Fuzzy matcher: exact > prefix > word-prefix > substring > subsequence > typo-tolerant. */
object Matching {

    fun score(query: String, target: String): Double {
        val q = query.trim().lowercase()
        val t = target.lowercase()
        if (q.isEmpty() || t.isEmpty()) return 0.0
        if (t == q) return 100.0
        if (t.startsWith(q)) return 90.0 - (t.length - q.length) * 0.1
        val words = t.split(' ', '-', '_', '.', '/')
        if (words.any { it.startsWith(q) }) return 80.0
        if (t.contains(q)) return 70.0
        if (q.length >= 2 && isSubsequence(q, t)) return 40.0 + 20.0 * q.length / t.length
        if (q.length >= 3) {
            val maxDist = if (q.length >= 6) 2 else 1
            var best = Int.MAX_VALUE
            for (w in words + listOf(t.take(q.length), t.take(q.length + 1))) {
                if (w.isEmpty()) continue
                val d = levenshtein(q, w.take(q.length + 1))
                if (d < best) best = d
            }
            if (best <= maxDist) return 45.0 - best * 10.0
        }
        return 0.0
    }

    fun isSubsequence(q: String, t: String): Boolean {
        var i = 0
        for (c in t) if (i < q.length && q[i] == c) i++
        return i == q.length
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            val tmp = prev; prev = cur; cur = tmp
        }
        return prev[b.length]
    }
}
