package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "campaigns")
data class CampaignEntity(
    @PrimaryKey val id: String = "",
    val appName: String = "",
    val packageName: String = "",
    val playStoreUrl: String = "",
    val iconUrl: String = "",
    val description: String = "",
    val grossPayoutUsd: Double = 0.0,
    val ownerMarginPercent: Int = 40,
    val rewardPoints: Long = 0L,
    val rewardCash: Double = 0.0,
    val durationDays: Int = 14,
    val totalBudget: Double = 0.0,
    val spentBudget: Double = 0.0,
    val targetInstalls: Int = 0,
    val completedInstalls: Int = 0,
    val status: String = "ACTIVE", // "ACTIVE", "PAUSED", "COMPLETED"
    val instructions: String = "",
    val eligibility: String = "All Users (Android 8.0+)",
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
