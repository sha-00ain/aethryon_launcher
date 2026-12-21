package com.aethryon.launcher.ui

import android.appwidget.AppWidgetHostView
import android.os.Bundle
import android.view.View
import androidx.compose.foundation.background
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
