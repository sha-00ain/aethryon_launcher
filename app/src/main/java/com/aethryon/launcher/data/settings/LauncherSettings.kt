package com.aethryon.launcher.data.settings

enum class LayoutMode(val title: String, val description: String) {
    MINIMAL("Minimal", "Vertical list with favorites, clock and fast alphabet scroller."),
    CLASSIC("Classic", "Customizable pages, grid, dock and folders."),
    SMART("Smart", "Apps grouped automatically into categories."),
    HYBRID("Hybrid", "Favorites and clock on top, classic grid below.")
}

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

enum class DrawerMode(val title: String) {
    GRID("Grid"), LIST("List"), ALPHABETICAL("A–Z"), CATEGORY("Categories"),
    RECENT("Recent"), FREQUENT("Frequent"), FAVORITES("Favorites")
}

data class LauncherSettings(
    val onboardingDone: Boolean = false,
    val layout: LayoutMode = LayoutMode.CLASSIC,
    val previousLayout: LayoutMode? = null,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    // Classic / Hybrid
    val rows: Int = 5,
    val cols: Int = 4,
    val pageCount: Int = 2,
    val iconSizeDp: Int = 56,
    val showLabels: Boolean = true,
    val labelSizeSp: Int = 12,
    val cellPaddingDp: Int = 4,
    val screenPaddingDp: Int = 8,
    val locked: Boolean = false,
    // Minimal
    val minimalFontSp: Int = 26,
    val minimalShowIcons: Boolean = false,
    val minimalIconDp: Int = 36,
    val minimalSpacingDp: Int = 10,
    val minimalShowClock: Boolean = true,
    val minimalShowDate: Boolean = true,
    val minimal24h: Boolean = true,
    // Smart
    val smartColumns: Int = 4,
    // Drawer / categories
    val drawerMode: DrawerMode = DrawerMode.ALPHABETICAL,
    val drawerColumns: Int = 4,
    val autoCategorize: Boolean = true,
    // Search
    val keyboardAutoOpen: Boolean = true,
    val webProviderName: String = "DuckDuckGo",
    val webProviderUrl: String = "https://duckduckgo.com/?q=%s",
    val searchApps: Boolean = true,
    val searchContacts: Boolean = true,
    val searchSettings: Boolean = true,
    val searchCalculator: Boolean = true,
    val searchWeb: Boolean = true,
    val searchHistory: Boolean = true
)
