package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val postId: Int,
    val commenterName: String,
    val commenterAvatarSeed: Int,
    val commentText: String,
    val timestamp: Long
)
