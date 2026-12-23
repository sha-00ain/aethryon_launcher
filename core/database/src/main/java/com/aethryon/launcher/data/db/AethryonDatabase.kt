package com.aethryon.launcher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        HomeItemEntity::class, FavoriteEntity::class, HiddenAppEntity::class, AppLabelEntity::class,
        LaunchStatEntity::class, CategoryEntity::class, AppCategoryEntity::class, SearchHistoryEntity::class,
        SearchAliasEntity::class, SearchExcludedEntity::class, WebProviderEntity::class, AppOrderEntity::class,
        ThemeEntity::class, ProfileEntity::class, AppIconOverrideEntity::class, UsageBucketEntity::class,
        NoteEntity::class, ContactShortcutEntity::class, ActionCardEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AethryonDatabase : RoomDatabase() {
    abstract fun homeDao(): HomeItemDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun metaDao(): MetaDao
    abstract fun statsDao(): StatsDao
    abstract fun categoryDao(): CategoryDao
    abstract fun historyDao(): HistoryDao
    abstract fun searchDao(): SearchDao
    abstract fun orderDao(): OrderDao
    abstract fun themeDao(): ThemeDao
    abstract fun profileDao(): ProfileDao
    abstract fun iconOverrideDao(): IconOverrideDao
    abstract fun usageDao(): UsageDao
    abstract fun productivityDao(): ProductivityDao
}
