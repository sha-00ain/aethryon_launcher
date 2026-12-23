package com.aethryon.launcher.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aethryon.launcher.data.settings.ThemeConfig
import com.aethryon.launcher.data.settings.ThemeMode
import java.io.File

/** Design tokens shared by every layout. Nothing outside this file hardcodes home colors or scales. */
data class Tokens(
    val homeText: Color,
    val scrimBrush: Brush,
    val panelAlpha: Float,
    val cardRadius: Dp,
    val labelScale: Float,
    val headerScale: Float,
    val searchScale: Float,
    val blurHome: Boolean
)

val LocalTokens = staticCompositionLocalOf {
    Tokens(Color.White, SolidColor(Color(0x55000000)), 1f, 16.dp, 1f, 1f, 1f, false)
}

private val Violet = Color(0xFFB9A6FF)
private val Ink = Color(0xFF1B1340)

private val AethryonDark = darkColorScheme(
    primary = Violet, onPrimary = Ink, secondary = Color(0xFF7FD6C8),
    background = Color(0xFF12101C), surface = Color(0xFF1A1727), surfaceVariant = Color(0xFF262236),
    onBackground = Color(0xFFEAE6F5), onSurface = Color(0xFFEAE6F5)
)
private val AethryonLight = lightColorScheme(
    primary = Color(0xFF5B46C9), onPrimary = Color.White, secondary = Color(0xFF16877A),
    background = Color(0xFFFBF9FF), surface = Color(0xFFFFFFFF), surfaceVariant = Color(0xFFEFEBFA),
    onBackground = Ink, onSurface = Ink
)

@Composable
fun rememberFontFamily(spec: String): FontFamily? {
    val ctx = LocalContext.current
    return remember(spec) {
        when {
            spec == "sans" -> FontFamily.SansSerif
            spec == "serif" -> FontFamily.Serif
            spec == "mono" -> FontFamily.Monospace
            spec == "cursive" -> FontFamily.Cursive
            spec.startsWith("custom:") -> try {
                val f = File(ctx.filesDir, "fonts/" + spec.removePrefix("custom:"))
                if (f.exists()) FontFamily(Font(f)) else null
            } catch (e: Exception) { null }
            else -> null
        }
    }
}

private fun TextStyle.styled(f: FontFamily?, w: FontWeight?) = copy(fontFamily = f ?: fontFamily, fontWeight = w ?: fontWeight)

private fun Typography.styled(f: FontFamily?, w: FontWeight?) = Typography(
    displayLarge.styled(f, w), displayMedium.styled(f, w), displaySmall.styled(f, w),
    headlineLarge.styled(f, w), headlineMedium.styled(f, w), headlineSmall.styled(f, w),
    titleLarge.styled(f, w), titleMedium.styled(f, w), titleSmall.styled(f, w),
    bodyLarge.styled(f, w), bodyMedium.styled(f, w), bodySmall.styled(f, w),
    labelLarge.styled(f, w), labelMedium.styled(f, w), labelSmall.styled(f, w)
)

@Composable
fun AethryonTheme(mode: ThemeMode, cfg: ThemeConfig, content: @Composable () -> Unit) {
    val system = isSystemInDarkTheme()
    val dark = when (mode) {
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> system
        ThemeMode.CUSTOM -> if (cfg.background != 0L) Color(cfg.background).luminance() < 0.5f else system
    }
    val ctx = LocalContext.current
    var scheme = when {
        cfg.dynamic && mode != ThemeMode.CUSTOM && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> AethryonDark
        else -> AethryonLight
    }
    if (mode == ThemeMode.AMOLED) scheme = scheme.copy(background = Color.Black, surface = Color.Black, surfaceVariant = Color(0xFF121212))
    fun c(v: Long) = Color(v)
    if (cfg.primary != 0L) scheme = scheme.copy(primary = c(cfg.primary), onPrimary = if (c(cfg.primary).luminance() > 0.5f) Color.Black else Color.White)
    if (cfg.secondary != 0L) scheme = scheme.copy(secondary = c(cfg.secondary))
    if (cfg.accent != 0L) scheme = scheme.copy(tertiary = c(cfg.accent))
    if (cfg.background != 0L) scheme = scheme.copy(background = c(cfg.background))
    if (cfg.surface != 0L) scheme = scheme.copy(surface = c(cfg.surface), surfaceVariant = c(cfg.surface).copy(alpha = 1f).let { s0 -> if (s0.luminance() < 0.5f) Color(
        (s0.red + 0.06f).coerceAtMost(1f), (s0.green + 0.06f).coerceAtMost(1f), (s0.blue + 0.06f).coerceAtMost(1f)) else Color(
        (s0.red - 0.05f).coerceAtLeast(0f), (s0.green - 0.05f).coerceAtLeast(0f), (s0.blue - 0.05f).coerceAtLeast(0f)) })
    if (cfg.onSurface != 0L) scheme = scheme.copy(onSurface = c(cfg.onSurface), onBackground = c(cfg.onSurface))

    val family = rememberFontFamily(cfg.font)
    val weight = if (cfg.fontWeight != 400) FontWeight(cfg.fontWeight) else null
    val typography = remember(family, weight) { Typography().styled(family, weight) }
    val r = cfg.cardRadius
    val shapes = Shapes(
        extraSmall = RoundedCornerShape((r / 4).dp), small = RoundedCornerShape((r / 2).dp), medium = RoundedCornerShape(r.dp),
        large = RoundedCornerShape((r * 3 / 2).dp), extraLarge = RoundedCornerShape((r * 2).dp)
    )

    val scrimA = cfg.scrimAlpha / 100f
    val brush: Brush = if (cfg.gradientEnd != 0L) {
        val top = if (cfg.primary != 0L) c(cfg.primary) else Color.Black
        Brush.verticalGradient(listOf(top.copy(alpha = maxOf(scrimA, 0.35f)), c(cfg.gradientEnd).copy(alpha = maxOf(scrimA, 0.55f))))
    } else SolidColor(Color.Black.copy(alpha = scrimA))
    val tokens = Tokens(
        homeText = if (cfg.homeText != 0L) c(cfg.homeText) else Color.White,
        scrimBrush = brush, panelAlpha = cfg.panelAlpha / 100f, cardRadius = cfg.cardRadius.dp,
        labelScale = cfg.labelScale / 100f, headerScale = cfg.headerScale / 100f, searchScale = cfg.searchScale / 100f,
        blurHome = cfg.blur
    )
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalTokens provides tokens,
        LocalDensity provides Density(density.density, density.fontScale * cfg.textScale / 100f)
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
    }
}
