package com.aethryon.launcher.ui

import android.appwidget.AppWidgetHostView
import android.os.Bundle
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.aethryon.launcher.data.db.HomeItemEntity
import com.aethryon.launcher.data.db.ItemType
import com.aethryon.launcher.domain.WidgetStyle
import com.aethryon.launcher.domain.Workspace

/** Renders a widget or a widget stack with the per-widget padding/background/corner style applied. */
@Composable
fun WidgetItem(vm: MainViewModel, item: HomeItemEntity, items: List<HomeItemEntity>, w: Dp, h: Dp, modifier: Modifier) {
    val style = remember(item.extra) { WidgetStyle.parse(item.extra) }
    val iw = (w - style.padDp.dp * 2).coerceAtLeast(1.dp)
    val ih = (h - style.padDp.dp * 2).coerceAtLeast(1.dp)
    Box(
        modifier.padding(style.padDp.dp).clip(RoundedCornerShape(style.radiusDp.dp))
            .background(if (style.bg == 0L) Color.Transparent else Color(style.bg))
    ) {
        if (item.type == ItemType.WIDGET_STACK) StackView(vm, item, items, iw, ih)
        else HostedWidget(vm, item, item, iw, ih)
    }
}

@Composable
private fun StackView(vm: MainViewModel, stack: HomeItemEntity, items: List<HomeItemEntity>, w: Dp, h: Dp) {
    val members = Workspace.stackMembers(items, stack.id)
    if (members.isEmpty()) {
        Text("Empty stack", color = Color.White, modifier = Modifier.padding(8.dp).clickable { vm.homeItemMenu = stack })
        return
    }
    val idx = (stack.title?.toIntOrNull() ?: 0).coerceIn(0, members.lastIndex)
    val m = members[idx]
    Box(Modifier.fillMaxSize()) {
        key(m.id) { HostedWidget(vm, m, stack, w, h) }
        if (members.size > 1) Column(
            Modifier.align(Alignment.CenterEnd).padding(2.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x66000000)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("▲", color = Color.White, fontSize = 14.sp, modifier = Modifier.clickable { vm.cycleStack(stack.id, -1) }.padding(horizontal = 8.dp, vertical = 4.dp))
            members.indices.forEach { i -> Text(if (i == idx) "●" else "○", color = Color.White, fontSize = 8.sp) }
            Text("▼", color = Color.White, fontSize = 14.sp, modifier = Modifier.clickable { vm.cycleStack(stack.id, 1) }.padding(horizontal = 8.dp, vertical = 4.dp))
        }
    }
}

@Composable
fun HostedWidget(vm: MainViewModel, widgetItem: HomeItemEntity, menuItem: HomeItemEntity, w: Dp, h: Dp) {
    val id = widgetItem.widgetId
    val info = remember(id) { vm.widgets.info(id) }
    if (info == null) {
        Column(
            Modifier.fillMaxSize().background(Color(0x66000000)).padding(8.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Widget unavailable", color = Color.White, fontSize = 13.sp)
            Text("Its app was removed or the widget id was lost.", color = Color(0xCCFFFFFF), fontSize = 11.sp)
            Row {
                TextButton(onClick = { vm.rebindWidget(widgetItem) }) { Text("Rebind") }
                TextButton(onClick = { vm.removeItem(widgetItem.id) }) { Text("Remove") }
            }
        }
        return
    }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { c ->
            (vm.widgets.createView(c, id) ?: View(c)).also { v -> v.setOnLongClickListener { vm.homeItemMenu = menuItem; true } }
        },
        update = { v ->
            v.setOnLongClickListener { vm.homeItemMenu = menuItem; true }
            if (v is AppWidgetHostView) {
                val wi = w.value.toInt(); val hi = h.value.toInt()
                v.updateAppWidgetSize(Bundle(), wi, hi, wi, hi)
            }
        },
        onRelease = { v -> v.setOnLongClickListener(null) }
    )
}

/** Edit mode for a home widget: drag the box to move it, drag the corner handle to resize it. */
@Composable
fun WidgetEditOverlay(vm: MainViewModel, w: HomeItemEntity, cellW: Dp, cellH: Dp) {
    val density = LocalDensity.current
    val cwPx = with(density) { cellW.toPx() }
    val chPx = with(density) { cellH.toPx() }
    var move by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(Offset.Zero) }
    val primary = androidx.compose.material3.MaterialTheme.colorScheme.primary
    Box(
        Modifier.fillMaxSize().graphicsLayer { translationX = move.x; translationY = move.y }
            .border(2.dp, primary, RoundedCornerShape(8.dp)).background(primary.copy(alpha = 0.14f))
            .pointerInput(w.id, w.cellX, w.cellY, cwPx, chPx) {
                detectDragGestures(
                    onDragEnd = {
                        vm.moveWidgetTo(w.id, w.cellX + (move.x / cwPx).roundToInt(), w.cellY + (move.y / chPx).roundToInt())
                        move = Offset.Zero
                    },
                    onDragCancel = { move = Offset.Zero }
                ) { change, amount -> change.consume(); move += amount }
            },
        contentAlignment = Alignment.Center
    ) {
        Text("Drag to move", color = Color.White, fontSize = 12.sp, modifier = Modifier.background(Color(0x99000000), RoundedCornerShape(8.dp)).padding(6.dp))
        Text(
            "Done", color = Color.White, fontSize = 12.sp,
            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).background(primary, RoundedCornerShape(8.dp)).clickable { vm.widgetEditId = null }.padding(horizontal = 10.dp, vertical = 6.dp)
        )
        Box(
            Modifier.align(Alignment.BottomEnd).size(40.dp).background(primary, RoundedCornerShape(topStart = 14.dp))
                .pointerInput(w.id, w.spanX, w.spanY, cwPx, chPx) {
                    detectDragGestures(
                        onDragEnd = {
                            vm.resizeWidgetTo(w.id, w.spanX + (size.x / cwPx).roundToInt(), w.spanY + (size.y / chPx).roundToInt())
                            size = Offset.Zero
                        },
                        onDragCancel = { size = Offset.Zero }
                    ) { change, amount -> change.consume(); size += amount }
                },
            contentAlignment = Alignment.Center
        ) { Text("◢", color = Color.White, fontSize = 18.sp) }
    }
}
