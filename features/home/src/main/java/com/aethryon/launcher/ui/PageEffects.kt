package com.aethryon.launcher.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.settings.LauncherSettings
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.absoluteValue

/** Desktop transition effects (Default, Zoom, Fade, Stack, Cube, Flip). Pure graphics-layer math, no recomposition per frame. */
fun Modifier.pageEffect(state: PagerState, index: Int, effect: String): Modifier = if (effect == "DEFAULT") this else graphicsLayer {
    val signed = (index - state.currentPage) - state.currentPageOffsetFraction   // > 0: page is to the right
    val a = signed.absoluteValue.coerceAtMost(1f)
    when (effect) {
        "ZOOM" -> { scaleX = 1f - 0.2f * a; scaleY = scaleX; alpha = 1f - 0.5f * a }
        "FADE" -> alpha = 1f - a
        "STACK" -> if (signed < 0) { translationX = size.width * -signed; scaleX = 1f - 0.12f * a; scaleY = scaleX; alpha = 1f - 0.4f * a }
        "CUBE" -> {
            cameraDistance = 12f * density
            transformOrigin = TransformOrigin(if (signed > 0) 0f else 1f, 0.5f)
            rotationY = 90f * signed.coerceIn(-1f, 1f)
        }
        "FLIP" -> { cameraDistance = 12f * density; rotationY = 180f * signed.coerceIn(-1f, 1f); alpha = if (a > 0.5f) 0f else 1f }
    }
}

/** Pill-shaped search entry above or below the grid (Pixel-style). */
@Composable
fun SearchPill(vm: MainViewModel, s: LauncherSettings, modifier: Modifier = Modifier) {
    val shape = when (s.pillStyle) { "SQUARE" -> RoundedCornerShape(10.dp); "ROUNDED" -> RoundedCornerShape(18.dp); else -> RoundedCornerShape(50) }
    val cs = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).height(52.dp).clip(shape)
            .background(cs.surface.copy(alpha = 0.92f))
            .clickable(role = Role.Button, onClickLabel = "Search") { vm.overlay = Overlay.SEARCH }
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = cs.onSurfaceVariant)
        Text("Search apps, contacts, web", Modifier.weight(1f).padding(start = 12.dp), color = cs.onSurfaceVariant, fontSize = (15 * LocalTokens.current.searchScale).sp, maxLines = 1)
        if (s.pillMic) Icon(Icons.Filled.Mic, contentDescription = "Voice search", tint = cs.onSurfaceVariant,
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { vm.voiceSearch() }.padding(10.dp))
        Icon(Icons.Filled.Apps, contentDescription = "All apps", tint = cs.onSurfaceVariant,
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { vm.overlay = Overlay.DRAWER }.padding(10.dp))
    }
}

/** Date plus the most relevant single line (weather, next event, battery), like Pixel's "At a Glance". */
@Composable
fun AtAGlance(vm: MainViewModel, s: LauncherSettings) {
    val weather by vm.productivity.weather.collectAsStateWithLifecycle()
    val agenda by vm.productivity.agenda.collectAsStateWithLifecycle()
    val battery by vm.productivity.batteryState.collectAsStateWithLifecycle()
    val hs = LocalTokens.current.headerScale
    val color = LocalTokens.current.homeText
    val date = remember(s.dateFormat) { LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())) }
    val info = buildList {
        weather?.let { add(com.aethryon.launcher.domain.WeatherParser.format(it.tempC, s.weatherFahrenheit) + " " + com.aethryon.launcher.domain.WeatherParser.describe(it.code)) }
        agenda.firstOrNull()?.let { add(java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(it.begin)) + " " + it.title) }
        battery?.takeIf { it.level <= 20 || it.charging }?.let { add("Battery " + it.level + "%") }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp).clickable(role = Role.Button, onClickLabel = "Open dashboard") { vm.overlay = Overlay.DASHBOARD }) {
        Text(date, color = color, fontSize = (30 * hs).sp)
        if (info.isNotEmpty()) Text(info.joinToString("  ·  "), color = color.copy(alpha = 0.85f), fontSize = (14 * hs).sp, maxLines = 1)
    }
}

/** Page indicator in four styles; tapping a mark jumps to that page. */
@Composable
fun PageIndicator(s: LauncherSettings, current: Int, onJump: (Int) -> Unit) {
    val color = LocalTokens.current.homeText
    when (s.indicatorStyle) {
        "NONE" -> {}
        "NUMBER" -> Text("${current + 1} / ${s.pageCount}", color = color, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        "LINE" -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 48.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(s.pageCount) { i ->
                Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (i == current) color else color.copy(alpha = 0.35f)).clickable(role = Role.Button, onClickLabel = "Go to page ${i + 1}") { onJump(i) })
            }
        }
        else -> Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.Center) {
            repeat(s.pageCount) { i ->
                Box(Modifier.size(24.dp).clickable(role = Role.Button, onClickLabel = "Go to page ${i + 1}") { onJump(i) }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(if (i == current) 8.dp else 6.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (i == current) color else color.copy(alpha = 0.5f)))
                }
            }
        }
    }
}
