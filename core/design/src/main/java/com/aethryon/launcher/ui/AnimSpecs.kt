package com.aethryon.launcher.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.staticCompositionLocalOf
import com.aethryon.launcher.data.settings.AnimConfig

/** Central animation specs. Every animated surface asks this class, so speed/style/reduced-motion apply everywhere. */
class AnimSpecs(val cfg: AnimConfig, val systemScale: Float) {
    val reduced: Boolean get() = cfg.reduced || (cfg.followSystem && systemScale == 0f)
    val enabled: Boolean get() = cfg.enabled && !reduced

    private fun ms(base: Int): Int {
        val sys = if (cfg.followSystem && systemScale > 0f) systemScale else 1f
        return (base * sys / (cfg.speedPercent / 100f)).toInt().coerceAtLeast(1)
    }

    fun easing(): Easing = when (cfg.easing) {
        "LINEAR" -> LinearEasing
        "DECELERATE" -> LinearOutSlowInEasing
        "ACCELERATE" -> FastOutLinearInEasing
        else -> FastOutSlowInEasing
    }

    fun <T> spec(base: Int = 300): FiniteAnimationSpec<T> = if (!enabled) snap() else tween(ms(base), easing = easing())

    fun enter(): EnterTransition = when {
        !enabled -> EnterTransition.None
        cfg.style == "FADE" -> fadeIn(spec(250))
        cfg.style == "SCALE" -> scaleIn(spec(280), initialScale = 0.9f) + fadeIn(spec(280))
        else -> slideInVertically(spec(300)) { it / 3 } + fadeIn(spec(300))
    }

    fun exit(): ExitTransition = when {
        !enabled -> ExitTransition.None
        cfg.style == "FADE" -> fadeOut(spec(200))
        cfg.style == "SCALE" -> scaleOut(spec(220), targetScale = 0.9f) + fadeOut(spec(220))
        else -> slideOutVertically(spec(250)) { it / 3 } + fadeOut(spec(250))
    }
}

val LocalAnim = staticCompositionLocalOf { AnimSpecs(AnimConfig(), 1f) }
