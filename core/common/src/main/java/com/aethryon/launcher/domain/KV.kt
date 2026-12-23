package com.aethryon.launcher.domain

/** Tiny key/value text codec used for configs, themes, profiles. Values may contain newlines and '='. */
object KV {
    fun encode(m: Map<String, String>): String = m.entries.joinToString("\n") { esc(it.key) + "=" + esc(it.value) }

    fun decode(s: String?): Map<String, String> {
        if (s.isNullOrEmpty()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (line in s.split("\n")) {
            val i = line.indexOf('=')
            if (i > 0) out[unesc(line.substring(0, i))] = unesc(line.substring(i + 1))
        }
        return out
    }

    private fun esc(x: String) = x.replace("\\", "\\\\").replace("\n", "\\n").replace("=", "\\e")

    private fun unesc(x: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < x.length) {
            val c = x[i]
            if (c == '\\' && i + 1 < x.length) {
                when (x[i + 1]) { 'n' -> sb.append('\n'); 'e' -> sb.append('='); else -> sb.append(x[i + 1]) }
                i += 2
            } else { sb.append(c); i++ }
        }
        return sb.toString()
    }
}
