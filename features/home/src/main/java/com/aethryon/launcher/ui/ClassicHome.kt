package com.aethryon.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.aethryon.launcher.domain.WidgetStyle
import com.aethryon.launcher.domain.GestureType
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aethryon.launcher.data.apps.AppInfo
import com.aethryon.launcher.data.db.Container
import com.aethryon.launcher.data.db.HomeItemEntity
import com.aethryon.launcher.data.db.ItemType
import com.aethryon.launcher.data.settings.LauncherSettings
import com.aethryon.launcher.domain.Workspace
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class DragState {
    var item by mutableStateOf<HomeItemEntity?>(null)
    var start by mutableStateOf(Offset.Zero)
    var delta by mutableStateOf(Offset.Zero)
    var size by mutableStateOf(IntSize.Zero)
    val center: Offset get() = start + delta + Offset(size.width / 2f, size.height / 2f)
    fun begin(i: HomeItemEntity, pos: Offset, s: IntSize) { item = i; start = pos; delta = Offset.Zero; size = s }
    fun clear() { item = null; delta = Offset.Zero }
}

@Composable
fun ClassicHome(vm: MainViewModel, s: LauncherSettings, header: (@Composable () -> Unit)? = null) {
    val items by vm.homeItems.collectAsStateWithLifecycle()
    val appMap by vm.appByKey.collectAsStateWithLifecycle()
    val pc = s.pageCount
    val loop = s.infiniteScroll && pc > 1
    val pagerState = key(loop) { rememberPagerState(initialPage = if (loop) pc * 500 else 0, pageCount = { if (loop) Int.MAX_VALUE else pc }) }
    val curLogical by remember(pc) { derivedStateOf { Math.floorMod(pagerState.currentPage, pc) } }
    val drag = remember { DragState() }
    val anim = LocalAnim.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var pagerBounds by remember { mutableStateOf(Rect.Zero) }
    var dockBounds by remember { mutableStateOf(Rect.Zero) }
    var removeBounds by remember { mutableStateOf(Rect.Zero) }
    var infoBounds by remember { mutableStateOf(Rect.Zero) }
    var uninstallBounds by remember { mutableStateOf(Rect.Zero) }

    LaunchedEffect(Unit) { vm.homePressed.collect { pagerState.animateScrollToPage(pagerState.currentPage - Math.floorMod(pagerState.currentPage, pc), animationSpec = anim.spec(300)) } }
    LaunchedEffect(Unit) {
        vm.pageCommands.collect { d ->
            val t = pagerState.currentPage + d
            if (loop || t in 0 until pc) pagerState.animateScrollToPage(t, animationSpec = anim.spec(300))
        }
    }
    LaunchedEffect(pagerState) { snapshotFlow { pagerState.currentPage }.collect { vm.currentPage = Math.floorMod(it, pc) } }

    val edge by remember {
        derivedStateOf {
            when {
                drag.item == null -> 0
                drag.center.x < pagerBounds.left + 48f -> -1
                drag.center.x > pagerBounds.right - 48f -> 1
                else -> 0
            }
        }
    }
    LaunchedEffect(edge, pagerState.currentPage) {
        if (edge != 0) {
            delay(600)
            val t = pagerState.currentPage + edge
            if (loop || t in 0 until pc) pagerState.animateScrollToPage(t, animationSpec = anim.spec(300))
        }
    }

    fun appOf(i: HomeItemEntity): AppInfo? = i.component?.let { appMap[it] }

    fun finishDrag() {
        val item = drag.item ?: return
        val moved = drag.delta.getDistance() > 16f
        val c = drag.center
        drag.clear()
        if (!moved) { vm.homeItemMenu = item; return }
        when {
            removeBounds.contains(c) -> vm.removeItem(item.id)
            infoBounds.contains(c) -> appOf(item)?.let { vm.openAppInfo(it) }
            uninstallBounds.contains(c) -> appOf(item)?.let { vm.uninstall(it) }
            dockBounds.contains(c) -> {
                val slot = ((c.x - dockBounds.left) / (dockBounds.width / s.dockSlots)).toInt().coerceIn(0, s.dockSlots - 1)
                vm.placeItem(item.id, Container.DOCK, 0, slot, 0)
            }
            pagerBounds.contains(c) -> {
                val cw = pagerBounds.width / s.cols
                val ch = pagerBounds.height / s.rows
                val x = ((c.x - pagerBounds.left) / cw).toInt().coerceIn(0, s.cols - 1)
                val y = ((c.y - pagerBounds.top) / ch).toInt().coerceIn(0, s.rows - 1)
                vm.placeItem(item.id, Container.DESKTOP, Math.floorMod(pagerState.currentPage, pc), x, y)
            }
        }
    }

    val ic by vm.iconCfg.collectAsStateWithLifecycle()
    val dockRow: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = ic.dockPadding.dp, vertical = 6.dp).height(84.dp)
                .clip(RoundedCornerShape(28.dp)).background(Color(ic.dockBg).copy(alpha = ic.dockAlpha / 100f))
                .onGloballyPositioned { dockBounds = it.boundsInRoot() }
        ) {
            repeat(s.dockSlots) { slot ->
                val item = items.firstOrNull { it.container == Container.DOCK && it.cellX == slot && it.parentId == null }
                if (item != null) HomeCell(vm, item, drag, s, items, appMap, ::finishDrag, Modifier.weight(1f).fillMaxHeight(), forceNoLabel = true,
                    iconDp = if (ic.dockIconDp > 0) ic.dockIconDp.dp else null)
                else Spacer(Modifier.weight(1f))
            }
        }
    }
    val blurHome = LocalTokens.current.blurHome
    Box(
        Modifier.fillMaxSize().background(LocalTokens.current.scrimBrush)
            .homeGestures(vm, s)
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            if (ic.dockTop) dockRow()
            if (s.searchPill && s.pillTop) SearchPill(vm, s)
            if (header != null) header() else if (s.atAGlance) AtAGlance(vm, s)
            Box(Modifier.weight(1f).padding(s.screenPaddingDp.dp)) {
                Box(Modifier.fillMaxSize().onGloballyPositioned { pagerBounds = it.boundsInRoot() }) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { pageIdx ->
                        val page = Math.floorMod(pageIdx, pc)
                        BoxWithConstraints(Modifier.fillMaxSize().pageEffect(pagerState, pageIdx, s.pageEffect)) {
                            val cellW = maxWidth / s.cols
                            val cellH = maxHeight / s.rows
                            Box(Modifier.fillMaxSize().emptySpaceGestures(vm))
                            if (s.showWidgetsOnHome) items.filter {
                                it.container == Container.DESKTOP && it.page == page && it.parentId == null &&
                                    (it.type == ItemType.WIDGET || it.type == ItemType.WIDGET_STACK) && !WidgetStyle.parse(it.extra).hidden
                            }.forEach { w ->
                                key(w.id) {
                                    Box(Modifier.offset(cellW * w.cellX, cellH * w.cellY).size(cellW * w.spanX, cellH * w.spanY)) {
                                        WidgetItem(vm, w, items, cellW * w.spanX, cellH * w.spanY, Modifier.fillMaxSize())
                                        if (vm.widgetEditId == w.id) WidgetEditOverlay(vm, w, cellW, cellH)
                                    }
                                }
                            }
                            items.filter { it.container == Container.DESKTOP && it.page == page && it.parentId == null && it.type != ItemType.WIDGET && it.type != ItemType.WIDGET_STACK }.forEach { item ->
                                key(item.id) {
                                    HomeCell(
                                        vm, item, drag, s, items, appMap, ::finishDrag,
                                        Modifier.offset(cellW * item.cellX, cellH * item.cellY).size(cellW, cellH)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            PageIndicator(s, curLogical) { target -> scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + (target - curLogical), animationSpec = anim.spec(300)) } }

            Text(
                "⌃", color = LocalTokens.current.homeText, fontSize = 22.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable { vm.overlay = Overlay.DRAWER }
                    .semantics { contentDescription = "Open app drawer" }.padding(vertical = 2.dp)
            )
            if (s.searchPill && !s.pillTop) SearchPill(vm, s)
            if (!ic.dockTop) dockRow()
        }

        if (drag.item != null) {
            Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DropZone("Remove", Modifier.weight(1f)) { removeBounds = it }
                DropZone("App info", Modifier.weight(1f)) { infoBounds = it }
                DropZone("Uninstall", Modifier.weight(1f)) { uninstallBounds = it }
            }
            val item = drag.item!!
            Box(
                Modifier.offset { IntOffset((drag.start.x + drag.delta.x).roundToInt(), (drag.start.y + drag.delta.y).roundToInt()) }
                    .size(with(density) { drag.size.width.toDp() }, with(density) { drag.size.height.toDp() })
            ) { ItemVisual(vm, item, s, items, appMap, false) }
        }
    }
}

@Composable
private fun DropZone(label: String, modifier: Modifier, onBounds: (Rect) -> Unit) {
    Box(
        modifier.height(52.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xAA000000))
            .onGloballyPositioned { onBounds(it.boundsInRoot()) },
        contentAlignment = Alignment.Center
    ) { Text(label, color = LocalTokens.current.homeText, fontSize = 14.sp) }
}

