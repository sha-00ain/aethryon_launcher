package com.aethryon.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.settings.NotifMode
import com.aethryon.launcher.domain.GestureType
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs
import androidx.compose.ui.geometry.Offset
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.settings.LauncherSettings
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

val HomeScrim = Color(0x55000000)
private val textShadow = Shadow(Color(0x99000000), Offset(0f, 2f), 6f)

@Composable
fun AppIcon(vm: MainViewModel, app: AppInfo, size: Dp, modifier: Modifier = Modifier, badge: Boolean = true) {
    val ver by vm.iconVersion.collectAsStateWithLifecycle()
    val bmp by produceState<ImageBitmap?>(vm.cachedIcon(app), app.key, ver) { value = vm.loadIcon(app) }
    val counts by vm.notifCounts.collectAsStateWithLifecycle()
    val mode by vm.notifMode.collectAsStateWithLifecycle()
    val bs by vm.badgeStyle.collectAsStateWithLifecycle()
    val n by remember(app.packageName) { derivedStateOf { counts[app.packageName] ?: 0 } }
    Box(modifier.size(size)) {
        bmp?.let { Image(bitmap = it, contentDescription = app.label, modifier = Modifier.fillMaxSize()) }
        if (badge && n > 0 && mode != NotifMode.OFF) {
            val align = when (bs.pos) { "TOP_START" -> Alignment.TopStart; "BOTTOM_END" -> Alignment.BottomEnd; "BOTTOM_START" -> Alignment.BottomStart; else -> Alignment.TopEnd }
            val col = Color(bs.color)
            if (mode == NotifMode.COUNT) Box(
                Modifier.align(align).defaultMinSize(minWidth = (bs.size + 6).dp, minHeight = (bs.size + 6).dp).clip(CircleShape).background(col),
                contentAlignment = Alignment.Center
            ) { Text(if (n > 99) "99+" else n.toString(), color = Color.White, fontSize = bs.size.sp, modifier = Modifier.padding(horizontal = 3.dp)) }
            else Box(Modifier.align(align).size(bs.size.dp).clip(CircleShape).background(col))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppCell(
    vm: MainViewModel, app: AppInfo, iconSize: Dp, showLabel: Boolean, labelSp: Int,
    textColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit, onLongClick: () -> Unit
) {
    val ic by vm.iconCfg.collectAsStateWithLifecycle()
    val labelScale = LocalTokens.current.labelScale
    Column(
        modifier.pressScale().clip(RoundedCornerShape(12.dp)).combinedClickable(
            onClick = onClick, onLongClick = onLongClick, role = Role.Button,
            onClickLabel = "Open " + app.label, onLongClickLabel = "More actions for " + app.label
        ).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        AppIcon(vm, app, iconSize)
        if (showLabel) Text(
            if (ic.labelCaps) app.label.uppercase() else app.label, color = textColor, fontSize = (labelSp * labelScale).sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            fontWeight = if (ic.labelBold) androidx.compose.ui.text.font.FontWeight.Bold else null,
            style = TextStyle(shadow = if (textColor.luminance() > 0.6f) textShadow else null),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun ClockHeader(s: LauncherSettings, color: Color, modifier: Modifier = Modifier) {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(60_000L - (System.currentTimeMillis() % 60_000L) + 50)
        }
    }
    val timeFmt = remember(s.minimal24h) { DateTimeFormatter.ofPattern(if (s.minimal24h) "HH:mm" else "h:mm a", Locale.getDefault()) }
    val dateFmt = remember(s.dateFormat) {
        try { DateTimeFormatter.ofPattern(s.dateFormat, Locale.getDefault()) } catch (e: Exception) { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()) }
    }
    val hs = LocalTokens.current.headerScale
    Column(modifier) {
        if (s.minimalShowClock) Text(now.format(timeFmt), color = color, fontSize = (s.clockSizeSp * hs).sp, style = TextStyle(shadow = textShadow))
        if (s.minimalShowDate) Text(now.format(dateFmt), color = color.copy(alpha = 0.85f), fontSize = (16 * hs).sp, style = TextStyle(shadow = textShadow))
    }
}

/** Vertical swipe detector for home surfaces: up = onUp, down = onDown. */
@Composable
fun Modifier.verticalSwipe(onUp: () -> Unit, onDown: () -> Unit): Modifier {
    val up by rememberUpdatedState(onUp)
    val down by rememberUpdatedState(onDown)
    return pointerInput(Unit) {
        var total = 0f
        detectVerticalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = { if (total < -140f) up() else if (total > 140f) down() },
            onDragCancel = { total = 0f }
        ) { _, dy -> total += dy }
    }
}

@Composable
fun FolderPreview(vm: MainViewModel, apps: List<AppInfo>, size: Dp) {
    val ic by vm.iconCfg.collectAsStateWithLifecycle()
    val shape = when (ic.folderShape) {
        "CIRCLE" -> CircleShape
        "SQUARE" -> RoundedCornerShape(6.dp)
        "SQUIRCLE" -> RoundedCornerShape(size * 0.38f)
        "TEARDROP" -> RoundedCornerShape(topStart = size / 2, topEnd = size / 2, bottomEnd = size / 8, bottomStart = size / 2)
        else -> RoundedCornerShape(size / 3.2f)
    }
    Box(
        Modifier.size(size).clip(shape).background(Color(ic.folderBg).copy(alpha = ic.folderAlpha / 100f)).padding(size / 10),
        contentAlignment = Alignment.Center
    ) {
        when (ic.folderPreview) {
            "FAN" -> apps.take(3).forEachIndexed { i, a ->
                AppIcon(vm, a, size * 0.5f, Modifier.align(Alignment.Center).graphicsLayer { rotationZ = (i - 1) * 16f; translationX = (i - 1) * 7f }, badge = false)
            }
            "STACK" -> apps.take(3).forEachIndexed { i, a ->
                AppIcon(vm, a, size * 0.5f, Modifier.align(Alignment.Center).offset(x = size * 0.1f * (i - 1), y = size * 0.1f * (i - 1)), badge = false)
            }
            "SINGLE" -> apps.firstOrNull()?.let { AppIcon(vm, it, size * 0.62f, badge = false) }
            else -> Column(verticalArrangement = Arrangement.spacedBy(size / 14)) {
                apps.take(4).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(size / 14)) { row.forEach { AppIcon(vm, it, size * 0.36f, badge = false) } }
                }
            }
        }
    }
}

