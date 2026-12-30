package com.aethryon.launcher.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aethryon_settings")

object Keys {
    val onboardingDone = booleanPreferencesKey("onboarding_done")
    val layout = stringPreferencesKey("layout")
    val previousLayout = stringPreferencesKey("previous_layout")
    val theme = stringPreferencesKey("theme")
    val rows = intPreferencesKey("rows")
    val cols = intPreferencesKey("cols")
    val pageCount = intPreferencesKey("page_count")
    val iconSizeDp = intPreferencesKey("icon_size")
    val showLabels = booleanPreferencesKey("show_labels")
    val labelSizeSp = intPreferencesKey("label_size")
    val cellPaddingDp = intPreferencesKey("cell_padding")
    val screenPaddingDp = intPreferencesKey("screen_padding")
    val locked = booleanPreferencesKey("locked")
    val minimalFontSp = intPreferencesKey("min_font")
    val minimalShowIcons = booleanPreferencesKey("min_icons")
    val minimalIconDp = intPreferencesKey("min_icon_dp")
    val minimalSpacingDp = intPreferencesKey("min_spacing")
    val minimalShowClock = booleanPreferencesKey("min_clock")
    val minimalShowDate = booleanPreferencesKey("min_date")
    val minimal24h = booleanPreferencesKey("min_24h")
    val smartColumns = intPreferencesKey("smart_cols")
    val drawerMode = stringPreferencesKey("drawer_mode")
    val drawerColumns = intPreferencesKey("drawer_cols")
    val autoCategorize = booleanPreferencesKey("auto_categorize")
    val keyboardAutoOpen = booleanPreferencesKey("kb_auto_open")
    val webProviderName = stringPreferencesKey("web_name")
    val webProviderUrl = stringPreferencesKey("web_url")
    val searchApps = booleanPreferencesKey("s_apps")
    val searchContacts = booleanPreferencesKey("s_contacts")
    val searchSettings = booleanPreferencesKey("s_settings")
    val searchCalculator = booleanPreferencesKey("s_calc")
    val searchWeb = booleanPreferencesKey("s_web")
    val searchHistory = booleanPreferencesKey("s_history")
    val searchShortcuts = booleanPreferencesKey("s_shortcuts")
    val searchFiles = booleanPreferencesKey("s_files")
    val providerOrder = stringPreferencesKey("provider_order")
    val searchGroup = booleanPreferencesKey("s_group")
    val searchMaxPerGroup = intPreferencesKey("s_max")
    val searchIconDp = intPreferencesKey("s_icon")
    val searchSquare = booleanPreferencesKey("s_square")
    val searchFilters = booleanPreferencesKey("s_filters")
    val drawerSort = stringPreferencesKey("drawer_sort")
    val gestures = stringPreferencesKey("gestures")
    val gestureThresholdDp = intPreferencesKey("g_threshold")
    val pinchPercent = intPreferencesKey("g_pinch")
    val gestureAnimations = booleanPreferencesKey("g_anim")
    val showWidgetsOnHome = booleanPreferencesKey("w_home")
    val panelSections = intPreferencesKey("w_sections")
    val notifMode = stringPreferencesKey("n_mode")
    val notifPreviews = booleanPreferencesKey("n_previews")
    val notifDisabledApps = stringSetPreferencesKey("n_disabled")
    val quickFavorites = booleanPreferencesKey("q_fav")
    val quickFrequent = booleanPreferencesKey("q_freq")
    val quickRecent = booleanPreferencesKey("q_recent")
    val quickShortcuts = booleanPreferencesKey("q_shortcuts")
    val quickActions = booleanPreferencesKey("q_actions")
    val quickDeviceSettings = booleanPreferencesKey("q_device")
    val quickNotifications = booleanPreferencesKey("q_notif")
    val appearance = stringPreferencesKey("appearance")
    val icons = stringPreferencesKey("icon_cfg")
    val anim = stringPreferencesKey("anim_cfg")
    val smartRecommendations = booleanPreferencesKey("sm_rec")
    val smartLearning = booleanPreferencesKey("sm_learn")
    val smartExcluded = stringSetPreferencesKey("sm_excl")
    val smartCount = intPreferencesKey("sm_count")
    val smartInSearch = booleanPreferencesKey("sm_search")
    val smartOnHome = booleanPreferencesKey("sm_home")
    val smartInQuick = booleanPreferencesKey("sm_quick")
    val smartCategorySort = booleanPreferencesKey("sm_catsort")
    val smartAdaptiveFavorites = booleanPreferencesKey("sm_adapt")
    val smartImportAt = longPreferencesKey("sm_import_at")
    val weatherEnabled = booleanPreferencesKey("wx_on")
    val weatherCity = stringPreferencesKey("wx_city")
    val weatherLat = stringPreferencesKey("wx_lat")
    val weatherLon = stringPreferencesKey("wx_lon")
    val weatherFahrenheit = booleanPreferencesKey("wx_f")
    val weatherCache = stringPreferencesKey("wx_cache")
    val weatherTime = longPreferencesKey("wx_time")
    val calendarEnabled = booleanPreferencesKey("cal_on")
    val calendarApp = stringPreferencesKey("cal_app")
    val notesApp = stringPreferencesKey("notes_app")
    val clockSizeSp = intPreferencesKey("clock_sp")
    val dateFormat = stringPreferencesKey("date_fmt")
    val infoStrip = booleanPreferencesKey("info_strip")
    val dashboardCards = stringPreferencesKey("dash_cards")
    val activeProfileId = longPreferencesKey("profile_id")
    val profileCategories = stringSetPreferencesKey("p_cats")
    val protectSettings = booleanPreferencesKey("p_settings")
    val protectBackup = booleanPreferencesKey("p_backup")
    val protectHidden = booleanPreferencesKey("p_hidden")
    val experimentalBlur = booleanPreferencesKey("x_blur")
    val searchPill = booleanPreferencesKey("h_pill")
    val pillStyle = stringPreferencesKey("h_pill_style")
    val pillTop = booleanPreferencesKey("h_pill_top")
    val atAGlance = booleanPreferencesKey("h_glance")
    val pageEffect = stringPreferencesKey("h_effect")
    val infiniteScroll = booleanPreferencesKey("h_loop")
    val drawerSuggestions = booleanPreferencesKey("d_suggest")
    val coverFolders = booleanPreferencesKey("h_cover")
    val dockSlots = intPreferencesKey("h_dock_slots")
    val labelLines = intPreferencesKey("h_label_lines")
    val indicatorStyle = stringPreferencesKey("h_indicator")
    val badgePos = stringPreferencesKey("n_badge_pos")
    val badgeSize = intPreferencesKey("n_badge_size")
    val badgeColor = longPreferencesKey("n_badge_color")
    val nightSchedule = booleanPreferencesKey("t_night")
    val nightStartH = intPreferencesKey("t_night_start")
    val nightEndH = intPreferencesKey("t_night_end")
    val pillMic = booleanPreferencesKey("h_pill_mic")
}

