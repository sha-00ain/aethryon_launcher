package com.aethryon.launcher.domain

import kotlin.math.pow

/** WCAG 2.x contrast helpers on packed ARGB ints (alpha ignored). */
object Contrast {
    private fun channel(c: Int): Double {
        val v = c / 255.0
        return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    fun luminance(argb: Int): Double {
        val r = (argb shr 16) and 0xFF; val g = (argb shr 8) and 0xFF; val b = argb and 0xFF
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    fun ratio(a: Int, b: Int): Double {
        val la = luminance(a); val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    const val AA_TEXT = 4.5

    /** Black or white, whichever reads better on [background]. */
    fun readableOn(background: Int): Int = if (ratio(0xFF000000.toInt(), background) >= ratio(0xFFFFFFFF.toInt(), background)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
}