@Composable
private fun HomeCell(
    vm: MainViewModel, item: HomeItemEntity, drag: DragState, s: LauncherSettings,
    items: List<HomeItemEntity>, appMap: Map<String, AppInfo>, onEnd: () -> Unit,
    modifier: Modifier, forceNoLabel: Boolean = false, iconDp: Dp? = null
) {
    var pos by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val dragging = drag.item?.id == item.id
    val label = (if (item.type == ItemType.APP) item.component?.let { appMap[it]?.label } else item.title) ?: "Item"
    Box(
        modifier.onGloballyPositioned { pos = it.positionInRoot(); size = it.size }
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = androidx.compose.ui.semantics.Role.Button
                onClick(label = "Open") { vm.openItem(item); true }
                customActions = listOf(
                    androidx.compose.ui.semantics.CustomAccessibilityAction("Actions menu") { vm.homeItemMenu = item; true },
                    androidx.compose.ui.semantics.CustomAccessibilityAction("Remove from home screen") { vm.removeItem(item.id); true }
                )
            }
            .alpha(if (dragging) 0.25f else 1f)
            .pointerInput(item.id) { detectTapGestures(onTap = { vm.openItem(item) }) }
            .pointerInput(item.id) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -70f && drag.item == null)
                            vm.perform(if (item.type == ItemType.FOLDER) GestureType.FOLDER_SWIPE_UP else GestureType.ITEM_SWIPE_UP, item)
                    },
                    onDragCancel = { total = 0f }
                ) { _, dy -> total += dy }
            }
            .pointerInput(item.id, s.locked) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { if (!s.locked) { drag.begin(item, pos, size); vm.haptic.tryEmit(Unit) } else { vm.homeItemMenu = item } },
                    onDrag = { change, amount -> change.consume(); if (drag.item != null) drag.delta += amount },
                    onDragEnd = { onEnd() },
                    onDragCancel = { drag.clear() }
                )
            },
        contentAlignment = Alignment.Center
    ) { Box(Modifier.pressScale()) { ItemVisual(vm, item, s, items, appMap, !forceNoLabel && s.showLabels, iconDp) } }
}

