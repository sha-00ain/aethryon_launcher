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
                searchHistory = p[Keys.searchHistory] ?: d.searchHistory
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
            val keep = listOf(p[Keys.onboardingDone], p[Keys.layout])
            p.clear()
            keep[0]?.let { p[Keys.onboardingDone] = it }
            keep[1]?.let { p[Keys.layout] = it }
        }
    }
}
