package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val authorName: String,
    val authorSubtitle: String,
    val authorAvatarSeed: Int, // to generate distinct colorful vector avatars dynamically
    val caption: String,
    val timestamp: Long,
    val imageResName: String?, // "img_feed_travel_1781632206577", etc., or null for gradient text posts
    val filterType: String = "Original", // "Original", "Slush Pink", "Warm Amber", "Retro Cyan", "Noir"
    val backgroundGradientName: String? = null, // "Slush", "Orange", "Ocean", "Purple", "Neon" for neon graphics text posts
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val location: String? = null,
    val taggedUsers: String? = null,
    val viewsCount: Int = (10..500).random()
)
