package com.aethryon.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.domain.ResultKind
import com.aethryon.launcher.domain.SearchResult

@Composable
fun SearchScreen(vm: MainViewModel, s: LauncherSettings) {
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val history by vm.historyList.collectAsStateWithLifecycle()
    val suggested by vm.suggestions.collectAsStateWithLifecycle()
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var hidden by remember { mutableStateOf(setOf<ResultKind>()) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        vm.loadHistory()
        if (s.keyboardAutoOpen) runCatching { focus.requestFocus() }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).windowInsetsPadding(WindowInsets.ime).padding(horizontal = 12.dp)) {
        OutlinedTextField(
            value = query, onValueChange = { vm.query.value = it }, singleLine = true,
            placeholder = { Text("Search apps, contacts, settings, math…") },
            shape = if (s.searchSquare) RoundedCornerShape(6.dp) else RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).focusRequester(focus)
        )
        TextButton(onClick = { clipboard.getText()?.text?.let { vm.query.value = it } }) { Text("Paste from clipboard") }
        if (s.searchFilters) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            items(listOf(ResultKind.APP, ResultKind.CONTACT, ResultKind.SHORTCUT, ResultKind.SETTING, ResultKind.FILE, ResultKind.WEB)) { k ->
                FilterChip(selected = k !in hidden, onClick = { hidden = if (k in hidden) hidden - k else hidden + k }, label = { Text(k.title) })
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            if (query.isBlank()) {
                if (s.smartInSearch && suggested.isNotEmpty()) {
                    item { Text("Suggested", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp)) }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(suggested, key = { it.key }) { a ->
                                AppCell(vm, a, 44.dp, true, 11, MaterialTheme.colorScheme.onBackground, Modifier.width(70.dp),
                                    onClick = { vm.launchApp(a); vm.overlay = Overlay.NONE }, onLongClick = { vm.sheetApp = a })
                            }
                        }
                    }
                }
                if (history.isNotEmpty()) {
                    item { Text("Recent searches", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp)) }
                    items(history) { h -> Text(h, fontSize = 18.sp, modifier = Modifier.fillMaxWidth().clickable { vm.query.value = h }.padding(vertical = 10.dp)) }
                }
            } else {
                val shown = results.filter { it.kind !in hidden }
                if (s.searchGroup) {
                    val grouped = shown.groupBy { it.kind }
                    val order = s.providerOrder.split(',')
                    grouped.entries.sortedBy { e -> if (e.key == ResultKind.CALC) -1 else order.indexOf(e.key.name).let { i -> if (i < 0) 99 else i } }.forEach { (kind, list) ->
                        item(key = "k" + kind.name) { Text(kind.title, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) }
                        items(list.take(s.searchMaxPerGroup)) { r -> ResultRow(vm, s, r) }
                    }
                } else {
                    items(shown.take(s.searchMaxPerGroup * 3)) { r -> ResultRow(vm, s, r) }
                }
                if (shown.isEmpty()) item { Text("No results", modifier = Modifier.padding(16.dp)) }
            }
        }
    }
}

@Composable
private fun ResultRow(vm: MainViewModel, s: LauncherSettings, r: SearchResult) {
    Row(
        Modifier.fillMaxWidth().clickable { vm.onResult(r); if (r.kind == ResultKind.APP || r.kind == ResultKind.SHORTCUT) vm.overlay = Overlay.NONE }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        r.app?.let { AppIcon(vm, it, s.searchIconDp.dp); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(r.title, fontSize = if (r.kind == ResultKind.CALC) 28.sp else (18 * LocalTokens.current.searchScale).sp, maxLines = 2)
            r.subtitle?.let { Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) }
        }
        if (r.kind == ResultKind.CONTACT) {
            TextButton(onClick = { r.payload?.let { vm.messageContact(it) } }) { Text("Message") }
            r.extra?.let { mail -> TextButton(onClick = { vm.emailContact(mail) }) { Text("Email") } }
        }
    }
}
