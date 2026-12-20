package com.aethryon.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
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
fun AppIcon(vm: MainViewModel, app: AppInfo, size: Dp, modifier: Modifier = Modifier) {
    val bmp by produceState<ImageBitmap?>(vm.cachedIcon(app), app.key) { value = vm.loadIcon(app) }
    Box(modifier.size(size)) {
        bmp?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppCell(
    vm: MainViewModel, app: AppInfo, iconSize: Dp, showLabel: Boolean, labelSp: Int,
    textColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit, onLongClick: () -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        AppIcon(vm, app, iconSize)
        if (showLabel) Text(
            app.label, color = textColor, fontSize = labelSp.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center, style = TextStyle(shadow = if (textColor == Color.White) textShadow else null),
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
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()) }
    Column(modifier) {
        if (s.minimalShowClock) Text(now.format(timeFmt), color = color, fontSize = 56.sp, style = TextStyle(shadow = textShadow))
        if (s.minimalShowDate) Text(now.format(dateFmt), color = color.copy(alpha = 0.85f), fontSize = 16.sp, style = TextStyle(shadow = textShadow))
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
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 3.2f)).background(Color(0x44FFFFFF)).padding(size / 10),
        contentAlignment = Alignment.Center
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(size / 14)) {
            apps.take(4).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(size / 14)) { row.forEach { AppIcon(vm, it, size * 0.36f) } }
            }
        }
    }
}
