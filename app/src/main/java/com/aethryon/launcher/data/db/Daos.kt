package com.aethryon.launcher.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeItemDao {
    @Query("SELECT * FROM home_items ORDER BY id") fun observeAll(): Flow<List<HomeItemEntity>>
    @Query("SELECT * FROM home_items ORDER BY id") suspend fun getAll(): List<HomeItemEntity>
    @Insert suspend fun insert(e: HomeItemEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<HomeItemEntity>)
    @Update suspend fun update(e: HomeItemEntity)
    @Query("DELETE FROM home_items WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM home_items WHERE parentId = :id") suspend fun deleteChildren(id: Long)
    @Query("DELETE FROM home_items") suspend fun clear()

    @Transaction
    suspend fun replaceAll(list: List<HomeItemEntity>) {
        clear()
        insertAll(list)
    }

    @Transaction
    suspend fun deleteWithChildren(id: Long) {
        deleteChildren(id)
        delete(id)
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY position") fun observe(): Flow<List<FavoriteEntity>>
    @Query("SELECT * FROM favorites ORDER BY position") suspend fun getAll(): List<FavoriteEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: FavoriteEntity)
    @Query("DELETE FROM favorites WHERE `key` = :key") suspend fun remove(key: String)
    @Query("SELECT COUNT(*) FROM favorites") suspend fun count(): Int
}

@Dao
interface MetaDao {
    @Query("SELECT `key` FROM hidden_apps") fun observeHidden(): Flow<List<String>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun hide(e: HiddenAppEntity)
    @Query("DELETE FROM hidden_apps WHERE `key` = :key") suspend fun unhide(key: String)

    @Query("SELECT * FROM app_labels") fun observeLabels(): Flow<List<AppLabelEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun setLabel(e: AppLabelEntity)
    @Query("DELETE FROM app_labels WHERE `key` = :key") suspend fun clearLabel(key: String)
}

@Dao
interface StatsDao {
    @Query("SELECT * FROM launch_stats") fun observe(): Flow<List<LaunchStatEntity>>
    @Query("SELECT * FROM launch_stats WHERE `key` = :key") suspend fun get(key: String): LaunchStatEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: LaunchStatEntity)
    @Query("DELETE FROM launch_stats") suspend fun clear()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY position") fun observeCategories(): Flow<List<CategoryEntity>>
    @Query("SELECT * FROM app_categories") fun observeAssignments(): Flow<List<AppCategoryEntity>>
    @Insert suspend fun insert(e: CategoryEntity): Long
    @Update suspend fun update(e: CategoryEntity)
    @Query("DELETE FROM categories WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM app_categories WHERE categoryId = :id") suspend fun deleteAssignments(id: Long)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun assign(e: AppCategoryEntity)
    @Query("DELETE FROM app_categories WHERE `key` = :key AND categoryId = :categoryId")
    suspend fun unassign(key: String, categoryId: Long)
    @Query("SELECT COUNT(*) FROM categories") suspend fun count(): Int

    @Transaction
    suspend fun deleteCategory(id: Long) {
        deleteAssignments(id)
        delete(id)
    }
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM search_history ORDER BY time DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<SearchHistoryEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: SearchHistoryEntity)
    @Query("DELETE FROM search_history") suspend fun clear()
}

@Dao
interface SearchDao {
    @Query("SELECT * FROM search_aliases") fun observeAliases(): Flow<List<SearchAliasEntity>>
    @Query("SELECT * FROM search_aliases") suspend fun aliases(): List<SearchAliasEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun setAlias(e: SearchAliasEntity)
    @Query("DELETE FROM search_aliases WHERE alias = :alias") suspend fun deleteAlias(alias: String)

    @Query("SELECT `key` FROM search_excluded") fun observeExcluded(): Flow<List<String>>
    @Query("SELECT `key` FROM search_excluded") suspend fun excluded(): List<String>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun exclude(e: SearchExcludedEntity)
    @Query("DELETE FROM search_excluded WHERE `key` = :key") suspend fun include(key: String)

    @Query("SELECT * FROM web_providers ORDER BY id") fun observeProviders(): Flow<List<WebProviderEntity>>
    @Query("SELECT * FROM web_providers ORDER BY id") suspend fun providers(): List<WebProviderEntity>
    @Insert suspend fun addProvider(e: WebProviderEntity): Long
    @Query("DELETE FROM web_providers WHERE id = :id") suspend fun deleteProvider(id: Long)
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM app_order") fun observe(): Flow<List<AppOrderEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(list: List<AppOrderEntity>)
}
