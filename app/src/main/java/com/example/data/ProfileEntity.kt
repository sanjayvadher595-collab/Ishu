package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1, // Only 1 local profile row
    val username: String = "creative_gramo",
    val displayName: String = "Gramo Maker",
    val bio: String = "📸 Crafting digital frames\n✨ Social media built offline-first with Jetpack Compose 🚀",
    val avatarSeed: Int = 42,
    val followersCount: Int = 1420,
    val followingCount: Int = 382
)
