package com.example.data

import androidx.room.Entity

@Entity(tableName = "follows", primaryKeys = ["followerId", "followedUsername"])
data class FollowEntity(
    val followerId: Int = 1, // Current logged-in user's profile ID
    val followedUsername: String
)
