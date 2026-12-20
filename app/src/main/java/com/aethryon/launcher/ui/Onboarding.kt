package com.aethryon.launcher.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aethryon.launcher.data.apps.DefaultLauncher
import com.aethryon.launcher.data.settings.LayoutMode

@Composable
fun OnboardingScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var layout by remember { mutableStateOf(LayoutMode.CLASSIC) }
    var isDefault by remember { mutableStateOf(DefaultLauncher.isDefault(ctx)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = DefaultLauncher.isDefault(ctx)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(24.dp)) {
            Text("Aethryon", fontSize = 36.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(24.dp))
            Column(Modifier.weight(1f)) {
                when (step) {
                    0 -> {
                        Text("A fast, private, free launcher.", fontSize = 22.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("No account, no ads, no tracking. Everything stays on your device. Every advanced feature is optional.")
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
                    else -> {
                        Text("Make Aethryon your home app", fontSize = 22.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(if (isDefault) "Aethryon is your default launcher." else "Android will ask you to confirm. You can switch back to your previous launcher in system settings at any time.")
                        if (!isDefault) Button(onClick = { launcher.launch(DefaultLauncher.requestIntent(ctx)) }, modifier = Modifier.padding(top = 16.dp)) { Text("Set as default launcher") }
                        Text("Optional permissions (contacts search, notifications) are requested later, only if you enable those features.", fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { vm.finishOnboarding(layout) }) { Text("Skip") }
                Spacer(Modifier.weight(1f))
                if (step > 0) TextButton(onClick = { step-- }) { Text("Back") }
                Button(onClick = { if (step < 2) step++ else vm.finishOnboarding(layout) }) { Text(if (step < 2) "Next" else "Finish") }
            }
        }
    }
}
