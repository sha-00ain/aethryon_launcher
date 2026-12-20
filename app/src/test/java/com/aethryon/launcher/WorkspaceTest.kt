package com.aethryon.launcher

import com.aethryon.launcher.data.db.Container
import com.aethryon.launcher.data.db.HomeItemEntity
import com.aethryon.launcher.data.db.ItemType
import com.aethryon.launcher.domain.Workspace
import org.junit.Assert.*
import org.junit.Test

class WorkspaceTest {
    private fun app(id: Long, page: Int, x: Int, y: Int, container: String = Container.DESKTOP) =
        HomeItemEntity(id = id, container = container, page = page, cellX = x, cellY = y, type = ItemType.APP, component = "a/b$id")

    @Test fun occupantFound() {
        val items = listOf(app(1, 0, 1, 1))
        assertNotNull(Workspace.occupant(items, Container.DESKTOP, 0, 1, 1))
        assertNull(Workspace.occupant(items, Container.DESKTOP, 1, 1, 1))
        assertNull(Workspace.occupant(items, Container.DESKTOP, 0, 1, 1, excludeId = 1))
    }

    @Test fun firstFreeSkipsOccupied() {
        val items = listOf(app(1, 0, 0, 0), app(2, 0, 1, 0))
        assertEquals(Triple(0, 2, 0), Workspace.firstFree(items, 1, 2, 3))
    }

    @Test fun firstFreeMovesToNextPage() {
        val items = (0 until 4).map { app(it.toLong() + 1, 0, it % 2, it / 2) }
        assertEquals(Triple(1, 0, 0), Workspace.firstFree(items, 2, 2, 2))
    }

    @Test fun fullWorkspaceReturnsNull() {
        val items = (0 until 4).map { app(it.toLong() + 1, 0, it % 2, it / 2) }
        assertNull(Workspace.firstFree(items, 1, 2, 2))
    }

    @Test fun nearestFreeCell() {
        val items = listOf(app(1, 0, 1, 1))
        val spot = Workspace.freeCellNear(items, 0, 1, 1, 3, 3)!!
        assertEquals(1, Math.abs(spot.first - 1) + Math.abs(spot.second - 1))
    }

    @Test fun dockSlots() {
        val items = listOf(app(1, 0, 0, 0, Container.DOCK), app(2, 0, 1, 0, Container.DOCK))
        assertEquals(2, Workspace.freeDockSlot(items, 0))
    }
}