@Composable
fun ItemVisual(vm: MainViewModel, item: HomeItemEntity, s: LauncherSettings, items: List<HomeItemEntity>, appMap: Map<String, AppInfo>, showLabel: Boolean, iconDp: Dp? = null) {
    val iconSize = iconDp ?: s.iconSizeDp.dp
    val ic by vm.iconCfg.collectAsStateWithLifecycle()
    when (item.type) {
        ItemType.APP -> {
            val app = item.component?.let { appMap[it] }
            if (app != null) Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(s.cellPaddingDp.dp)) {
                AppIcon(vm, app, iconSize)
                if (showLabel) LabelText(app.label, s.labelSizeSp, ic.labelBold, ic.labelCaps, s.labelLines)
            } else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(iconSize).clip(RoundedCornerShape(16.dp)).background(Color(0x66000000)), contentAlignment = Alignment.Center) { Text("?", color = LocalTokens.current.homeText) }
                if (showLabel) LabelText("Unavailable", s.labelSizeSp, ic.labelBold, ic.labelCaps, s.labelLines)
            }
        }
        ItemType.FOLDER -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(s.cellPaddingDp.dp)) {
            val kids = Workspace.folderChildren(items, item.id).mapNotNull { c -> c.component?.let { appMap[it] } }
            if (s.coverFolders && kids.isNotEmpty()) Box {
                AppIcon(vm, kids[0], iconSize)
                if (kids.size > 1) Text("+" + (kids.size - 1), color = Color.Black, fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.BottomEnd).background(Color(0xDDFFFFFF), CircleShape).padding(horizontal = 5.dp, vertical = 1.dp))
            } else FolderPreview(vm, kids, iconSize)
            if (showLabel) LabelText(item.title ?: "Folder", s.labelSizeSp, ic.labelBold, ic.labelCaps, s.labelLines)
        }
        else -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(s.cellPaddingDp.dp)) {
            Box(Modifier.size(iconSize).clip(RoundedCornerShape(16.dp)).background(Color(0xFF5B46C9)), contentAlignment = Alignment.Center) {
                Text((item.title ?: "?").take(1).uppercase(), color = LocalTokens.current.homeText, fontSize = 22.sp)
            }
            if (showLabel) LabelText(item.title ?: "", s.labelSizeSp, ic.labelBold, ic.labelCaps, s.labelLines)
        }
    }
}

@Composable
private fun LabelText(text: String, sp: Int, bold: Boolean, caps: Boolean, lines: Int) {
    Text(if (caps) text.uppercase() else text, color = LocalTokens.current.homeText, fontSize = (sp * LocalTokens.current.labelScale).sp,
        fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.Bold else null, maxLines = lines, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 3.dp))
}
