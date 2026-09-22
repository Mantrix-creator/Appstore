package com.example.appstore.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_collections")
data class AppCollectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val iconName: String = "star", // star, favorite, security, rocket, terminal, code, work, palette
    val colorHex: Long = 0xFF4F46E5, // Default indigo color
    val isSystem: Boolean = false,
    val isGitHubStarredSync: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
