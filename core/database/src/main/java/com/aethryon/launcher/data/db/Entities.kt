package com.aethryon.launcher.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

object Container {
    const val DESKTOP = "DESKTOP"
    const val DOCK = "DOCK"
    const val FOLDER = "FOLDER"
    const val PANEL = "PANEL"     // widget panel sections (page = section index)
    const val STACK = "STACK"     // widget stack members (parentId = stack id)
}

object ItemType {
    const val APP = "APP"
    const val FOLDER = "FOLDER"
    const val SHORTCUT = "SHORTCUT"
    const val WIDGET = "WIDGET"
    const val WIDGET_STACK = "WIDGET_STACK"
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
    val extra: String? = null,       // shortcut target, or widget style
    val spanX: Int = 1,
    val spanY: Int = 1,
    val widgetId: Int = -1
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

@Entity(tableName = "search_aliases")
data class SearchAliasEntity(@PrimaryKey val alias: String, val key: String)

@Entity(tableName = "search_excluded")
data class SearchExcludedEntity(@PrimaryKey val key: String)

@Entity(tableName = "web_providers")
data class WebProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val keyword: String = ""
)

@Entity(tableName = "app_order")
data class AppOrderEntity(@PrimaryKey val key: String, val position: Int)

@Entity(tableName = "themes")
data class ThemeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mode: String,
    val config: String
)

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: String,            // DEFAULT, WORK, STUDY, PERSONAL, MINIMAL, CUSTOM
    val isDefault: Boolean = false,
    val config: String
)

@Entity(tableName = "icon_overrides")
data class AppIconOverrideEntity(@PrimaryKey val key: String, val type: String, val value: String) // IMAGE | PACK

@Entity(tableName = "usage_buckets", primaryKeys = ["key", "slot"])
data class UsageBucketEntity(val key: String, val slot: Int, val count: Int)

@Entity(tableName = "notes")
data class NoteEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val text: String, val time: Long)

@Entity(tableName = "contact_shortcuts")
data class ContactShortcutEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val number: String)

@Entity(tableName = "action_cards")
data class ActionCardEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val action: String)
