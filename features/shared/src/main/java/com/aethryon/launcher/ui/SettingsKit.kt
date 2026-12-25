package com.aethryon.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ======================================================================= shared kit
@Composable fun SHeader(t: String) { Text(t, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, modifier = Modifier.padding(top = 22.dp, bottom = 6.dp)) }

@Composable
fun SSwitch(title: String, desc: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontSize = 16.sp); desc?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) } }
        Switch(checked, null)
    }
}

@Composable
fun SSlider(title: String, value: Int, range: IntRange, unit: String = "", onDone: (Int) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(Modifier.padding(vertical = 4.dp)) {
        Text("$title: ${v.toInt()}$unit", fontSize = 15.sp)
        Slider(v, { v = it }, valueRange = range.first.toFloat()..range.last.toFloat(), steps = (range.last - range.first - 1).coerceAtLeast(0),
            onValueChangeFinished = { onDone(v.toInt()) })
    }
}

@Composable
fun <T> SChoice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(title, fontSize = 15.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { o -> FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) }) }
        }
    }
}

@Composable
fun SLink(title: String, desc: String? = null, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp)) {
        Text(title, fontSize = 16.sp); desc?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) }
    }
}

@Composable
fun SResetRow(what: String, onConfirm: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    if (!ask) SLink("Reset $what", "Restores defaults for this section only") { ask = true }
    else Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Reset $what?", Modifier.weight(1f))
        TextButton(onClick = { onConfirm(); ask = false }) { Text("Reset") }
        TextButton(onClick = { ask = false }) { Text("Cancel") }
    }
}

@Composable
fun SPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            Text(title, fontSize = 22.sp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            content()
            Spacer(Modifier.height(32.dp))
        }
    }
}

fun parseHexColor(s: String): Long? {
    val h = s.trim().removePrefix("#")
    val v = h.toLongOrNull(16) ?: return null
    return when (h.length) { 6 -> 0xFF000000L or v; 8 -> v; else -> null }
}

private val swatches = listOf(0xFFB9A6FFL, 0xFF5B46C9L, 0xFF4FC3F7L, 0xFF81C784L, 0xFFFFD54FL, 0xFFFF8A65L, 0xFFD81B60L, 0xFF7E57C2L,
    0xFF000000L, 0xFF12101CL, 0xFF1B1340L, 0xFF424242L, 0xFF9E9E9EL, 0xFFEEEEEEL, 0xFFFBF9FFL, 0xFFFFFFFFL)

@Composable
fun ColorRow(title: String, value: Long, autoLabel: String = "Auto", onChange: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { open = true }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(if (value == 0L) MaterialTheme.colorScheme.surfaceVariant else Color(value)), contentAlignment = Alignment.Center) {
            if (value == 0L) Text("A", fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            Text(if (value == 0L) autoLabel else "#" + java.lang.Long.toHexString(value).uppercase().padStart(8, '0'), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        }
    }
    if (open) {
        var hex by remember { mutableStateOf(if (value == 0L) "" else java.lang.Long.toHexString(value).uppercase().padStart(8, '0')) }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            confirmButton = { TextButton(onClick = { parseHexColor(hex)?.let { onChange(it); open = false } }) { Text("Apply") } },
            dismissButton = { Row { TextButton(onClick = { onChange(0L); open = false }) { Text(autoLabel) }; TextButton(onClick = { open = false }) { Text("Cancel") } } },
            text = {
                Column {
                    OutlinedTextField(hex, { hex = it }, singleLine = true, label = { Text("Hex, e.g. 5B46C9 or FF5B46C9") })
                    Spacer(Modifier.height(8.dp))
                    swatches.chunked(8).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                            row.forEach { c -> Box(Modifier.size(28.dp).clip(CircleShape).background(Color(c)).clickable { hex = java.lang.Long.toHexString(c).uppercase() }) }
                        }
                    }
                }
            }
        )
    }
}

