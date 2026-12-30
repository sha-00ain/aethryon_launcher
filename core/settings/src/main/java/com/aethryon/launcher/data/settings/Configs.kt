package com.aethryon.launcher.data.settings

import com.aethryon.launcher.domain.KV

/** Colors are ARGB longs; 0 means "automatic / from the base scheme". */
data class ThemeConfig(
    val primary: Long = 0L, val secondary: Long = 0L, val accent: Long = 0L,
    val background: Long = 0L, val surface: Long = 0L, val onSurface: Long = 0L,
    val homeText: Long = 0L, val gradientEnd: Long = 0L,
    val dynamic: Boolean = true,
    val scrimAlpha: Int = 33, val panelAlpha: Int = 100, val blur: Boolean = false,
    val cardRadius: Int = 16,
    val font: String = "default", val fontWeight: Int = 400,
    val textScale: Int = 100, val labelScale: Int = 100, val headerScale: Int = 100, val searchScale: Int = 100
) {
    fun encode(): String = KV.encode(linkedMapOf(
        "primary" to primary.toString(), "secondary" to secondary.toString(), "accent" to accent.toString(),
        "background" to background.toString(), "surface" to surface.toString(), "onSurface" to onSurface.toString(),
        "homeText" to homeText.toString(), "gradientEnd" to gradientEnd.toString(), "dynamic" to dynamic.toString(),
        "scrimAlpha" to scrimAlpha.toString(), "panelAlpha" to panelAlpha.toString(), "blur" to blur.toString(),
        "cardRadius" to cardRadius.toString(), "font" to font, "fontWeight" to fontWeight.toString(),
        "textScale" to textScale.toString(), "labelScale" to labelScale.toString(),
        "headerScale" to headerScale.toString(), "searchScale" to searchScale.toString()
    ))

    companion object {
        fun decode(s: String?): ThemeConfig {
            val m = KV.decode(s); val d = ThemeConfig()
            fun l(k: String, def: Long) = m[k]?.toLongOrNull() ?: def
            fun i(k: String, def: Int, r: IntRange) = (m[k]?.toIntOrNull() ?: def).coerceIn(r)
            return ThemeConfig(
                l("primary", d.primary), l("secondary", d.secondary), l("accent", d.accent),
                l("background", d.background), l("surface", d.surface), l("onSurface", d.onSurface),
                l("homeText", d.homeText), l("gradientEnd", d.gradientEnd), m["dynamic"]?.toBooleanStrictOrNull() ?: d.dynamic,
                i("scrimAlpha", d.scrimAlpha, 0..90), i("panelAlpha", d.panelAlpha, 40..100), m["blur"]?.toBooleanStrictOrNull() ?: d.blur,
                i("cardRadius", d.cardRadius, 0..40), m["font"] ?: d.font, i("fontWeight", d.fontWeight, 300..800),
                i("textScale", d.textScale, 80..140), i("labelScale", d.labelScale, 70..150),
                i("headerScale", d.headerScale, 70..150), i("searchScale", d.searchScale, 70..150)
            )
        }
    }
}

