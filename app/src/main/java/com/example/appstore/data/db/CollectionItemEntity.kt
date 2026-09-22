package com.example.appstore.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "collection_items",
    indices = [
        Index(value = ["collectionId", "appSlug"], unique = true),
        Index(value = ["collectionId"])
    ]
)
data class CollectionItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val collectionId: Long,
    val appSlug: String,
    val repo: String,
    val name: String,
    val tagline: String = "",
    val iconUrl: String? = null,
    val category: String = "tool",
    val stars: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)
