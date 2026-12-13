package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.models.UserEntity
import com.example.data.repository.EarnPayRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Earn & Pay", appName)
    }

    @Test
    fun `new user defaults have zero demo balance`() {
        val user = UserEntity()
        assertEquals(0L, user.totalPoints)
        assertEquals(0.0, user.cashBalance, 0.0001)
        assertEquals(0.0, user.totalEarnings, 0.0001)
        assertEquals(0L, user.adTokens)
        assertEquals(0, user.dailyCheckInStreak)
        assertEquals(0, user.totalReferrals)
        assertFalse(user.isOwner)
    }

    @Test
    fun `owner profit margin calculation splits gross payout accurately`() {
        val (userCash, ownerProfit, userPts) = EarnPayRepository.calculateUserShare(
            grossUsd = 2.00,
            marginPercent = 40,
            pointsPerDollar = 100
        )
        assertEquals(1.20, userCash, 0.001)
        assertEquals(0.80, ownerProfit, 0.001)
        assertEquals(120L, userPts)
    }
}