private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, default: E): E =
    this[key]?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: default

@Singleton
class SettingsStore @Inject constructor(@ApplicationContext private val context: Context) {

    val settings: Flow<LauncherSettings> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            val d = LauncherSettings()
            LauncherSettings(
                onboardingDone = p[Keys.onboardingDone] ?: d.onboardingDone,
                layout = p.enumOr(Keys.layout, d.layout),
                previousLayout = p[Keys.previousLayout]?.let { v -> LayoutMode.values().firstOrNull { it.name == v } },
                theme = p.enumOr(Keys.theme, d.theme),
                rows = p[Keys.rows] ?: d.rows,
                cols = p[Keys.cols] ?: d.cols,
                pageCount = p[Keys.pageCount] ?: d.pageCount,
                iconSizeDp = p[Keys.iconSizeDp] ?: d.iconSizeDp,
                showLabels = p[Keys.showLabels] ?: d.showLabels,
                labelSizeSp = p[Keys.labelSizeSp] ?: d.labelSizeSp,
                cellPaddingDp = p[Keys.cellPaddingDp] ?: d.cellPaddingDp,
                screenPaddingDp = p[Keys.screenPaddingDp] ?: d.screenPaddingDp,
                locked = p[Keys.locked] ?: d.locked,
                minimalFontSp = p[Keys.minimalFontSp] ?: d.minimalFontSp,
                minimalShowIcons = p[Keys.minimalShowIcons] ?: d.minimalShowIcons,
                minimalIconDp = p[Keys.minimalIconDp] ?: d.minimalIconDp,
                minimalSpacingDp = p[Keys.minimalSpacingDp] ?: d.minimalSpacingDp,
                minimalShowClock = p[Keys.minimalShowClock] ?: d.minimalShowClock,
                minimalShowDate = p[Keys.minimalShowDate] ?: d.minimalShowDate,
                minimal24h = p[Keys.minimal24h] ?: d.minimal24h,
                smartColumns = p[Keys.smartColumns] ?: d.smartColumns,
                drawerMode = p.enumOr(Keys.drawerMode, d.drawerMode),
                drawerColumns = p[Keys.drawerColumns] ?: d.drawerColumns,
                autoCategorize = p[Keys.autoCategorize] ?: d.autoCategorize,
                keyboardAutoOpen = p[Keys.keyboardAutoOpen] ?: d.keyboardAutoOpen,
                webProviderName = p[Keys.webProviderName] ?: d.webProviderName,
                webProviderUrl = p[Keys.webProviderUrl] ?: d.webProviderUrl,
                searchApps = p[Keys.searchApps] ?: d.searchApps,
                searchContacts = p[Keys.searchContacts] ?: d.searchContacts,
                searchSettings = p[Keys.searchSettings] ?: d.searchSettings,
                searchCalculator = p[Keys.searchCalculator] ?: d.searchCalculator,
                searchWeb = p[Keys.searchWeb] ?: d.searchWeb,
                searchHistory = p[Keys.searchHistory] ?: d.searchHistory,
                searchShortcuts = p[Keys.searchShortcuts] ?: d.searchShortcuts,
                searchFiles = p[Keys.searchFiles] ?: d.searchFiles,
                providerOrder = p[Keys.providerOrder] ?: d.providerOrder,
                searchGroup = p[Keys.searchGroup] ?: d.searchGroup,
                searchMaxPerGroup = p[Keys.searchMaxPerGroup] ?: d.searchMaxPerGroup,
                searchIconDp = p[Keys.searchIconDp] ?: d.searchIconDp,
                searchSquare = p[Keys.searchSquare] ?: d.searchSquare,
                searchFilters = p[Keys.searchFilters] ?: d.searchFilters,
                drawerSort = p.enumOr(Keys.drawerSort, d.drawerSort),
                gestures = com.aethryon.launcher.domain.GestureEngine.decode(p[Keys.gestures]),
                gestureThresholdDp = p[Keys.gestureThresholdDp] ?: d.gestureThresholdDp,
                pinchPercent = p[Keys.pinchPercent] ?: d.pinchPercent,
                gestureAnimations = p[Keys.gestureAnimations] ?: d.gestureAnimations,
                showWidgetsOnHome = p[Keys.showWidgetsOnHome] ?: d.showWidgetsOnHome,
                panelSections = p[Keys.panelSections] ?: d.panelSections,
                notifMode = p.enumOr(Keys.notifMode, d.notifMode),
                notifPreviews = p[Keys.notifPreviews] ?: d.notifPreviews,
                notifDisabledApps = p[Keys.notifDisabledApps] ?: d.notifDisabledApps,
                quickFavorites = p[Keys.quickFavorites] ?: d.quickFavorites,
                quickFrequent = p[Keys.quickFrequent] ?: d.quickFrequent,
                quickRecent = p[Keys.quickRecent] ?: d.quickRecent,
                quickShortcuts = p[Keys.quickShortcuts] ?: d.quickShortcuts,
                quickActions = p[Keys.quickActions] ?: d.quickActions,
                quickDeviceSettings = p[Keys.quickDeviceSettings] ?: d.quickDeviceSettings,
                quickNotifications = p[Keys.quickNotifications] ?: d.quickNotifications,
                appearance = ThemeConfig.decode(p[Keys.appearance]),
                icons = IconConfig.decode(p[Keys.icons]),
                anim = AnimConfig.decode(p[Keys.anim]),
                smartRecommendations = p[Keys.smartRecommendations] ?: d.smartRecommendations,
                smartLearning = p[Keys.smartLearning] ?: d.smartLearning,
                smartExcluded = p[Keys.smartExcluded] ?: d.smartExcluded,
                smartCount = p[Keys.smartCount] ?: d.smartCount,
                smartInSearch = p[Keys.smartInSearch] ?: d.smartInSearch,
                smartOnHome = p[Keys.smartOnHome] ?: d.smartOnHome,
                smartInQuick = p[Keys.smartInQuick] ?: d.smartInQuick,
                smartCategorySort = p[Keys.smartCategorySort] ?: d.smartCategorySort,
                smartAdaptiveFavorites = p[Keys.smartAdaptiveFavorites] ?: d.smartAdaptiveFavorites,
                smartImportAt = p[Keys.smartImportAt] ?: d.smartImportAt,
                weatherEnabled = p[Keys.weatherEnabled] ?: d.weatherEnabled,
                weatherCity = p[Keys.weatherCity] ?: d.weatherCity,
                weatherLat = p[Keys.weatherLat] ?: d.weatherLat,
                weatherLon = p[Keys.weatherLon] ?: d.weatherLon,
                weatherFahrenheit = p[Keys.weatherFahrenheit] ?: d.weatherFahrenheit,
                weatherCache = p[Keys.weatherCache] ?: d.weatherCache,
                weatherTime = p[Keys.weatherTime] ?: d.weatherTime,
                calendarEnabled = p[Keys.calendarEnabled] ?: d.calendarEnabled,
                calendarApp = p[Keys.calendarApp] ?: d.calendarApp,
                notesApp = p[Keys.notesApp] ?: d.notesApp,
                clockSizeSp = p[Keys.clockSizeSp] ?: d.clockSizeSp,
                dateFormat = p[Keys.dateFormat] ?: d.dateFormat,
                infoStrip = p[Keys.infoStrip] ?: d.infoStrip,
                dashboardCards = p[Keys.dashboardCards] ?: d.dashboardCards,
                activeProfileId = p[Keys.activeProfileId] ?: d.activeProfileId,
                profileCategories = p[Keys.profileCategories] ?: d.profileCategories,
                protectSettings = p[Keys.protectSettings] ?: d.protectSettings,
                protectBackup = p[Keys.protectBackup] ?: d.protectBackup,
                protectHidden = p[Keys.protectHidden] ?: d.protectHidden,
                experimentalBlur = p[Keys.experimentalBlur] ?: d.experimentalBlur,
                searchPill = p[Keys.searchPill] ?: d.searchPill,
                pillStyle = p[Keys.pillStyle] ?: d.pillStyle,
                pillTop = p[Keys.pillTop] ?: d.pillTop,
                atAGlance = p[Keys.atAGlance] ?: d.atAGlance,
                pageEffect = p[Keys.pageEffect] ?: d.pageEffect,
                infiniteScroll = p[Keys.infiniteScroll] ?: d.infiniteScroll,
                drawerSuggestions = p[Keys.drawerSuggestions] ?: d.drawerSuggestions,
                coverFolders = p[Keys.coverFolders] ?: d.coverFolders,
                dockSlots = p[Keys.dockSlots] ?: d.dockSlots,
                labelLines = p[Keys.labelLines] ?: d.labelLines,
                indicatorStyle = p[Keys.indicatorStyle] ?: d.indicatorStyle,
                badgePos = p[Keys.badgePos] ?: d.badgePos,
                badgeSize = p[Keys.badgeSize] ?: d.badgeSize,
                badgeColor = p[Keys.badgeColor] ?: d.badgeColor,
                nightSchedule = p[Keys.nightSchedule] ?: d.nightSchedule,
                nightStartH = p[Keys.nightStartH] ?: d.nightStartH,
                nightEndH = p[Keys.nightEndH] ?: d.nightEndH,
                pillMic = p[Keys.pillMic] ?: d.pillMic
            )
        }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }

    suspend fun remove(key: Preferences.Key<*>) {
        context.dataStore.edit { it.remove(key) }
    }

    suspend fun exportAll(): Map<String, Any> =
        context.dataStore.data.first().asMap().entries.associate { it.key.name to it.value }

    /** Replaces every preference with the given typed values in one atomic edit. */
    suspend fun importAll(m: Map<String, Any>) {
        context.dataStore.edit { p ->
            p.clear()
            for ((k, v) in m) when (v) {
                is Boolean -> p[booleanPreferencesKey(k)] = v
                is Int -> p[intPreferencesKey(k)] = v
                is Long -> p[longPreferencesKey(k)] = v
                is String -> p[stringPreferencesKey(k)] = v
                is Set<*> -> p[stringSetPreferencesKey(k)] = v.map { it.toString() }.toSet()
            }
            p[Keys.onboardingDone] = true
        }
    }

    /** Resets everything except onboarding and the selected layout. */
    suspend fun resetAppearance() {
        context.dataStore.edit { p ->
            val onboarding: Boolean? = p[Keys.onboardingDone]
            val layout: String? = p[Keys.layout]
            p.clear()
            if (onboarding != null) p[Keys.onboardingDone] = onboarding
            if (layout != null) p[Keys.layout] = layout
        }
    }
}
