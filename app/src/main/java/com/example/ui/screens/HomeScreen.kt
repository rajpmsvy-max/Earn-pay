package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AppConfigEntity
import com.example.data.models.TaskEntity
import com.example.data.models.TransactionEntity
import com.example.data.models.UserEntity
import com.example.data.repository.EarnPayRepository
import com.example.ui.EarnPayViewModel
import com.example.ui.Screen
import com.example.ui.components.AdMobBannerView
import com.example.ui.components.AdMobController
import com.example.ui.components.OfferLogoBadge
import com.example.ui.components.findActivity
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurpleDark

@Composable
fun HomeScreen(
    viewModel: EarnPayViewModel,
    user: UserEntity?,
    config: AppConfigEntity,
    tasks: List<TaskEntity>,
    transactions: List<TransactionEntity>,
    isConfigReady: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Complete Verified Tasks, Earn Rewards & Get Paid.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }

        item {
            HeroBalanceCard(
                user = user,
                minWithdrawalUsd = config.minimumWithdrawalUsd.coerceAtLeast(1.0),
                pointsPerDollar = config.pointsPerDollar.coerceAtLeast(100),
                onWithdrawClick = { viewModel.showWithdrawalSheet.value = true },
                onConvertClick = { viewModel.showConvertPointsDialog.value = true }
            )
        }

        // Quick Earning Hub Actions right at the top for instant access!
        item {
            Text(
                text = "Play, Spin & Earn Rewards",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            val todayKey = remember { EarnPayRepository.todayDayKey() }
            val spinsUsedToday = if (user?.lastSpinDayKey == todayKey) user.spinsUsedToday else 0
            val spinsLeft = (config.dailySpinLimit.coerceAtLeast(1) - spinsUsedToday).coerceAtLeast(0)
            QuickEarnGrid(
                config = config,
                spinsLeft = spinsLeft,
                onSpinClick = { viewModel.navigateTo(Screen.Spin) },
                onLeaderboardClick = { viewModel.navigateTo(Screen.Leaderboard) },
                onOfferwallClick = { viewModel.openOfferwall() },
                onSurveysClick = { viewModel.openSurveyWall() },
                onTasksClick = { viewModel.navigateToEarnCategory("ALL") },
                onWatchAdsClick = {
                    AdMobController.showRewardedAd(
                        activity = activity,
                        config = config,
                        onStatusMessage = { msg -> viewModel.showToast(msg) },
                        onRewardEarned = { tokens -> viewModel.onRealAdMobRewarded(tokens) }
                    )
                },
                onCampaignsClick = { viewModel.navigateTo(Screen.Campaigns) },
                onReferClick = { viewModel.navigateTo(Screen.Referral) }
            )
        }

        // Real Unity Ads / AdMob Banner
        item {
            AdMobBannerView(
                config = config,
                isOwner = user?.isOwner == true,
                isConfigReady = isConfigReady
            )
        }

        item {
            val todayKey = remember { EarnPayRepository.todayDayKey() }
            val spinsToday = if (user?.lastSpinDayKey == todayKey) user.spinsUsedToday else 0
            val adsToday = if (user?.lastAdDayKey == todayKey) user.dailyAdsWatchedToday else 0
            val claimedToday = user?.dailyMissionsClaimedDayKey == todayKey
            DailyMissionsCard(
                spinsToday = spinsToday,
                adsToday = adsToday,
                bonusCoins = config.dailyMissionBonusCoins.coerceAtLeast(1L),
                claimedToday = claimedToday,
                onSpinClick = { viewModel.navigateTo(Screen.Spin) },
                onClaimBonus = {
                    viewModel.claimDailyMissionBonus()
                    if (config.adsEnabled && config.popupAdsEnabled) {
                        AdMobController.showInterstitialWithCooldown(
                            activity = activity,
                            config = config,
                            cooldownMs = config.popupCooldownSeconds.coerceIn(15, 600) * 1000L
                        )
                    }
                }
            )
        }

        // Daily Promo Check-In only when enabled by Owner (non-cash Promo Tokens)
        if (config.dailyCheckInEnabled) {
            item {
                DailyPromoCheckInCard(
                    streak = user?.dailyCheckInStreak ?: 0,
                    promoTokens = config.dailyCheckInPromoTokens,
                    onClaim = {
                        viewModel.claimDailyPromoCheckIn()
                        if (config.adsEnabled && config.popupAdsEnabled) {
                            AdMobController.showInterstitialWithCooldown(
                                activity = activity,
                                config = config,
                                cooldownMs = config.popupCooldownSeconds.coerceIn(15, 600) * 1000L
                            )
                        }
                    }
                )
            }
        }

        if (user != null && user.phoneNumber.isBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PrimaryBlue.copy(alpha = 0.12f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.showEditProfileDialog.value = true }
                        .testTag("complete_phone_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Complete Your Profile",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Add your mobile number for faster payout verification & account safety.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PrimaryBlue
                        ) {
                            Text(
                                text = "Add Mobile",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SecurityPermissionsBanner(
                onClick = { viewModel.showPermissionsDialog.value = true }
            )
        }

        // Featured Available Tasks
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Featured Offers",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "See All",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryBlueLight,
                    modifier = Modifier.clickable { viewModel.navigateTo(Screen.Earn) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (tasks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { viewModel.navigateToEarnCategory("ADMOB") }
                ) {
                    Text(
                        text = "New offers are updated here regularly. Watch Unity Video Ads or claim your Daily Streak above while new offers arrive!",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tasks.take(3).forEach { task ->
                        HomeTaskItem(
                            task = task,
                            onClick = { viewModel.activeSponsoredTask.value = task }
                        )
                    }
                }
            }
        }

        // Recent Activity / Earnings Ticker
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Wallet History",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryBlueLight,
                    modifier = Modifier.clickable { viewModel.navigateTo(Screen.Wallet) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (transactions.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No transactions yet. Verified rewards and withdrawals will appear here.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    transactions.take(3).forEach { tx ->
                        HomeTransactionItem(tx = tx)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    user: UserEntity?,
    minWithdrawalUsd: Double,
    pointsPerDollar: Int,
    onWithdrawClick: () -> Unit,
    onConvertClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_balance_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(PrimaryBlue, PurpleAccent, PinkAccent)
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "AVAILABLE CASH BALANCE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.75f),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$${"%.2f".format(user?.cashBalance ?: 0.0)}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AmberGold.copy(alpha = 0.25f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Stars, contentDescription = null, tint = AmberGold, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${user?.adTokens ?: 0} Promo",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Stars, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("Coins ($pointsPerDollar = $1)", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
                            Text("${user?.totalPoints ?: 0} coins", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color.White.copy(alpha = 0.2f)))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("Lifetime Earned", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                            Text("$${"%.2f".format(user?.totalEarnings ?: 0.0)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val cashBal = user?.cashBalance ?: 0.0
                val cashoutProgress = (cashBal / minWithdrawalUsd).toFloat().coerceIn(0f, 1f)
                val remaining = (minWithdrawalUsd - cashBal).coerceAtLeast(0.0)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (remaining <= 0.0) {
                                "Cashout Unlocked! Ready to withdraw"
                            } else {
                                "Cashout Goal: $${"%.2f".format(remaining)} more to reach $${"%.2f".format(minWithdrawalUsd)}"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (remaining <= 0.0) EmeraldGreen else Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "${(cashoutProgress * 100).toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (remaining <= 0.0) EmeraldGreen else AmberGold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { cashoutProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (remaining <= 0.0) EmeraldGreen else AmberGold,
                        trackColor = Color.White.copy(alpha = 0.16f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onWithdrawClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("home_withdraw_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.LocalAtm, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Withdraw", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = onConvertClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("home_convert_points_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.CurrencyExchange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Convert Pts", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyPromoCheckInCard(
    streak: Int,
    promoTokens: Long,
    onClaim: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
        modifier = Modifier.fillMaxWidth().testTag("daily_streak_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(AmberGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Stars, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Daily Promo Check-In", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Streak: $streak/7 (+$promoTokens promo tokens)", fontSize = 11.sp, color = PrimaryBlueLight)
                    }
                }

                Button(
                    onClick = onClaim,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.Black),
                    modifier = Modifier.height(34.dp).testTag("claim_daily_streak_button")
                ) {
                    Text("Check In", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (day in 1..7) {
                    val isCompleted = day <= streak
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCompleted) EmeraldGreen else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCompleted) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            } else {
                                Text(
                                    text = "D$day",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMissionsCard(
    spinsToday: Int,
    adsToday: Int,
    bonusCoins: Long,
    claimedToday: Boolean,
    onSpinClick: () -> Unit,
    onClaimBonus: () -> Unit
) {
    val spinDone = spinsToday >= 1
    val adDone = adsToday >= 1
    val canClaim = spinDone && adDone && !claimedToday

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_missions_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(PurpleAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = PurpleAccent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Daily Fun Missions", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Unlock +$bonusCoins Bonus Coins daily", fontSize = 11.sp, color = EmeraldGreen, fontWeight = FontWeight.SemiBold)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (claimedToday) EmeraldGreen.copy(alpha = 0.16f) else AmberGold.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (claimedToday) "Completed" else "+$bonusCoins Coins",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (claimedToday) EmeraldGreen else AmberGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (spinDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (spinDone) EmeraldGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Spin Wheel 1 time (${spinsToday.coerceAtMost(1)}/1)", fontSize = 12.sp)
                }
                if (!spinDone) {
                    Text(
                        text = "Spin Now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue,
                        modifier = Modifier.clickable { onSpinClick() }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (adDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (adDone) EmeraldGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Watch 1 Video Ad (${adsToday.coerceAtMost(1)}/1)", fontSize = 12.sp)
            }

            Button(
                onClick = onClaimBonus,
                enabled = canClaim,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGreen,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("claim_daily_mission_button")
            ) {
                Text(
                    text = when {
                        claimedToday -> "Daily Mission Bonus Claimed!"
                        canClaim -> "Claim +$bonusCoins Bonus Coins"
                        else -> "Finish Spin & Video to Unlock Bonus"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun QuickEarnGrid(
    config: AppConfigEntity,
    spinsLeft: Int,
    onSpinClick: () -> Unit,
    onLeaderboardClick: () -> Unit,
    onOfferwallClick: () -> Unit,
    onSurveysClick: () -> Unit,
    onTasksClick: () -> Unit,
    onWatchAdsClick: () -> Unit,
    onCampaignsClick: () -> Unit,
    onReferClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickEarnItem(
                title = "Spin & Win",
                subtitle = "$spinsLeft spins left today",
                icon = Icons.Default.Casino,
                color = PinkAccent,
                onClick = onSpinClick,
                modifier = Modifier.weight(1f).testTag("quick_spin_win")
            )
            QuickEarnItem(
                title = "Leaderboard",
                subtitle = "Top Coin Champions",
                icon = Icons.Default.EmojiEvents,
                color = AmberGold,
                onClick = onLeaderboardClick,
                modifier = Modifier.weight(1f).testTag("quick_leaderboard")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickEarnItem(
                title = "App Offerwall",
                subtitle = if (config.offerwallEnabled && config.offerwallUrlTemplate.isNotBlank()) config.offerwallProviderName else "Explore CPA app offers",
                icon = Icons.Default.InstallMobile,
                color = PurpleAccent,
                onClick = onOfferwallClick,
                modifier = Modifier.weight(1f).testTag("quick_sponsored_apps")
            )
            QuickEarnItem(
                title = "Paid Surveys",
                subtitle = if (config.surveysEnabled && config.surveyWallUrlTemplate.isNotBlank()) config.surveyProviderName else "Share feedback & earn",
                icon = Icons.Default.Poll,
                color = CyanAccent,
                onClick = onSurveysClick,
                modifier = Modifier.weight(1f).testTag("quick_surveys")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickEarnItem(
                title = "Direct Offers",
                subtitle = "Verified app tasks",
                icon = Icons.Default.TaskAlt,
                color = PrimaryBlueLight,
                onClick = onTasksClick,
                modifier = Modifier.weight(1f).testTag("quick_daily_tasks")
            )
            QuickEarnItem(
                title = "Watch Ads",
                subtitle = "+${config.rewardedAdPromoTokens} Promo Tokens",
                icon = Icons.Default.OndemandVideo,
                color = AmberGold,
                onClick = onWatchAdsClick,
                modifier = Modifier.weight(1f).testTag("quick_watch_ads")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickEarnItem(
                title = "Promote App",
                subtitle = "Run CPA campaigns",
                icon = Icons.Default.Campaign,
                color = EmeraldGreen,
                onClick = onCampaignsClick,
                modifier = Modifier.weight(1f).testTag("quick_promote_app")
            )
            QuickEarnItem(
                title = "Refer & Earn",
                subtitle = if (config.referralBonusUsd > 0) "+$${"%.2f".format(config.referralBonusUsd)} / friend" else "Track friend invites",
                icon = Icons.Default.People,
                color = PinkAccent,
                onClick = onReferClick,
                modifier = Modifier.weight(1f).testTag("quick_refer_earn")
            )
        }
    }
}

@Composable
private fun QuickEarnItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(text = subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HomeTaskItem(
    task: TaskEntity,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                val isSurvey = task.category.equals("SURVEY", ignoreCase = true)
                OfferLogoBadge(
                    iconUrl = task.iconUrl,
                    category = task.category,
                    title = task.title,
                    size = 48.dp,
                    cornerRadius = 12.dp,
                    accentColor = if (isSurvey) CyanAccent else PurpleAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = task.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "${if (isSurvey) "Survey" else "App Offer"} • ${task.partner} • ${task.timeEstimate}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldGreen.copy(alpha = 0.15f)
            ) {
                Text(
                    text = if (task.rewardCash > 0) "+$${"%.2f".format(task.rewardCash)}" else "+${task.rewardPoints} pts",
                    color = EmeraldGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeTransactionItem(tx: TransactionEntity) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (tx.cashChange >= 0) EmeraldGreen.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (tx.cashChange >= 0) Icons.Default.TrendingUp else Icons.Default.LocalAtm,
                        contentDescription = null,
                        tint = if (tx.cashChange >= 0) EmeraldGreen else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(text = tx.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(text = tx.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (tx.cashChange >= 0) "+$${"%.2f".format(tx.cashChange)}" else "-$${"%.2f".format(-tx.cashChange)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (tx.cashChange >= 0) EmeraldGreen else MaterialTheme.colorScheme.error
                )
                Text(
                    text = tx.status,
                    fontSize = 10.sp,
                    color = if (tx.status == "COMPLETED") EmeraldGreen else AmberGold
                )
            }
        }
    }
}

@Composable
private fun SecurityPermissionsBanner(
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PrimaryBlue),
        border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("security_permissions_banner")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(CyanAccent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Account & Payout Security",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Notification alerts for withdrawal & offer approvals",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PrimaryBlue,
                modifier = Modifier.clip(RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = "Allow",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