/**
 * Home-wide gesture recognizer. Never consumes events; if a child (page swipe, item drag, scrolling list)
 * consumed any part of the gesture, it is ignored.
 */
@Composable
fun Modifier.homeGestures(vm: MainViewModel, s: LauncherSettings): Modifier {
    val thr = with(LocalDensity.current) { s.gestureThresholdDp.dp.toPx() }
    val pinch = s.pinchPercent / 100f
    return pointerInput(thr, pinch) {
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false)
            val startPos = first.position
            var lastPos = startPos
            var maxPtr = 1
            var startSpan = 0f; var lastSpan = 0f
            var startCentroid = Offset.Zero; var lastCentroid = Offset.Zero
            var aborted = false
            do {
                val event = awaitPointerEvent()
                if (event.changes.any { it.isConsumed }) aborted = true
                val down = event.changes.filter { it.pressed }
                if (down.isNotEmpty()) {
                    val centroid = down.fold(Offset.Zero) { a, c -> a + c.position } / down.size.toFloat()
                    lastPos = down[0].position
                    if (down.size >= 2) {
                        val span = down.map { (it.position - centroid).getDistance() }.average().toFloat()
                        if (maxPtr < 2) { startSpan = span; startCentroid = centroid }
                        lastSpan = span; lastCentroid = centroid
                    }
                    maxPtr = maxOf(maxPtr, down.size)
                }
            } while (event.changes.any { it.pressed })
            if (!aborted) {
                if (maxPtr >= 2) {
                    val r = if (startSpan > 0f) lastSpan / startSpan else 1f
                    val dy = lastCentroid.y - startCentroid.y
                    if (r < 1f - pinch) vm.perform(GestureType.PINCH_IN)
                    else if (r > 1f + pinch) vm.perform(GestureType.PINCH_OUT)
                    else if (abs(dy) > thr) vm.perform(if (dy < 0) GestureType.TWO_FINGER_SWIPE_UP else GestureType.TWO_FINGER_SWIPE_DOWN)
                } else {
                    val d = lastPos - startPos
                    if (abs(d.y) > abs(d.x) && abs(d.y) > thr) vm.perform(if (d.y < 0) GestureType.SWIPE_UP else GestureType.SWIPE_DOWN)
                    else if (abs(d.x) > thr) vm.perform(if (d.x < 0) GestureType.SWIPE_LEFT else GestureType.SWIPE_RIGHT)
                }
            }
        }
    }
}

/** Tap / double tap / long press on empty home space. Put this on a layer BEHIND the items. */
@Composable
fun Modifier.emptySpaceGestures(vm: MainViewModel): Modifier {
    val map by vm.gestureMap.collectAsStateWithLifecycle()
    val hasDouble = map[GestureType.DOUBLE_TAP] != "NONE"
    val onDouble: ((Offset) -> Unit)? = if (hasDouble) { { _ -> vm.perform(GestureType.DOUBLE_TAP) } } else null
    return pointerInput(hasDouble) {
        detectTapGestures(
            onTap = { vm.perform(GestureType.TAP) },
            onDoubleTap = onDouble,
            onLongPress = { vm.perform(GestureType.LONG_PRESS) }
        )
    }
}

/** Spring "squish" while pressed. Observes touches without consuming them; disabled under reduced motion. */
@Composable
fun Modifier.pressScale(): Modifier {
    val enabled = LocalAnim.current.enabled
    var pressed by remember { mutableStateOf(false) }
    val sc by androidx.compose.animation.core.animateFloatAsState(
        if (pressed && enabled) 0.9f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = androidx.compose.animation.core.Spring.StiffnessMedium),
        label = "press"
    )
    return this.graphicsLayer { scaleX = sc; scaleY = sc }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            pressed = true
            waitForUpOrCancellation()
            pressed = false
        }
    }
}