data class IconConfig(
    val shape: String = "DEFAULT",       // DEFAULT, CIRCLE, SQUIRCLE, ROUNDED, TEARDROP, SQUARE
    val scale: Int = 100, val padding: Int = 0,
    val bg: Long = 0L,                   // 0 = none
    val legacyWrap: Boolean = true,
    val pack: String = "",
    val packFallbackBack: Boolean = false,
    val labelBold: Boolean = false, val labelCaps: Boolean = false,
    val folderShape: String = "ROUNDED", val folderBg: Long = 0xFFFFFFFFL, val folderAlpha: Int = 27, val folderPreview: String = "GRID",
    val dockBg: Long = 0xFFFFFFFFL, val dockAlpha: Int = 20, val dockPadding: Int = 12,
    val dockIconDp: Int = 0, val dockTop: Boolean = false
) {
    fun encode(): String = KV.encode(linkedMapOf(
        "shape" to shape, "scale" to scale.toString(), "padding" to padding.toString(), "bg" to bg.toString(),
        "legacyWrap" to legacyWrap.toString(), "pack" to pack, "packFallbackBack" to packFallbackBack.toString(),
        "labelBold" to labelBold.toString(), "labelCaps" to labelCaps.toString(),
        "folderShape" to folderShape, "folderBg" to folderBg.toString(), "folderAlpha" to folderAlpha.toString(), "folderPreview" to folderPreview,
        "dockBg" to dockBg.toString(), "dockAlpha" to dockAlpha.toString(), "dockPadding" to dockPadding.toString(),
        "dockIconDp" to dockIconDp.toString(), "dockTop" to dockTop.toString()
    ))

    /** True when icons can be taken straight from the system without any processing. */
    val isPlain get() = shape == "DEFAULT" && scale == 100 && padding == 0 && bg == 0L && pack.isEmpty()

    companion object {
        fun decode(s: String?): IconConfig {
            val m = KV.decode(s); val d = IconConfig()
            fun b(k: String, def: Boolean) = m[k]?.toBooleanStrictOrNull() ?: def
            fun i(k: String, def: Int, r: IntRange) = (m[k]?.toIntOrNull() ?: def).coerceIn(r)
            return IconConfig(
                m["shape"] ?: d.shape, i("scale", d.scale, 60..130), i("padding", d.padding, 0..30),
                m["bg"]?.toLongOrNull() ?: d.bg, b("legacyWrap", d.legacyWrap), m["pack"] ?: d.pack, b("packFallbackBack", d.packFallbackBack),
                b("labelBold", d.labelBold), b("labelCaps", d.labelCaps),
                m["folderShape"] ?: d.folderShape, m["folderBg"]?.toLongOrNull() ?: d.folderBg, i("folderAlpha", d.folderAlpha, 0..100), m["folderPreview"] ?: d.folderPreview,
                m["dockBg"]?.toLongOrNull() ?: d.dockBg, i("dockAlpha", d.dockAlpha, 0..100), i("dockPadding", d.dockPadding, 0..48),
                i("dockIconDp", d.dockIconDp, 0..96), b("dockTop", d.dockTop)
            )
        }
    }
}

data class AnimConfig(
    val enabled: Boolean = true, val speedPercent: Int = 100,
    val style: String = "SLIDE",         // SLIDE, FADE, SCALE
    val easing: String = "STANDARD",     // STANDARD, LINEAR, DECELERATE, ACCELERATE
    val reduced: Boolean = false, val followSystem: Boolean = true, val haptics: Boolean = true
) {
    fun encode(): String = KV.encode(linkedMapOf(
        "enabled" to enabled.toString(), "speed" to speedPercent.toString(), "style" to style, "easing" to easing,
        "reduced" to reduced.toString(), "followSystem" to followSystem.toString(), "haptics" to haptics.toString()
    ))

    companion object {
        fun decode(s: String?): AnimConfig {
            val m = KV.decode(s); val d = AnimConfig()
            fun b(k: String, def: Boolean) = m[k]?.toBooleanStrictOrNull() ?: def
            return AnimConfig(b("enabled", d.enabled), (m["speed"]?.toIntOrNull() ?: d.speedPercent).coerceIn(50..200),
                m["style"] ?: d.style, m["easing"] ?: d.easing, b("reduced", d.reduced), b("followSystem", d.followSystem), b("haptics", d.haptics))
        }
    }
}

object ThemePresets {
    val all: List<Pair<String, ThemeConfig>> = listOf(
        "Aethryon" to ThemeConfig(),
        "Ocean" to ThemeConfig(primary = 0xFF4FC3F7L, secondary = 0xFF80DEEAL, accent = 0xFFFFD54FL, background = 0xFF08202BL, surface = 0xFF0E2E3DL, onSurface = 0xFFE3F4FBL, dynamic = false),
        "Forest" to ThemeConfig(primary = 0xFF81C784L, secondary = 0xFFA5D6A7L, accent = 0xFFFFB74DL, background = 0xFF0F1B12L, surface = 0xFF172A1BL, onSurface = 0xFFE6F2E7L, dynamic = false),
        "Sunset" to ThemeConfig(primary = 0xFFFF8A65L, secondary = 0xFFFFB74DL, accent = 0xFFBA68C8L, background = 0xFF1F1214L, surface = 0xFF2C1A1DL, onSurface = 0xFFFBE9E7L, gradientEnd = 0xFF4A148CL, dynamic = false),
        "Rose" to ThemeConfig(primary = 0xFFD81B60L, secondary = 0xFFF48FB1L, accent = 0xFF7E57C2L, background = 0xFFFFF5F8L, surface = 0xFFFFFFFFL, onSurface = 0xFF3B0A1EL, dynamic = false),
        "Mono" to ThemeConfig(primary = 0xFFEEEEEEL, secondary = 0xFFBDBDBDL, accent = 0xFF9E9E9EL, background = 0xFF000000L, surface = 0xFF111111L, onSurface = 0xFFFFFFFFL, dynamic = false)
    )
}
