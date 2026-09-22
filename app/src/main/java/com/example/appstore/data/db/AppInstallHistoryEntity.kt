package com.example.appstore.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "app_install_history")
data class AppInstallHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slug: String,
    val appName: String,
    val eventType: String, // "INSTALL", "UNINSTALL", "UPDATE"
    val version: String,
    val previousVersion: String? = null,
    val installTarget: String = "SANDBOX", // "SANDBOX" or "PHONE"
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "SUCCESS", // "SUCCESS", "FAILED"
    val details: String? = null
)

@Dao
interface AppInstallHistoryDao {
    @Query("SELECT * FROM app_install_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<AppInstallHistoryEntity>>

    @Query("SELECT * FROM app_install_history WHERE eventType = :eventType ORDER BY timestamp DESC")
    fun getHistoryByEventType(eventType: String): Flow<List<AppInstallHistoryEntity>>

    @Query("SELECT * FROM app_install_history WHERE slug = :slug ORDER BY timestamp DESC")
    fun getHistoryForApp(slug: String): Flow<List<AppInstallHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: AppInstallHistoryEntity)

    @Query("DELETE FROM app_install_history")
    suspend fun clearAllHistory()

    @Query("DELETE FROM app_install_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("SELECT COUNT(*) FROM app_install_history")
    suspend fun getHistoryCount(): Int
}
