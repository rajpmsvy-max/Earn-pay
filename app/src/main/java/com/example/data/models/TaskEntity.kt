package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "SPONSORED", // "SPONSORED", "SURVEY", "DAILY", "OTHER"
    val grossPayoutUsd: Double = 0.0,
    val ownerMarginPercent: Int = 40,
    val rewardPoints: Long = 0L,
    val rewardCash: Double = 0.0,
    val progress: Int = 0,
    val maxProgress: Int = 1,
    val isCompleted: Boolean = false,
    val isVerified: Boolean = true,
    val isActive: Boolean = true,
    val partner: String = "",
    val iconKey: String = "task",
    val iconUrl: String = "",
    val actionUrl: String = "",
    val timeEstimate: String = "2 mins",
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
