package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val userId: String = "primary_user",
    val title: String,
    val subtitle: String,
    val category: String, // "EARNING", "WITHDRAWAL", "CONVERSION", "REFERRAL", "DAILY_BONUS"
    val pointsChange: Long = 0L,
    val cashChange: Double = 0.0,
    val status: String = "COMPLETED", // "COMPLETED", "PENDING", "PROCESSING", "REJECTED"
    val timestamp: Long = System.currentTimeMillis(),
    val referenceId: String
)
