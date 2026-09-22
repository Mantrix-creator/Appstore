package com.example.appstore.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "app_battery_profiles")
data class AppBatteryEntity(
    @PrimaryKey val slug: String,
    val optimizationMode: String = "OPTIMIZED", // OPTIMIZED, RESTRICTED, UNRESTRICTED
    val isDeepSleeping: Boolean = false,
    val foregroundSeconds: Long = 0,
    val backgroundSeconds: Long = 0,
    val wakeLockCount: Int = 0,
    val estimatedMahDrain: Double = 0.0,
    val lastActiveTimestamp: Long = System.currentTimeMillis()
)

@Dao
interface AppBatteryDao {
    @Query("SELECT * FROM app_battery_profiles")
    fun getAllBatteryProfiles(): Flow<List<AppBatteryEntity>>

    @Query("SELECT * FROM app_battery_profiles WHERE slug = :slug LIMIT 1")
    suspend fun getBatteryProfile(slug: String): AppBatteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: AppBatteryEntity)

    @Query("UPDATE app_battery_profiles SET optimizationMode = :mode WHERE slug = :slug")
    suspend fun updateOptimizationMode(slug: String, mode: String)

    @Query("UPDATE app_battery_profiles SET isDeepSleeping = :deepSleep WHERE slug = :slug")
    suspend fun updateDeepSleep(slug: String, deepSleep: Boolean)

    @Query("UPDATE app_battery_profiles SET optimizationMode = 'RESTRICTED', isDeepSleeping = 1")
    suspend fun optimizeAllApps()

    @Query("DELETE FROM app_battery_profiles WHERE slug = :slug")
    suspend fun deleteProfile(slug: String)
}
