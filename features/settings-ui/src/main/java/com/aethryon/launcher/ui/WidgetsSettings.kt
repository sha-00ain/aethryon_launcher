package com.aethryon.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.db.Container
import com.aethryon.launcher.data.db.ItemType
import com.aethryon.launcher.data.settings.Keys
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.domain.WidgetStyle

// ---------------------------------------------------------------- Widget settings
@Composable
fun WidgetsSettingsScreen(vm: MainViewModel, s: LauncherSettings) {
    val items by vm.homeItems.collectAsStateWithLifecycle()
    val all = items.filter { it.type == ItemType.WIDGET || it.type == ItemType.WIDGET_STACK }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(16.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { settingsBack(vm) }) { Text("‹ Back") }
            Text("Widgets", fontSize = 22.sp)
        }
        Row(Modifier.fillMaxWidth().clickable { vm.set(Keys.showWidgetsOnHome, !s.showWidgetsOnHome) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Show widgets on home screen", Modifier.weight(1f)); Switch(s.showWidgetsOnHome, { vm.set(Keys.showWidgetsOnHome, it) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Widget panel sections: ${s.panelSections}", Modifier.weight(1f))
            TextButton(onClick = { vm.removePanelSection() }) { Text("−") }
            TextButton(onClick = { vm.addPanelSection() }) { Text("+") }
        }
        Row {
            Button(onClick = { vm.openWidgetPicker("HOME") }) { Text("Add to home") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { vm.openWidgetPicker("PANEL", 0) }) { Text("Add to panel") }
        }
        Text("Widgets are real Android app widgets hosted by Aethryon. Their data cannot be moved to another device, so after a restore they show \"unavailable\" with a Rebind button.", fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp))
        if (all.isEmpty()) Text("No widgets placed.")
        all.forEach { w ->
            val st = WidgetStyle.parse(w.extra)
            val provider = w.component?.let { android.content.ComponentName.unflattenFromString(it)?.packageName } ?: "Stack"
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text((if (w.type == ItemType.WIDGET_STACK) "Widget stack" else provider) + "  ·  " + w.container.lowercase(), fontSize = 15.sp)
                Row {
                    TextButton(onClick = { vm.updateWidgetStyle(w.id, st.copy(hidden = !st.hidden)) }) { Text(if (st.hidden) "Show" else "Hide") }
                    TextButton(onClick = { vm.widgetStyleItem = w }) { Text("Appearance") }
                    if (w.container != Container.STACK) TextButton(onClick = { vm.widgetEditItem = w }) { Text("Size / move") }
                    TextButton(onClick = { vm.removeItem(w.id) }) { Text("Remove") }
                }
            }
        }
    }
}
