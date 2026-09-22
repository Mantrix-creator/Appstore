package com.example.appstore.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "installed_apps")
data class InstalledAppEntity(
    @PrimaryKey val slug: String,
    val repo: String,
    val version: String,
    val installedAt: String,
    val binaryPath: String?,
    val installDir: String,
    val kind: String,
    val sha256: String?,
    val installTarget: String = "sandbox" // "sandbox" or "phone"
)
