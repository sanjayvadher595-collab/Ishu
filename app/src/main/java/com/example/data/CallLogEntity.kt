package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val opponentUsername: String,
    val isVideo: Boolean,
    val isIncoming: Boolean,
    val duration: String, // e.g. "01:24", "Missed", "Declined" or "No Connection"
    val timestamp: Long
)
