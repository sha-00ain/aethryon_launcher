package com.aethryon.launcher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        HomeItemEntity::class, FavoriteEntity::class, HiddenAppEntity::class, AppLabelEntity::class,
        LaunchStatEntity::class, CategoryEntity::class, AppCategoryEntity::class, SearchHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AethryonDatabase : RoomDatabase() {
    abstract fun homeDao(): HomeItemDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun metaDao(): MetaDao
    abstract fun statsDao(): StatsDao
    abstract fun categoryDao(): CategoryDao
    abstract fun historyDao(): HistoryDao
}
