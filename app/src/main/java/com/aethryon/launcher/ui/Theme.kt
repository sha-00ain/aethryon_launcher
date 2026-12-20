package com.aethryon.launcher.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.aethryon.launcher.data.settings.ThemeMode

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
fun AethryonTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val ctx = LocalContext.current
    var scheme = when {
        Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> AethryonDark
        else -> AethryonLight
    }
    if (mode == ThemeMode.AMOLED) scheme = scheme.copy(background = Color.Black, surface = Color.Black, surfaceVariant = Color(0xFF121212))
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
