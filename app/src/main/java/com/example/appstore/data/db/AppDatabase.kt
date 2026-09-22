package com.example.appstore.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        InstalledAppEntity::class,
        AppPermissionEntity::class,
        AppBatteryEntity::class,
        AppInstallHistoryEntity::class,
        AppCollectionEntity::class,
        CollectionItemEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun installedAppDao(): InstalledAppDao
    abstract fun appPermissionDao(): AppPermissionDao
    abstract fun appBatteryDao(): AppBatteryDao
    abstract fun appInstallHistoryDao(): AppInstallHistoryDao
    abstract fun appCollectionDao(): AppCollectionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "appstore_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
