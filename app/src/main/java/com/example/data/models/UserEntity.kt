package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String = "",
    val email: String = "",
    val username: String = "",
    val phoneNumber: String = "",
    val uniqueUserId: String = "",
    val totalPoints: Long = 0L,
    val cashBalance: Double = 0.0,
    val totalEarnings: Double = 0.0,
    val adTokens: Long = 0L,
    val dailyCheckInStreak: Int = 0,
    val lastCheckInTimestamp: Long = 0L,
    val spinsUsedToday: Int = 0,
    val lastSpinDayKey: String = "",
    val dailyAdsWatchedToday: Int = 0,
    val lastAdDayKey: String = "",
    val dailyMissionsClaimedDayKey: String = "",
    val referralCode: String = "",
    val referredBy: String = "",
    val totalReferrals: Int = 0,
    val memberTier: String = "Standard",
    val isOwner: Boolean = false,
    val isRegistered: Boolean = false,
    val createdAt: Long = 0L
)
