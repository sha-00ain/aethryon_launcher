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
    @Query("DELETE FROM favorites") suspend fun clearAll()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(l: List<FavoriteEntity>)
}

@Dao
interface MetaDao {
    @Query("SELECT `key` FROM hidden_apps") fun observeHidden(): Flow<List<String>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun hide(e: HiddenAppEntity)
    @Query("DELETE FROM hidden_apps WHERE `key` = :key") suspend fun unhide(key: String)

    @Query("SELECT * FROM app_labels") fun observeLabels(): Flow<List<AppLabelEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun setLabel(e: AppLabelEntity)
    @Query("DELETE FROM app_labels WHERE `key` = :key") suspend fun clearLabel(key: String)
    @Query("DELETE FROM app_labels") suspend fun clearLabels()
    @Query("DELETE FROM hidden_apps") suspend fun clearHidden()
    @Query("SELECT * FROM app_labels") suspend fun labels(): List<AppLabelEntity>
    @Query("SELECT `key` FROM hidden_apps") suspend fun hidden(): List<String>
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
    @Query("SELECT * FROM categories ORDER BY position") suspend fun categories(): List<CategoryEntity>
    @Query("SELECT * FROM app_categories") suspend fun assignments(): List<AppCategoryEntity>
    @Query("DELETE FROM categories") suspend fun clearCategories()
    @Query("DELETE FROM app_categories") suspend fun clearAssignments()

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
    @Query("DELETE FROM search_aliases") suspend fun clearAliases()
    @Query("DELETE FROM search_excluded") suspend fun clearExcluded()
    @Query("DELETE FROM web_providers") suspend fun clearProviders()
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM app_order") fun observe(): Flow<List<AppOrderEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(list: List<AppOrderEntity>)
    @Query("SELECT * FROM app_order") suspend fun all(): List<AppOrderEntity>
    @Query("DELETE FROM app_order") suspend fun clear()
}

@Dao
interface ThemeDao {
    @Query("SELECT * FROM themes ORDER BY id") fun observe(): Flow<List<ThemeEntity>>
    @Query("SELECT * FROM themes ORDER BY id") suspend fun all(): List<ThemeEntity>
    @Insert suspend fun insert(e: ThemeEntity): Long
    @Update suspend fun update(e: ThemeEntity)
    @Query("DELETE FROM themes WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM themes") suspend fun clear()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(l: List<ThemeEntity>)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id") fun observe(): Flow<List<ProfileEntity>>
    @Query("SELECT * FROM profiles ORDER BY id") suspend fun all(): List<ProfileEntity>
    @Query("SELECT * FROM profiles WHERE id = :id") suspend fun get(id: Long): ProfileEntity?
    @Insert suspend fun insert(e: ProfileEntity): Long
    @Update suspend fun update(e: ProfileEntity)
    @Query("DELETE FROM profiles WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM profiles") suspend fun clear()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(l: List<ProfileEntity>)
    @Query("UPDATE profiles SET isDefault = (id = :id)") suspend fun setDefault(id: Long)
}

@Dao
interface IconOverrideDao {
    @Query("SELECT * FROM icon_overrides") fun observe(): Flow<List<AppIconOverrideEntity>>
    @Query("SELECT * FROM icon_overrides") suspend fun all(): List<AppIconOverrideEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun set(e: AppIconOverrideEntity)
    @Query("DELETE FROM icon_overrides WHERE `key` = :key") suspend fun clear(key: String)
    @Query("DELETE FROM icon_overrides") suspend fun clearAll()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(l: List<AppIconOverrideEntity>)
}

@Dao
interface UsageDao {
    @Query("SELECT * FROM usage_buckets") fun observe(): Flow<List<UsageBucketEntity>>
    @Query("SELECT count FROM usage_buckets WHERE `key` = :key AND slot = :slot") suspend fun count(key: String, slot: Int): Int?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: UsageBucketEntity)
    @Query("DELETE FROM usage_buckets") suspend fun clear()

    @Transaction
    suspend fun add(key: String, slot: Int, delta: Int) {
        upsert(UsageBucketEntity(key, slot, (count(key, slot) ?: 0) + delta))
    }
}

@Dao
interface ProductivityDao {
    @Query("SELECT * FROM notes ORDER BY time DESC") fun observeNotes(): Flow<List<NoteEntity>>
    @Query("SELECT * FROM notes ORDER BY time DESC") suspend fun notes(): List<NoteEntity>
    @Insert suspend fun addNote(e: NoteEntity): Long
    @Query("DELETE FROM notes WHERE id = :id") suspend fun deleteNote(id: Long)
    @Query("DELETE FROM notes") suspend fun clearNotes()

    @Query("SELECT * FROM contact_shortcuts ORDER BY id") fun observeContacts(): Flow<List<ContactShortcutEntity>>
    @Query("SELECT * FROM contact_shortcuts ORDER BY id") suspend fun contacts(): List<ContactShortcutEntity>
    @Insert suspend fun addContact(e: ContactShortcutEntity): Long
    @Query("DELETE FROM contact_shortcuts WHERE id = :id") suspend fun deleteContact(id: Long)
    @Query("DELETE FROM contact_shortcuts") suspend fun clearContacts()

    @Query("SELECT * FROM action_cards ORDER BY id") fun observeCards(): Flow<List<ActionCardEntity>>
    @Query("SELECT * FROM action_cards ORDER BY id") suspend fun cards(): List<ActionCardEntity>
    @Insert suspend fun addCard(e: ActionCardEntity): Long
    @Query("DELETE FROM action_cards WHERE id = :id") suspend fun deleteCard(id: Long)
    @Query("DELETE FROM action_cards") suspend fun clearCards()
}
