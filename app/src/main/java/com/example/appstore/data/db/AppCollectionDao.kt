package com.example.appstore.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppCollectionDao {

    @Query("SELECT * FROM app_collections ORDER BY isSystem DESC, isGitHubStarredSync DESC, name ASC")
    fun getAllCollections(): Flow<List<AppCollectionEntity>>

    @Query("SELECT * FROM app_collections WHERE id = :collectionId LIMIT 1")
    suspend fun getCollectionById(collectionId: Long): AppCollectionEntity?

    @Query("SELECT * FROM app_collections WHERE isGitHubStarredSync = 1 LIMIT 1")
    suspend fun getGitHubStarredCollection(): AppCollectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: AppCollectionEntity): Long

    @Update
    suspend fun updateCollection(collection: AppCollectionEntity)

    @Query("DELETE FROM app_collections WHERE id = :collectionId AND isSystem = 0")
    suspend fun deleteCollection(collectionId: Long)

    @Query("SELECT * FROM collection_items WHERE collectionId = :collectionId ORDER BY addedAt DESC")
    fun getItemsForCollection(collectionId: Long): Flow<List<CollectionItemEntity>>

    @Query("SELECT * FROM collection_items WHERE collectionId = :collectionId ORDER BY addedAt DESC")
    suspend fun getItemsForCollectionSync(collectionId: Long): List<CollectionItemEntity>

    @Query("SELECT * FROM collection_items ORDER BY addedAt DESC")
    fun getAllItems(): Flow<List<CollectionItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: CollectionItemEntity): Long

    @Query("DELETE FROM collection_items WHERE collectionId = :collectionId AND appSlug = :appSlug")
    suspend fun removeItem(collectionId: Long, appSlug: String)

    @Query("DELETE FROM collection_items WHERE collectionId = :collectionId")
    suspend fun clearCollection(collectionId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM collection_items WHERE collectionId = :collectionId AND appSlug = :appSlug)")
    suspend fun isAppInCollection(collectionId: Long, appSlug: String): Boolean

    @Query("SELECT collectionId FROM collection_items WHERE appSlug = :appSlug")
    fun getCollectionIdsForApp(appSlug: String): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM collection_items WHERE collectionId = :collectionId")
    fun getItemCount(collectionId: Long): Flow<Int>
}
