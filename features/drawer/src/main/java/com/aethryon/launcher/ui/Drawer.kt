package com.aethryon.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.settings.DrawerMode
import com.aethryon.launcher.data.settings.DrawerSort
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.data.settings.LayoutMode
import com.aethryon.launcher.domain.Matching
import kotlinx.coroutines.launch

private fun filterApps(list: List<AppInfo>, q: String): List<AppInfo> =
    if (q.isBlank()) list else list.map { it to Matching.score(q, it.label) }.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }

@Composable
fun AppDrawer(vm: MainViewModel, s: LauncherSettings) {
    val apps by vm.apps.collectAsStateWithLifecycle()
    val recent by vm.recentApps.collectAsStateWithLifecycle()
    val frequent by vm.frequentApps.collectAsStateWithLifecycle()
    val newest by vm.newestApps.collectAsStateWithLifecycle()
    val favs by vm.favorites.collectAsStateWithLifecycle()
    val sections by vm.categorized.collectAsStateWithLifecycle()
    val order by vm.appOrder.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("") }
    val mode = s.drawerMode
    val sorted = remember(apps, s.drawerSort, order) {
        when (s.drawerSort) {
            DrawerSort.ALPHA -> apps
            DrawerSort.ALPHA_DESC -> apps.reversed()
            DrawerSort.NEWEST -> apps.sortedByDescending { it.installTime }
            DrawerSort.CUSTOM -> apps.sortedWith(compareBy<AppInfo>({ order[it.key] ?: Int.MAX_VALUE }, { it.label.lowercase() }))
        }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            OutlinedTextField(
                value = filter, onValueChange = { filter = it }, singleLine = true, modifier = Modifier.weight(1f),
                placeholder = { Text("Filter apps") }, shape = RoundedCornerShape(24.dp)
            )
            TextButton(onClick = { vm.overlay = Overlay.SEARCH }) { Text("Search") }
            TextButton(onClick = { vm.overlay = Overlay.SETTINGS }) { Text("Settings") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            items(DrawerMode.values().toList()) { m ->
                FilterChip(selected = m == mode, onClick = { vm.set(Keys.drawerMode, m.name) }, label = { Text(m.title) })
            }
        }
        if (vm.selection.isNotEmpty()) SelectionBar(vm, apps)

        Box(Modifier.weight(1f)) {
            when (mode) {
                DrawerMode.GRID -> AppGrid(vm, s, filterApps(sorted, filter))
                DrawerMode.LIST -> AppList(vm, filterApps(sorted, filter))
                DrawerMode.ALPHABETICAL -> AlphaList(vm, s, filterApps(apps, filter), filter.isBlank())
                DrawerMode.FAVORITES -> if (favs.isEmpty()) Hint("No favorites yet. Long-press an app and choose \"Add to favorites\".") else AppGrid(vm, s, filterApps(favs, filter))
                DrawerMode.FREQUENT -> if (frequent.isEmpty()) Hint("Launch some apps and they will appear here.") else AppGrid(vm, s, filterApps(frequent, filter))
                DrawerMode.RECENT -> if (recent.isEmpty()) {
                    Column { Hint("No recently used apps yet. Showing recently installed apps."); AppGrid(vm, s, filterApps(newest, filter)) }
                } else AppGrid(vm, s, filterApps(recent, filter))
                DrawerMode.CATEGORY -> LazyColumn {
                    sections.forEach { sec ->
                        val list = filterApps(sec.apps, filter)
                        if (list.isNotEmpty()) {
                            item(key = "h" + sec.name) { Text("${sec.name} · ${list.size}", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }
                            items(list.chunked(s.drawerColumns)) { row ->
                                Row(Modifier.fillMaxWidth()) {
                                    row.forEach { app -> DrawerCell(vm, s, app, Modifier.weight(1f)) }
                                    repeat(s.drawerColumns - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(t: String) { Text(t, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)) }

@Composable
private fun SelectionBar(vm: MainViewModel, apps: List<AppInfo>) {
    val picked = apps.filter { it.key in vm.selection }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("${picked.size} selected", modifier = Modifier.weight(1f).padding(start = 8.dp))
        TextButton(onClick = { picked.forEach { vm.hide(it) }; vm.selection = emptySet() }) { Text("Hide") }
        TextButton(onClick = { picked.filter { !vm.isFavorite(it) }.forEach { vm.toggleFavorite(it) }; vm.selection = emptySet() }) { Text("Favorite") }
        TextButton(onClick = { picked.forEach { vm.addAppToHome(it) }; vm.selection = emptySet() }) { Text("Home") }
        TextButton(onClick = { vm.categoryApp = picked }) { Text("Category") }
        TextButton(onClick = { vm.selection = emptySet() }) { Text("Cancel") }
    }
}

@Composable
private fun DrawerCell(vm: MainViewModel, s: LauncherSettings, app: AppInfo, modifier: Modifier = Modifier) {
    val selected = app.key in vm.selection
    val color = MaterialTheme.colorScheme.onBackground
    AppCell(
        vm, app, 52.dp, true, 12, color,
        modifier.then(if (selected) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(12.dp)) else Modifier),
        onClick = {
            if (vm.selection.isNotEmpty()) vm.selection = if (selected) vm.selection - app.key else vm.selection + app.key
            else { vm.launchApp(app); vm.overlay = Overlay.NONE }
        },
        onLongClick = { vm.sheetApp = app }
    )
}

@Composable
private fun AppGrid(vm: MainViewModel, s: LauncherSettings, apps: List<AppInfo>) {
    LazyVerticalGrid(GridCells.Fixed(s.drawerColumns), modifier = Modifier.fillMaxSize()) {
        items(apps, key = { it.key }) { DrawerCell(vm, s, it) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppList(vm: MainViewModel, apps: List<AppInfo>) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(apps, key = { it.key }) { app -> AppRowItem(vm, app, 20) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRowItem(vm: MainViewModel, app: AppInfo, fontSp: Int, showIcon: Boolean = true, iconDp: Int = 40, color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onBackground) {
    val selected = app.key in vm.selection
    Row(
        Modifier.fillMaxWidth().combinedClickable(
            onClick = {
                if (vm.selection.isNotEmpty()) vm.selection = if (selected) vm.selection - app.key else vm.selection + app.key
                else { vm.launchApp(app); vm.overlay = Overlay.NONE }
            },
            onLongClick = { vm.sheetApp = app }, role = androidx.compose.ui.semantics.Role.Button,
            onClickLabel = "Open " + app.label, onLongClickLabel = "More actions"
        ).background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else androidx.compose.ui.graphics.Color.Transparent).padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showIcon) { AppIcon(vm, app, iconDp.dp); Spacer(Modifier.width(14.dp)) }
        Text(app.label, fontSize = fontSp.sp, color = color, maxLines = 1)
    }
}

@Composable
private fun AlphaList(vm: MainViewModel, s: LauncherSettings, apps: List<AppInfo>, showIndex: Boolean) {
    val minimal = s.layout == LayoutMode.MINIMAL
    val groups = remember(apps) {
        apps.groupBy { a -> a.label.firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() }?.toString() ?: "#" }.toSortedMap()
    }
    val letters = groups.keys.toList()
    val headerIndex = remember(groups) {
        var i = 0
        groups.map { (_, v) -> val at = i; i += 1 + v.size; at }
    }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var height by remember { mutableIntStateOf(1) }
    fun jump(y: Float) {
        if (letters.isEmpty()) return
        val idx = (y / height * letters.size).toInt().coerceIn(0, letters.lastIndex)
        scope.launch { state.scrollToItem(headerIndex[idx]) }
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(state = state, modifier = Modifier.fillMaxSize().padding(end = if (showIndex) 28.dp else 0.dp)) {
            groups.forEach { (letter, list) ->
                item(key = "L$letter") { Text(letter, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp, top = 12.dp)) }
                items(list, key = { it.key }) { app ->
                    if (minimal) AppRowItem(vm, app, s.minimalFontSp - 6, s.minimalShowIcons, s.minimalIconDp)
                    else AppRowItem(vm, app, 20)
                }
            }
        }
        if (showIndex) Column(
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(28.dp).padding(vertical = 8.dp)
                .onSizeChanged { height = it.height.coerceAtLeast(1) }
                .pointerInput(letters) { detectTapGestures { jump(it.y) } }
                .pointerInput(letters) { detectVerticalDragGestures { change, _ -> change.consume(); jump(change.position.y) } },
            verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally
        ) { letters.forEach { Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary) } }
    }
}
