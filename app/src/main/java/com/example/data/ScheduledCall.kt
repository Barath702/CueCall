package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scheduled_calls")
data class ScheduledCall(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val contactName: String,
    val phoneNumber: String,
    val scheduledAt: Long,
    val repeatType: String, // "once", "daily", "weekly"
    val status: String // "pending", "fired", "cancelled"
)
