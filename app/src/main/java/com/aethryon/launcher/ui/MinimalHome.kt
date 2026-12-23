package com.aethryon.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.settings.LauncherSettings

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinimalHome(vm: MainViewModel, s: LauncherSettings) {
    val favs by vm.favorites.collectAsStateWithLifecycle()
    Box(
        Modifier.fillMaxSize().background(LocalTokens.current.scrimBrush)
            .homeGestures(vm, s)
    ) {
        Box(Modifier.fillMaxSize().emptySpaceGestures(vm))
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 28.dp, vertical = 16.dp)) {
            ClockHeader(s, LocalTokens.current.homeText)
            if (s.infoStrip) InfoStrip(vm, s)
            if (s.smartOnHome) SuggestionRow(vm, s)
            Spacer(Modifier.weight(1f))
            if (favs.isEmpty()) {
                Text("Long-press any app in the drawer and choose \"Add to favorites\".", color = Color(0xCCFFFFFF), fontSize = 15.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(s.minimalSpacingDp.dp)) {
                favs.take(8).forEach { app ->
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(onClick = { vm.launchApp(app) }, onLongClick = { vm.sheetApp = app }),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (s.minimalShowIcons) { AppIcon(vm, app, s.minimalIconDp.dp); Spacer(Modifier.width(14.dp)) }
                        Text(app.label, color = LocalTokens.current.homeText, fontSize = s.minimalFontSp.sp, maxLines = 1)
                    }
                }
            }
            val adaptive by vm.adaptiveFavorites.collectAsStateWithLifecycle()
            adaptive.forEach { app ->
                Text("+ " + app.label, color = LocalTokens.current.homeText.copy(alpha = 0.7f), fontSize = (s.minimalFontSp * 0.6f).sp,
                    modifier = Modifier.padding(top = 6.dp).clickable { vm.launchApp(app) })
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Text("All apps", color = LocalTokens.current.homeText, fontSize = 16.sp, modifier = Modifier.clickable { vm.overlay = Overlay.DRAWER }.padding(vertical = 8.dp))
                Text("Search", color = LocalTokens.current.homeText, fontSize = 16.sp, modifier = Modifier.clickable { vm.overlay = Overlay.SEARCH }.padding(vertical = 8.dp))
                Text("Quick", color = LocalTokens.current.homeText, fontSize = 16.sp, modifier = Modifier.clickable { vm.overlay = Overlay.QUICK_PANEL }.padding(vertical = 8.dp))
                Text("Settings", color = LocalTokens.current.homeText, fontSize = 16.sp, modifier = Modifier.clickable { vm.overlay = Overlay.SETTINGS }.padding(vertical = 8.dp))
            }
        }
    }
}

@Composable
fun SmartHome(vm: MainViewModel, s: LauncherSettings) {
    val sections by vm.categorized.collectAsStateWithLifecycle()
    val favs by vm.favorites.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(LocalTokens.current.scrimBrush).homeGestures(vm, s)) {
        Box(Modifier.fillMaxSize().emptySpaceGestures(vm))
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 16.dp)) {
            ClockHeader(s, LocalTokens.current.homeText, Modifier.padding(vertical = 8.dp))
            LazyColumn(Modifier.weight(1f)) {
                if (favs.isNotEmpty()) {
                    item { SectionTitle("Favorites") }
                    item { AppRow(vm, s, favs.take(s.smartColumns)) }
                }
                sections.filter { it.apps.isNotEmpty() }.forEach { sec ->
                    item(key = "h" + sec.name) { SectionTitle(sec.name) }
                    items(sec.apps.chunked(s.smartColumns)) { row -> AppRow(vm, s, row) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Text("Search", color = LocalTokens.current.homeText, modifier = Modifier.clickable { vm.overlay = Overlay.SEARCH }.padding(12.dp))
                Text("All apps", color = LocalTokens.current.homeText, modifier = Modifier.clickable { vm.overlay = Overlay.DRAWER }.padding(12.dp))
                Text("Settings", color = LocalTokens.current.homeText, modifier = Modifier.clickable { vm.overlay = Overlay.SETTINGS }.padding(12.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(t: String) {
    Text(t, color = LocalTokens.current.homeText, fontSize = 14.sp, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
}

@Composable
private fun AppRow(vm: MainViewModel, s: LauncherSettings, apps: List<com.aethryon.launcher.data.apps.AppInfo>) {
    Row(Modifier.fillMaxWidth()) {
        apps.forEach { app ->
            AppCell(vm, app, s.iconSizeDp.dp, s.showLabels, s.labelSizeSp, LocalTokens.current.homeText, Modifier.weight(1f),
                onClick = { vm.launchApp(app) }, onLongClick = { vm.sheetApp = app })
        }
        repeat(s.smartColumns - apps.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
fun HybridHeader(vm: MainViewModel, s: LauncherSettings) {
    val favs by vm.favorites.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        ClockHeader(s, LocalTokens.current.homeText)
        if (s.infoStrip) InfoStrip(vm, s)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            favs.take(5).forEach { app ->
                androidx.compose.foundation.layout.Box(Modifier.clickable { vm.launchApp(app) }) { AppIcon(vm, app, 44.dp) }
            }
        }
    }
}

@Composable
fun InfoStrip(vm: MainViewModel, s: LauncherSettings) {
    val weather by vm.productivity.weather.collectAsStateWithLifecycle()
    val agenda by vm.productivity.agenda.collectAsStateWithLifecycle()
    val battery by vm.productivity.batteryState.collectAsStateWithLifecycle()
    val parts = buildList {
        weather?.let { add(com.aethryon.launcher.domain.WeatherParser.format(it.tempC, s.weatherFahrenheit) + " " + com.aethryon.launcher.domain.WeatherParser.describe(it.code)) }
        agenda.firstOrNull()?.let { add("Next " + java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(it.begin)) + " " + it.title) }
        battery?.let { add("Battery " + it.level + "%" + if (it.charging) " charging" else "") }
    }
    if (parts.isNotEmpty()) Text(
        parts.joinToString("  ·  "), color = LocalTokens.current.homeText.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 2,
        modifier = Modifier.padding(top = 4.dp).clickable { vm.overlay = Overlay.DASHBOARD }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SuggestionRow(vm: MainViewModel, s: LauncherSettings) {
    val sug by vm.suggestions.collectAsStateWithLifecycle()
    if (sug.isEmpty()) return
    Column(Modifier.padding(top = 10.dp)) {
        Text("Suggested", color = LocalTokens.current.homeText.copy(alpha = 0.7f), fontSize = 11.sp)
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            sug.forEach { app -> Box(Modifier.combinedClickable(onClick = { vm.launchApp(app) }, onLongClick = { vm.sheetApp = app })) { AppIcon(vm, app, 40.dp) } }
        }
    }
}
