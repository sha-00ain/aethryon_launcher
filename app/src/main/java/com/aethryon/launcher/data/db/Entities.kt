package com.aethryon.launcher.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

object Container {
    const val DESKTOP = "DESKTOP"
    const val DOCK = "DOCK"
    const val FOLDER = "FOLDER"
}

object ItemType {
    const val APP = "APP"
    const val FOLDER = "FOLDER"
    const val SHORTCUT = "SHORTCUT"
}

/** Single workspace table shared by every layout mode. */
@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val container: String,
    val page: Int = 0,
    val cellX: Int = 0,
    val cellY: Int = 0,
    val type: String,
    val component: String? = null,   // flattened ComponentName for APP
    val title: String? = null,       // folder name / shortcut title
    val parentId: Long? = null,      // folder id for FOLDER container
    val extra: String? = null        // url for website shortcuts
)

@Entity(tableName = "favorites")
data class FavoriteEntity(@PrimaryKey val key: String, val position: Int)

@Entity(tableName = "hidden_apps")
data class HiddenAppEntity(@PrimaryKey val key: String)

@Entity(tableName = "app_labels")
data class AppLabelEntity(@PrimaryKey val key: String, val label: String)

@Entity(tableName = "launch_stats")
data class LaunchStatEntity(@PrimaryKey val key: String, val count: Int, val lastLaunch: Long)

@Entity(tableName = "categories")
data class CategoryEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val position: Int)

@Entity(tableName = "app_categories", primaryKeys = ["key", "categoryId"])
data class AppCategoryEntity(val key: String, val categoryId: Long)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(@PrimaryKey val query: String, val time: Long)
