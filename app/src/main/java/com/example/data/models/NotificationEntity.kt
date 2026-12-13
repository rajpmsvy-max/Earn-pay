package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String = "primary_user",
    val title: String,
    val message: String,
    val category: String, // "TASK", "SURVEY", "REFERRAL", "DAILY_BONUS", "WITHDRAWAL", "PROMOTION", "SYSTEM"
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
