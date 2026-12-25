package com.aethryon.launcher.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.data.settings.LayoutMode

@Composable
fun LauncherRoot(vm: MainViewModel) {
    val loaded by vm.settings.collectAsStateWithLifecycle()
    val s = loaded ?: return
    val ctx = LocalContext.current
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) { vm.toasts.collect { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } }
    LaunchedEffect(Unit) {
        vm.haptic.collect {
            val a = vm.settings.value?.anim
            if (a == null || (a.haptics && !a.reduced)) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    LaunchedEffect(Unit) { vm.perf.firstFrame() }
    val anim = remember(s.anim, vm.systemAnimScale) { AnimSpecs(s.anim, vm.systemAnimScale) }

    AethryonTheme(s.theme, s.appearance) {
        CompositionLocalProvider(LocalAnim provides anim) {
            if (!s.onboardingDone) OnboardingScreen(vm) else MainContent(vm, s)
        }
    }
}

@Composable
private fun MainContent(vm: MainViewModel, s: LauncherSettings) {
    val tokens = LocalTokens.current
    val anim = LocalAnim.current
    LaunchedEffect(vm.overlay) {
        if (!vm.isProtected(vm.overlay, s)) vm.authed = false
        if (vm.overlay != Overlay.SETTINGS) vm.settingsPage = null
    }
    BackHandler(enabled = vm.overlay != Overlay.NONE || vm.selection.isNotEmpty()) {
        when {
            vm.selection.isNotEmpty() -> vm.selection = emptySet()
            vm.overlay == Overlay.SETTINGS && vm.settingsPage != null -> vm.settingsPage = null
            vm.overlay == Overlay.WIDGET_PICKER -> vm.overlay = if (vm.pickerTarget == "HOME") Overlay.NONE else Overlay.WIDGET_PANEL
            else -> vm.overlay = Overlay.NONE
        }
    }
    val blurTarget: Dp = if (vm.overlay != Overlay.NONE && tokens.blurHome && s.experimentalBlur) 18.dp else 0.dp
    val blur by animateDpAsState(blurTarget, anim.spec<Dp>(250), label = "blur")

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().then(if (blur > 0.dp) Modifier.blur(blur) else Modifier)) {
            Crossfade(targetState = s.layout, animationSpec = anim.spec(300), label = "layout") { layout ->
                when (layout) {
                    LayoutMode.MINIMAL -> MinimalHome(vm, s)
                    LayoutMode.CLASSIC -> ClassicHome(vm, s)
                    LayoutMode.SMART -> SmartHome(vm, s)
                    LayoutMode.HYBRID -> ClassicHome(vm, s, header = { HybridHeader(vm, s) })
                }
            }
        }
        SettingsLayer(vm, s)
        OverlayLayer(vm, s, Overlay.DRAWER) { AppDrawer(vm, s) }
        OverlayLayer(vm, s, Overlay.SEARCH) { SearchScreen(vm, s) }
        OverlayLayer(vm, s, Overlay.WIDGET_PICKER) { WidgetPickerScreen(vm) }
        OverlayLayer(vm, s, Overlay.DASHBOARD) { DashboardScreen(vm, s) }
        OverlayLayer(vm, s, Overlay.QUICK_PANEL, opaque = false) { QuickPanel(vm, s) }
        OverlayLayer(vm, s, Overlay.WIDGET_PANEL, opaque = false) { WidgetPanel(vm, s) }
        Dialogs(vm, s)
    }
}

@Composable
private fun OverlayLayer(vm: MainViewModel, s: LauncherSettings, which: Overlay, opaque: Boolean = true, content: @Composable () -> Unit) {
    val anim = LocalAnim.current
    val panelAlpha = LocalTokens.current.panelAlpha
    val animate = s.gestureAnimations
    AnimatedVisibility(
        visible = vm.overlay == which,
        enter = if (animate) anim.enter() else EnterTransition.None,
        exit = if (animate) anim.exit() else ExitTransition.None
    ) {
        val body: @Composable () -> Unit = { if (vm.isProtected(which, s) && !vm.authed) LockedScreen(vm) else content() }
        if (opaque) Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background.copy(alpha = panelAlpha)) { body() }
        else Box(Modifier.fillMaxSize()) { body() }
    }
}

@Composable
private fun SettingsLayer(vm: MainViewModel, s: LauncherSettings) {
    val anim = LocalAnim.current
    val panelAlpha = LocalTokens.current.panelAlpha
    AnimatedVisibility(
        visible = vm.overlay in SETTINGS_ROUTES,
        enter = if (s.gestureAnimations) anim.enter() else EnterTransition.None,
        exit = if (s.gestureAnimations) anim.exit() else ExitTransition.None
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background.copy(alpha = panelAlpha)) { SettingsNavHost(vm, s) }
    }
}
