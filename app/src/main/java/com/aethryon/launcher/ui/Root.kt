package com.aethryon.launcher.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.snap
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.data.settings.LayoutMode

@Composable
fun LauncherRoot(vm: MainViewModel) {
    val loaded by vm.settings.collectAsStateWithLifecycle()
    val s = loaded ?: return
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { vm.toasts.collect { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } }

    AethryonTheme(s.theme) {
        if (!s.onboardingDone) {
            OnboardingScreen(vm)
        } else {
            BackHandler(enabled = vm.overlay != Overlay.NONE || vm.selection.isNotEmpty()) {
                when {
                    vm.selection.isNotEmpty() -> vm.selection = emptySet()
                    vm.overlay in listOf(Overlay.HIDDEN_APPS, Overlay.CATEGORIES, Overlay.GESTURES, Overlay.SHORTCUTS, Overlay.WIDGETS_SETTINGS, Overlay.NOTIFICATIONS, Overlay.SEARCH_SETTINGS) -> vm.overlay = Overlay.SETTINGS
                    vm.overlay == Overlay.WIDGET_PICKER -> vm.overlay = if (vm.pickerTarget == "HOME") Overlay.NONE else Overlay.WIDGET_PANEL
                    else -> vm.overlay = Overlay.NONE
                }
            }
            Box(Modifier.fillMaxSize()) {
                when (s.layout) {
                    LayoutMode.MINIMAL -> MinimalHome(vm, s)
                    LayoutMode.CLASSIC -> ClassicHome(vm, s)
                    LayoutMode.SMART -> SmartHome(vm, s)
                    LayoutMode.HYBRID -> ClassicHome(vm, s, header = { HybridHeader(vm, s) })
                }
                OverlayLayer(vm, s, Overlay.DRAWER) { AppDrawer(vm, s) }
                OverlayLayer(vm, s, Overlay.SEARCH) { SearchScreen(vm, s) }
                OverlayLayer(vm, s, Overlay.SETTINGS) { SettingsScreen(vm, s) }
                OverlayLayer(vm, s, Overlay.LAYOUTS) { LayoutsScreen(vm, s) }
                OverlayLayer(vm, s, Overlay.HIDDEN_APPS) { HiddenAppsScreen(vm) }
                OverlayLayer(vm, s, Overlay.CATEGORIES) { CategoriesScreen(vm) }
                OverlayLayer(vm, s, Overlay.GESTURES) { GesturesScreen(vm, s) }
                OverlayLayer(vm, s, Overlay.SHORTCUTS) { ShortcutsScreen(vm) }
                OverlayLayer(vm, s, Overlay.WIDGET_PICKER) { WidgetPickerScreen(vm) }
                OverlayLayer(vm, s, Overlay.WIDGETS_SETTINGS) { WidgetsSettingsScreen(vm, s) }
                OverlayLayer(vm, s, Overlay.NOTIFICATIONS) { NotificationsScreen(vm, s) }
                OverlayLayer(vm, s, Overlay.SEARCH_SETTINGS) { SearchSettingsScreen(vm, s) }
                OverlayLayer(vm, s, Overlay.QUICK_PANEL, opaque = false) { QuickPanel(vm, s) }
                OverlayLayer(vm, s, Overlay.WIDGET_PANEL, opaque = false) { WidgetPanel(vm, s) }
                Dialogs(vm, s)
            }
        }
    }
}

@Composable
private fun OverlayLayer(vm: MainViewModel, s: LauncherSettings, which: Overlay, opaque: Boolean = true, content: @Composable () -> Unit) {
    val anim = s.gestureAnimations
    AnimatedVisibility(
        visible = vm.overlay == which,
        enter = if (anim) slideInVertically { it / 3 } + fadeIn() else fadeIn(snap()),
        exit = if (anim) slideOutVertically { it / 3 } + fadeOut() else fadeOut(snap())
    ) {
        if (opaque) Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
        else Box(Modifier.fillMaxSize()) { content() }
    }
}
