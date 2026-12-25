package com.aethryon.launcher.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.aethryon.launcher.data.apps.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ------------------------------------------------------------------ Per-app customization dialog
@Composable
fun AppCustomizeDialog(vm: MainViewModel, app: AppInfo, onClose: () -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { vm.icons.setImage(app, it) }; onClose() }
    var packGrid by remember { mutableStateOf(false) }
    val pack = vm.icons.manager.pack
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(app.label) },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        text = {
            Column {
                if (!packGrid) {
                    Row(verticalAlignment = Alignment.CenterVertically) { AppIcon(vm, app, 48.dp, badge = false) }
                    SLink("Choose image…", "PNG, JPEG or WebP") { picker.launch(arrayOf("image/*")) }
                    if (pack != null) SLink("Choose from icon pack…") { packGrid = true }
                    SLink("Reset icon") { vm.icons.reset(app); onClose() }
                    SLink("Rename label…") { vm.renameApp = app; onClose() }
                    SLink("Reset label") { vm.setLabel(app, ""); onClose() }
                    SLink("Hide from Aethryon") { vm.hide(app); onClose() }
                } else if (pack != null) {
                    LazyVerticalGrid(GridCells.Fixed(5), Modifier.heightIn(max = 320.dp)) {
                        items(pack.names.take(400)) { n ->
                            val bmp by produceState<ImageBitmap?>(null, n) {
                                value = withContext(Dispatchers.IO) { try { pack.drawable(n)?.toBitmap(96, 96, Bitmap.Config.ARGB_8888)?.asImageBitmap() } catch (e: Exception) { null } }
                            }
                            Box(Modifier.size(52.dp).padding(2.dp).clickable { vm.icons.setFromPack(app, n); onClose() }) { bmp?.let { Image(it, n, Modifier.fillMaxSize()) } }
                        }
                    }
                }
            }
        }
    )
}

