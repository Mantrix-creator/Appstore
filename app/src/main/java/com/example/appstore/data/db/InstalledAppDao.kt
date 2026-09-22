package com.example.appstore.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InstalledAppDao {
    @Query("SELECT * FROM installed_apps ORDER BY installedAt DESC")
    fun getAllInstalledApps(): Flow<List<InstalledAppEntity>>

    @Query("SELECT * FROM installed_apps ORDER BY installedAt DESC")
    suspend fun getAllInstalledAppsList(): List<InstalledAppEntity>

    @Query("SELECT * FROM installed_apps WHERE slug = :slug LIMIT 1")
    suspend fun getInstalledAppBySlug(slug: String): InstalledAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstalledApp(app: InstalledAppEntity)

    @Query("DELETE FROM installed_apps WHERE slug = :slug")
    suspend fun deleteInstalledApp(slug: String)
}
