package com.aethryon.launcher.ui

import androidx.compose.runtime.*
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aethryon.launcher.data.settings.LauncherSettings

/** Every screen reachable from Settings is a Navigation Compose destination named after its [Overlay]. */
val SETTINGS_ROUTES: Set<Overlay> = setOf(
    Overlay.SETTINGS, Overlay.HIDDEN_APPS, Overlay.CATEGORIES, Overlay.GESTURES, Overlay.SHORTCUTS, Overlay.WIDGETS_SETTINGS,
    Overlay.NOTIFICATIONS, Overlay.SEARCH_SETTINGS, Overlay.THEMES, Overlay.ICONS, Overlay.ANIMATIONS, Overlay.SMART,
    Overlay.PRODUCTIVITY, Overlay.PROFILES, Overlay.PRIVACY, Overlay.BACKUP, Overlay.PERFORMANCE, Overlay.ADVANCED,
    Overlay.ABOUT, Overlay.LAYOUTS
)

/** Holds the active settings NavController while the settings graph is on screen (cleared on dispose). */
object SettingsNavigator {
    @Volatile var controller: NavHostController? = null
}

fun settingsGo(vm: MainViewModel, o: Overlay) {
    val c = SettingsNavigator.controller
    if (c != null) c.navigate(o.name) { launchSingleTop = true } else vm.overlay = o
}

/** Pops one settings screen; leaves settings entirely when it was the first one. */
fun settingsBack(vm: MainViewModel) {
    val c = SettingsNavigator.controller
    if (c == null) { vm.overlay = Overlay.SETTINGS; return }
    if (!c.popBackStack()) vm.overlay = Overlay.NONE
}

@Composable
fun SettingsNavHost(vm: MainViewModel, s: LauncherSettings) {
    val nav = rememberNavController()
    val start = remember { if (vm.overlay in SETTINGS_ROUTES) vm.overlay else Overlay.SETTINGS }
    DisposableEffect(nav) {
        SettingsNavigator.controller = nav
        onDispose { if (SettingsNavigator.controller === nav) SettingsNavigator.controller = null }
    }
    val entry by nav.currentBackStackEntryAsState()
    // keep the ViewModel's overlay in step with the current destination (protection gate, back handling)
    LaunchedEffect(entry) {
        val o = Overlay.values().firstOrNull { it.name == entry?.destination?.route }
        if (o != null && vm.overlay != o && vm.overlay in SETTINGS_ROUTES) vm.overlay = o
    }
    // and navigate when something outside changes the overlay to another settings screen
    LaunchedEffect(vm.overlay) {
        if (vm.overlay in SETTINGS_ROUTES && nav.currentDestination?.route != vm.overlay.name) nav.navigate(vm.overlay.name) { launchSingleTop = true }
    }
    NavHost(nav, startDestination = start.name) {
        SETTINGS_ROUTES.forEach { o -> composable(o.name) { SettingsDestination(vm, s, o) } }
    }
}

@Composable
private fun SettingsDestination(vm: MainViewModel, s: LauncherSettings, o: Overlay) {
    if (vm.isProtected(o, s) && !vm.authed) { LockedScreen(vm); return }
    when (o) {
        Overlay.SETTINGS -> SettingsScreen(vm, s)
        Overlay.HIDDEN_APPS -> HiddenAppsScreen(vm)
        Overlay.CATEGORIES -> CategoriesScreen(vm)
        Overlay.GESTURES -> GesturesScreen(vm, s)
        Overlay.SHORTCUTS -> ShortcutsScreen(vm)
        Overlay.WIDGETS_SETTINGS -> WidgetsSettingsScreen(vm, s)
        Overlay.NOTIFICATIONS -> NotificationsScreen(vm, s)
        Overlay.SEARCH_SETTINGS -> SearchSettingsScreen(vm, s)
        Overlay.THEMES -> ThemesScreen(vm, s)
        Overlay.ICONS -> IconsScreen(vm, s)
        Overlay.ANIMATIONS -> AnimationsScreen(vm, s)
        Overlay.SMART -> SmartScreen(vm, s)
        Overlay.PRODUCTIVITY -> ProductivityScreen(vm, s)
        Overlay.PROFILES -> ProfilesScreen(vm, s)
        Overlay.PRIVACY -> PrivacyScreen(vm, s)
        Overlay.BACKUP -> BackupScreen(vm, s)
        Overlay.PERFORMANCE -> PerformanceScreen(vm, s)
        Overlay.ADVANCED -> AdvancedScreen(vm, s)
        Overlay.ABOUT -> AboutScreen(vm, s)
        Overlay.LAYOUTS -> LayoutsScreen(vm, s)
        else -> {}
    }
}
