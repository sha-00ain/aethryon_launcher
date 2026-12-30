package com.aethryon.launcher.data.settings

enum class LayoutMode(val title: String, val description: String) {
    MINIMAL("Minimal", "Vertical list with favorites, clock and fast alphabet scroller."),
    CLASSIC("Classic", "Customizable pages, grid, dock and folders."),
    SMART("Smart", "Apps grouped automatically into categories."),
    HYBRID("Hybrid", "Favorites and clock on top, classic grid below.")
}

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED, CUSTOM }

enum class DrawerMode(val title: String) {
    GRID("Grid"), LIST("List"), ALPHABETICAL("A–Z"), CATEGORY("Categories"), TABS("Tabs"),
    RECENT("Recent"), FREQUENT("Frequent"), FAVORITES("Favorites")
}

enum class DrawerSort(val title: String) { ALPHA("A–Z"), ALPHA_DESC("Z–A"), NEWEST("Newest"), CUSTOM("Custom") }

enum class NotifMode(val title: String) { OFF("Off"), DOT("Dot"), COUNT("Count") }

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
    val searchHistory: Boolean = true,
    val searchShortcuts: Boolean = true,
    val searchFiles: Boolean = false,
    val providerOrder: String = "APP,CONTACT,SHORTCUT,SETTING,FILE,HISTORY,WEB",
    val searchGroup: Boolean = true,
    val searchMaxPerGroup: Int = 6,
    val searchIconDp: Int = 40,
    val searchSquare: Boolean = false,
    val searchFilters: Boolean = true,
    // Drawer
    val drawerSort: DrawerSort = DrawerSort.ALPHA,
    // Gestures
    val gestures: Map<String, String> = emptyMap(),
    val gestureThresholdDp: Int = 56,
    val pinchPercent: Int = 20,
    val gestureAnimations: Boolean = true,
    // Widgets
    val showWidgetsOnHome: Boolean = true,
    val panelSections: Int = 1,
    // Notifications
    val notifMode: NotifMode = NotifMode.DOT,
    val notifPreviews: Boolean = true,
    val notifDisabledApps: Set<String> = emptySet(),
    // Quick panel
    val quickFavorites: Boolean = true,
    val quickFrequent: Boolean = true,
    val quickRecent: Boolean = true,
    val quickShortcuts: Boolean = true,
    val quickActions: Boolean = true,
    val quickDeviceSettings: Boolean = true,
    val quickNotifications: Boolean = true,
    val appearance: ThemeConfig = ThemeConfig(),
    val icons: IconConfig = IconConfig(),
    val anim: AnimConfig = AnimConfig(),
    val smartRecommendations: Boolean = true,
    val smartLearning: Boolean = true,
    val smartExcluded: Set<String> = emptySet(),
    val smartCount: Int = 5,
    val smartInSearch: Boolean = true,
    val smartOnHome: Boolean = true,
    val smartInQuick: Boolean = true,
    val smartCategorySort: Boolean = false,
    val smartAdaptiveFavorites: Boolean = false,
    val smartImportAt: Long = 0L,
    val weatherEnabled: Boolean = false,
    val weatherCity: String = "",
    val weatherLat: String = "",
    val weatherLon: String = "",
    val weatherFahrenheit: Boolean = false,
    val weatherCache: String = "",
    val weatherTime: Long = 0L,
    val calendarEnabled: Boolean = false,
    val calendarApp: String = "",
    val notesApp: String = "",
    val clockSizeSp: Int = 56,
    val dateFormat: String = "EEEE, d MMMM",
    val infoStrip: Boolean = true,
    val dashboardCards: String = "CLOCK,WEATHER,AGENDA,BATTERY,SUGGESTED,NOTES,CONTACTS,USAGE,CALC,ACTIONS",
    val activeProfileId: Long = 0L,
    val profileCategories: Set<String> = emptySet(),
    val protectSettings: Boolean = false,
    val protectBackup: Boolean = false,
    val protectHidden: Boolean = false,
    val experimentalBlur: Boolean = false,
    val searchPill: Boolean = true,
    val pillStyle: String = "PILL",
    val pillTop: Boolean = false,
    val atAGlance: Boolean = true,
    val pageEffect: String = "DEFAULT",
    val infiniteScroll: Boolean = false,
    val drawerSuggestions: Boolean = true,
    val coverFolders: Boolean = false,
    val dockSlots: Int = 5,
    val labelLines: Int = 1,
    val indicatorStyle: String = "DOTS",
    val badgePos: String = "TOP_END",
    val badgeSize: Int = 10,
    val badgeColor: Long = 0xFFE5484DL,
    val nightSchedule: Boolean = false,
    val nightStartH: Int = 21,
    val nightEndH: Int = 7,
    val pillMic: Boolean = true
)
