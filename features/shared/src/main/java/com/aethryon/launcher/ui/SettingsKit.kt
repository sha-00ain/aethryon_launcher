package com.aethryon.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
@Composable
fun SHeader(t: String) {
    Text(t.uppercase(), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, letterSpacing = 0.8.sp,
        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp, top = 24.dp, bottom = 8.dp))
}

/** One rounded tile per setting, like the system settings of current Android. */
@Composable
fun STile(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) { Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), content = content) }
}

@Composable
fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
}

@Composable
fun SSwitch(title: String, desc: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    STile {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, fontSize = 16.sp); desc?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) } }
            Switch(checked, null)
        }
    }
}

@Composable
fun SSlider(title: String, value: Int, range: IntRange, unit: String = "", onDone: (Int) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value.toFloat()) }
    STile {
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text("${v.toInt()}$unit", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
        }
        Slider(v, { v = it }, valueRange = range.first.toFloat()..range.last.toFloat(), steps = (range.last - range.first - 1).coerceAtLeast(0), onValueChangeFinished = { onDone(v.toInt()) })
    }
}

@Composable
fun <T> SChoice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    STile {
        Text(title, fontSize = 15.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 10.dp)) {
            items(options) { o -> FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) }) }
        }
    }
}

@Composable
fun SLink(title: String, desc: String? = null, onClick: () -> Unit) {
    STile {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, fontSize = 16.sp); desc?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)) } }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
    }
}

/** Navigation tile with a leading icon (used by the settings hub). */
@Composable
fun SNav(title: String, desc: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    STile {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(title, fontSize = 16.sp)
                Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f), maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
    }
}

@Composable
fun SResetRow(what: String, onConfirm: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    if (!ask) SLink("Reset $what", "Restores defaults for this section only") { ask = true }
    else STile {
        Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Reset $what?", Modifier.weight(1f))
            TextButton(onClick = { onConfirm(); ask = false }) { Text("Reset") }
            TextButton(onClick = { ask = false }) { Text("Cancel") }
        }
    }
}

@Composable
fun SPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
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
    STile { Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) { open = true }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(if (value == 0L) MaterialTheme.colorScheme.surfaceVariant else Color(value)), contentAlignment = Alignment.Center) {
            if (value == 0L) Text("A", fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            Text(if (value == 0L) autoLabel else "#" + java.lang.Long.toHexString(value).uppercase().padStart(8, '0'), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
        }
    } }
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

