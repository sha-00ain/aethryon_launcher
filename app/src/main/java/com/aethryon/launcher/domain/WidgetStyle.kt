package com.aethryon.launcher.domain

/** Per-widget appearance, stored in HomeItemEntity.extra as "pad=8;bg=0;radius=16;hidden=0". */
data class WidgetStyle(val padDp: Int = 0, val bg: Long = 0L, val radiusDp: Int = 0, val hidden: Boolean = false) {
    fun encode() = "pad=$padDp;bg=$bg;radius=$radiusDp;hidden=${if (hidden) 1 else 0}"

    companion object {
        fun parse(s: String?): WidgetStyle {
            if (s.isNullOrBlank()) return WidgetStyle()
            val m = s.split(';').mapNotNull { p -> p.split('=').takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
            return WidgetStyle(
                padDp = m["pad"]?.toIntOrNull()?.coerceIn(0, 32) ?: 0,
                bg = m["bg"]?.toLongOrNull() ?: 0L,
                radiusDp = m["radius"]?.toIntOrNull()?.coerceIn(0, 48) ?: 0,
                hidden = m["hidden"] == "1"
            )
        }
    }
}
