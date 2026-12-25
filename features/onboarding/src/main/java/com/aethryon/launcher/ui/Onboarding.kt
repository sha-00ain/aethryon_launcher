package com.aethryon.launcher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.apps.DefaultLauncher
import com.aethryon.launcher.data.settings.LayoutMode
import com.aethryon.launcher.data.settings.ThemeMode
import com.aethryon.launcher.data.settings.ThemePresets

private const val LAST_STEP = 5

@Composable
fun OnboardingScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val s by vm.settings.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(0) }
    var layout by remember { mutableStateOf(LayoutMode.CLASSIC) }
    var isDefault by remember { mutableStateOf(DefaultLauncher.isDefault(ctx)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { isDefault = DefaultLauncher.isDefault(ctx) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(24.dp)) {
            Text("Aethryon", fontSize = 36.sp, color = MaterialTheme.colorScheme.primary)
            Text("Step ${step + 1} of ${LAST_STEP + 1}", fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                when (step) {
                    0 -> {
                        Text("A fast, private, free launcher.", fontSize = 22.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("No account, no ads, no tracking. Everything stays on your device. Every advanced feature is optional, and you can skip this setup at any time.")
                    }
                    1 -> {
                        Text("Choose your layout", fontSize = 22.sp)
                        Text("You can switch any time without losing your apps.", modifier = Modifier.padding(vertical = 8.dp))
                        LayoutMode.values().forEach { m ->
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    .border(2.dp, if (m == layout) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                                    .clickable { layout = m }.padding(14.dp)
                            ) { Text(m.title, fontSize = 18.sp); Text(m.description, fontSize = 13.sp) }
                        }
                    }
                    2 -> {
                        Text("Make it yours", fontSize = 22.sp)
                        Text("Pick a look. Everything here can be changed later in Settings.", modifier = Modifier.padding(vertical = 8.dp))
                        SChoice("Mode", ThemeMode.values().filter { it != ThemeMode.CUSTOM }, s?.theme ?: ThemeMode.SYSTEM, { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }) { vm.themes.setMode(it) }
                        Text("Color presets", modifier = Modifier.padding(top = 10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ThemePresets.all) { (n, c) -> AssistChip(onClick = { vm.themes.applyPreset(c) }, label = { Text(n) }) }
                        }
                        SChoice("Icon shape", listOf("DEFAULT", "CIRCLE", "SQUIRCLE", "ROUNDED"), s?.icons?.shape ?: "DEFAULT", { it.lowercase().replaceFirstChar { c -> c.uppercase() } }) { v -> vm.icons.update { it.copy(shape = v) } }
                    }
                    3 -> {
                        Text("Optional permissions", fontSize = 22.sp)
                        Text("Aethryon works without any of these. Each one is requested only when you switch on the feature that needs it:", modifier = Modifier.padding(vertical = 8.dp))
                        Text("• Notification access: dots and previews on app icons\n• Contacts: search for people\n• Calendar: upcoming events on the dashboard\n• Usage access: smarter suggestions\n• Media files: search your photos and music\n\nYou stay in control in Settings > Privacy.")
                    }
                    4 -> {
                        Text("Make Aethryon your home app", fontSize = 22.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(if (isDefault) "Aethryon is your default launcher." else "Android will ask you to confirm. You can switch back to your previous launcher in system settings at any time.")
                        if (!isDefault) Button(onClick = { launcher.launch(DefaultLauncher.requestIntent(ctx)) }, modifier = Modifier.padding(top = 16.dp)) { Text("Set as default launcher") }
                    }
                    else -> {
                        Text("Quick tour", fontSize = 22.sp)
                        Text("• Swipe up: all apps\n• Swipe down: search (apps, contacts, math, web)\n• Long-press an empty spot: home menu (widgets, pages, lock)\n• Long-press an icon: actions, then drag to move it\n• Two-finger swipe up: quick panel\n• Settings has a search box and 23 sections; every gesture can be changed", modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { vm.finishOnboarding(layout) }) { Text("Skip") }
                Spacer(Modifier.weight(1f))
                if (step > 0) TextButton(onClick = { step-- }) { Text("Back") }
                Button(onClick = { if (step < LAST_STEP) step++ else vm.finishOnboarding(layout) }) { Text(if (step < LAST_STEP) "Next" else "Finish") }
            }
        }
    }
}
