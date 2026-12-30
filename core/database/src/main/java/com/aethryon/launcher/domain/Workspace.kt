package com.aethryon.launcher.domain

import com.aethryon.launcher.data.db.Container
import com.aethryon.launcher.data.db.HomeItemEntity
import kotlin.math.abs

/** Pure placement helpers for the shared workspace model (unit-testable). Items may span several cells. */
object Workspace {
    const val DOCK_SLOTS = 5

    fun occupant(
        items: List<HomeItemEntity>, container: String, page: Int, x: Int, y: Int, excludeId: Long = -1
    ): HomeItemEntity? = items.firstOrNull {
        it.id != excludeId && it.parentId == null && it.container == container &&
            (container == Container.DOCK || it.page == page) &&
            x >= it.cellX && x < it.cellX + it.spanX && y >= it.cellY && y < it.cellY + it.spanY
    }

    fun freeCellNear(
        items: List<HomeItemEntity>, page: Int, x: Int, y: Int, rows: Int, cols: Int, excludeId: Long = -1
    ): Pair<Int, Int>? {
        var best: Pair<Int, Int>? = null
        var bestD = Int.MAX_VALUE
        for (cy in 0 until rows) for (cx in 0 until cols) {
            if (occupant(items, Container.DESKTOP, page, cx, cy, excludeId) == null) {
                val d = abs(cx - x) + abs(cy - y)
                if (d < bestD) { bestD = d; best = cx to cy }
            }
        }
        return best
    }

    /** True when a spanX*spanY rectangle at (x,y) is inside the grid and free. */
    fun fits(
        items: List<HomeItemEntity>, page: Int, x: Int, y: Int, spanX: Int, spanY: Int,
        rows: Int, cols: Int, excludeId: Long = -1
    ): Boolean {
        if (x < 0 || y < 0 || x + spanX > cols || y + spanY > rows) return false
        for (cy in y until y + spanY) for (cx in x until x + spanX)
            if (occupant(items, Container.DESKTOP, page, cx, cy, excludeId) != null) return false
        return true
    }

    /** First free rectangle as (page, x, y). */
    fun firstFreeRect(
        items: List<HomeItemEntity>, startPage: Int, pages: Int, spanX: Int, spanY: Int,
        rows: Int, cols: Int, excludeId: Long = -1
    ): Triple<Int, Int, Int>? {
        val order = (startPage until pages) + (0 until startPage)
        for (p in order) for (cy in 0..(rows - spanY)) for (cx in 0..(cols - spanX))
            if (fits(items, p, cx, cy, spanX, spanY, rows, cols, excludeId)) return Triple(p, cx, cy)
        return null
    }

    /** Returns (page, x, y) of the first free desktop cell. */
    fun firstFree(items: List<HomeItemEntity>, pages: Int, rows: Int, cols: Int, excludeId: Long = -1): Triple<Int, Int, Int>? =
        firstFreeRect(items, 0, pages, 1, 1, rows, cols, excludeId)

    fun freeDockSlot(items: List<HomeItemEntity>, near: Int, excludeId: Long = -1, slots: Int = DOCK_SLOTS): Int? =
        (0 until slots).filter { occupant(items, Container.DOCK, 0, it, 0, excludeId) == null }
            .minByOrNull { abs(it - near) }

    fun folderChildren(items: List<HomeItemEntity>, folderId: Long) =
        items.filter { it.container == Container.FOLDER && it.parentId == folderId }

    fun stackMembers(items: List<HomeItemEntity>, stackId: Long) =
        items.filter { it.container == Container.STACK && it.parentId == stackId }.sortedBy { it.id }
}
