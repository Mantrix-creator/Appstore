package com.example.appstore.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "app_permissions")
data class AppPermissionEntity(
    @PrimaryKey val slug: String,
    val storageGranted: Boolean = true,
    val cameraGranted: Boolean = false,
    val networkGranted: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Dao
interface AppPermissionDao {
    @Query("SELECT * FROM app_permissions")
    fun getAllPermissions(): Flow<List<AppPermissionEntity>>

    @Query("SELECT * FROM app_permissions WHERE slug = :slug")
    suspend fun getPermissionForApp(slug: String): AppPermissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdatePermission(permission: AppPermissionEntity)

    @Query("DELETE FROM app_permissions WHERE slug = :slug")
    suspend fun deletePermission(slug: String)
}
