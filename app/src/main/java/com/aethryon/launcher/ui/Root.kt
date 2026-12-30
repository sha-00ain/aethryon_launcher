package com.aethryon.launcher.ui

import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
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

    val hour by produceState(java.time.LocalTime.now().hour) { while (true) { value = java.time.LocalTime.now().hour; delay(60_000) } }
    val night = s.nightStartH.let { st -> if (st <= s.nightEndH) hour in st until s.nightEndH else hour >= st || hour < s.nightEndH }
    val themeMode = if (s.nightSchedule && s.theme == com.aethryon.launcher.data.settings.ThemeMode.SYSTEM) {
        if (night) com.aethryon.launcher.data.settings.ThemeMode.DARK else com.aethryon.launcher.data.settings.ThemeMode.LIGHT
    } else s.theme
    AethryonTheme(themeMode, s.appearance) {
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
    var backProgress by remember { mutableFloatStateOf(0f) }
    fun performBack() {
        when {
                    vm.selection.isNotEmpty() -> vm.selection = emptySet()
                    vm.overlay == Overlay.SETTINGS && vm.settingsPage != null -> vm.settingsPage = null
                    vm.overlay == Overlay.WIDGET_PICKER -> vm.overlay = if (vm.pickerTarget == "HOME") Overlay.NONE else Overlay.WIDGET_PANEL
                    else -> vm.overlay = Overlay.NONE
                }
    }
    PredictiveBackHandler(enabled = vm.overlay != Overlay.NONE || vm.selection.isNotEmpty()) { progress ->
        try {
            progress.collect { e -> backProgress = e.progress }
            backProgress = 0f
            performBack()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            backProgress = 0f
            throw e
        }
    }

    val blurTarget: Dp = if (vm.overlay != Overlay.NONE && tokens.blurHome && s.experimentalBlur) 18.dp else 0.dp
    val blur by animateDpAsState(blurTarget, anim.spec<Dp>(250), label = "blur")

    CompositionLocalProvider(LocalBackProgress provides { backProgress }) {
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
        val bp = LocalBackProgress.current
        val back: Modifier = Modifier.fillMaxSize().graphicsLayer { val p = bp(); scaleX = 1f - 0.08f * p; scaleY = scaleX; alpha = 1f - 0.3f * p }
        if (opaque) Surface(back, color = MaterialTheme.colorScheme.background.copy(alpha = panelAlpha)) { body() }
        else Box(back) { body() }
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
        val bp = LocalBackProgress.current
        Surface(Modifier.fillMaxSize().graphicsLayer { val p = bp(); scaleX = 1f - 0.08f * p; scaleY = scaleX; alpha = 1f - 0.3f * p }, color = MaterialTheme.colorScheme.background.copy(alpha = panelAlpha)) { SettingsNavHost(vm, s) }
    }
}

/** Predictive-back progress (0..1) read in graphics layers so the overlay shrinks while the user drags back. */
private val LocalBackProgress = staticCompositionLocalOf<() -> Float> { { 0f } }
