package com.aethryon.launcher

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aethryon.launcher.data.db.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseInstrumentedTest {
    private lateinit var db: AethryonDatabase

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AethryonDatabase::class.java).build()
    }
    @After fun close() { db.close() }

    private fun app(x: Int, y: Int) = HomeItemEntity(container = Container.DESKTOP, cellX = x, cellY = y, type = ItemType.APP, component = "p/c$x$y")

    @Test fun workspaceItemsRoundTrip() = runBlocking {
        val id = db.homeDao().insert(app(1, 2))
        val back = db.homeDao().getAll().single()
        assertEquals(id, back.id); assertEquals(1, back.cellX); assertEquals(2, back.cellY)
    }

    @Test fun folderDeleteRemovesChildrenOnly() = runBlocking {
        val f = db.homeDao().insert(HomeItemEntity(container = Container.DESKTOP, type = ItemType.FOLDER, title = "F"))
        db.homeDao().insert(HomeItemEntity(container = Container.FOLDER, parentId = f, type = ItemType.APP, component = "a/b"))
        val other = db.homeDao().insert(app(0, 0))
        db.homeDao().deleteWithChildren(f)
        assertEquals(listOf(other), db.homeDao().getAll().map { it.id })
    }

    @Test fun replaceAllIsAtomicSnapshotRestore() = runBlocking {
        db.homeDao().insert(app(0, 0)); db.homeDao().insert(app(1, 0))
        val snap = db.homeDao().getAll()
        db.homeDao().insert(app(2, 0))
        db.homeDao().replaceAll(snap)
        assertEquals(snap, db.homeDao().getAll())
    }

    @Test fun favoritesKeepOrderAndRemove() = runBlocking {
        db.favoriteDao().upsert(FavoriteEntity("b", 1)); db.favoriteDao().upsert(FavoriteEntity("a", 0))
        assertEquals(listOf("a", "b"), db.favoriteDao().getAll().map { it.key })
        db.favoriteDao().remove("a")
        assertEquals(listOf("b"), db.favoriteDao().getAll().map { it.key })
    }

    @Test fun categoriesDeleteAssignmentsToo() = runBlocking {
        val id = db.categoryDao().insert(CategoryEntity(name = "Work", position = 0))
        db.categoryDao().assign(AppCategoryEntity("a/b", id))
        db.categoryDao().deleteCategory(id)
        assertTrue(db.categoryDao().assignments().isEmpty()); assertTrue(db.categoryDao().categories().isEmpty())
    }

    @Test fun usageBucketsAccumulate() = runBlocking {
        db.usageDao().add("a/b", 9, 1); db.usageDao().add("a/b", 9, 2)
        assertEquals(3, db.usageDao().count("a/b", 9))
    }

    @Test fun v2TablesExist() = runBlocking {
        db.themeDao().insert(ThemeEntity(name = "t", mode = "DARK", config = "x"))
        db.profileDao().insert(ProfileEntity(name = "p", kind = "WORK", config = "y"))
        db.productivityDao().addNote(NoteEntity(text = "n", time = 1))
        assertEquals(1, db.themeDao().all().size); assertEquals(1, db.profileDao().all().size); assertEquals(1, db.productivityDao().notes().size)
    }
}
