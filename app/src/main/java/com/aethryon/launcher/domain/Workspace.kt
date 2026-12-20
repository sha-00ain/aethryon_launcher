package com.aethryon.launcher.domain

import com.aethryon.launcher.data.db.Container
import com.aethryon.launcher.data.db.HomeItemEntity
import kotlin.math.abs

/** Pure placement helpers for the shared workspace model (unit-testable). */
object Workspace {
    const val DOCK_SLOTS = 5

    fun occupant(
        items: List<HomeItemEntity>, container: String, page: Int, x: Int, y: Int, excludeId: Long = -1
    ): HomeItemEntity? = items.firstOrNull {
        it.id != excludeId && it.parentId == null && it.container == container &&
            (container == Container.DOCK || it.page == page) && it.cellX == x && it.cellY == y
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

    /** Returns (page, x, y) of the first free desktop cell. */
    fun firstFree(items: List<HomeItemEntity>, pages: Int, rows: Int, cols: Int, excludeId: Long = -1): Triple<Int, Int, Int>? {
        for (p in 0 until pages) for (cy in 0 until rows) for (cx in 0 until cols) {
            if (occupant(items, Container.DESKTOP, p, cx, cy, excludeId) == null) return Triple(p, cx, cy)
        }
        return null
    }

    fun freeDockSlot(items: List<HomeItemEntity>, near: Int, excludeId: Long = -1): Int? =
        (0 until DOCK_SLOTS).filter { occupant(items, Container.DOCK, 0, it, 0, excludeId) == null }
            .minByOrNull { abs(it - near) }

    fun folderChildren(items: List<HomeItemEntity>, folderId: Long) =
        items.filter { it.container == Container.FOLDER && it.parentId == folderId }
}
