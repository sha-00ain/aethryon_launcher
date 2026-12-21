package com.aethryon.launcher.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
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
                quickNotifications = p[Keys.quickNotifications] ?: d.quickNotifications
            )
        }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }

    suspend fun remove(key: Preferences.Key<*>) {
        context.dataStore.edit { it.remove(key) }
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
