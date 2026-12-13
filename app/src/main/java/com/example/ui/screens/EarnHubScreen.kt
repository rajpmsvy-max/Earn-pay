package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.AppConfigEntity
import com.example.data.models.TaskEntity
import com.example.data.models.TaskSubmissionEntity
import com.example.ui.EarnPayViewModel
import com.example.ui.Screen
import com.example.ui.components.AdMobBannerView
import com.example.ui.components.AdMobController
import com.example.ui.components.OfferLogoBadge
import com.example.ui.components.findActivity
import com.example.ui.components.launchOfferwallInCustomTabOrBrowser
import com.example.ui.components.resolvePartnerUrl
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.PurpleAccent

@Composable
fun EarnHubScreen(
    viewModel: EarnPayViewModel,
    config: AppConfigEntity,
    tasks: List<TaskEntity>,
    submissions: List<TaskSubmissionEntity> = emptyList(),
    isOwner: Boolean = false,
    userId: String = "",
    userEmail: String = "",
    isConfigReady: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val selectedCategory by viewModel.selectedEarnCategory.collectAsStateWithLifecycle()

    // NO BONUS / SPIN / LUCKY WHEEL!
    val categories = listOf(
        "ALL" to "All Offers",
        "SPONSORED" to "App Downloads",
        "SURVEY" to "Surveys",
        "ADMOB" to "Watch Ads"
    )

    val userSubmissions = remember(submissions, userId) {
        if (userId.isBlank()) submissions.take(3)
        else submissions.filter { it.userId == userId }.sortedByDescending { it.submittedAt }.take(3)
    }

    val filteredTasks = remember(selectedCategory, tasks) {
        if (selectedCategory == "ALL") tasks
        else tasks.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("earn_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Earn Money & Rewards",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Verified offers from Partner Offerwalls, Survey Networks & Direct Advertisers",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Category Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { (catKey, catLabel) ->
                    val isSelected = selectedCategory == catKey
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectedEarnCategory.value = catKey },
                        label = {
                            Text(
                                catLabel,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Vibrant Quick Spin Banner in All Offers
        if (selectedCategory == "ALL" && config.spinWheelEnabled) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(PrimaryBlue, PurpleAccent, PinkAccent)))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Daily Spin & Win", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text("Spin the wheel & watch 1 short ad to claim Coins", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.navigateTo(Screen.Spin) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PrimaryBlue),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text("Play", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Only show live, actually configured Partner Offerwalls & Surveys (no cluttered unconfigured cards!)
        val hasOfferwall = config.offerwallEnabled && config.offerwallUrlTemplate.isNotBlank()
        if ((selectedCategory == "ALL" || selectedCategory == "SPONSORED") && hasOfferwall) {
            item {
                PartnerIntegrationCard(
                    title = "${config.offerwallProviderName.ifBlank { "Partner" }} App Offerwall",
                    description = "Try featured apps & complete milestones. Rewards credit automatically after verification.",
                    badgeText = "Instant Wall",
                    accentColor = PurpleAccent,
                    icon = Icons.Default.InstallMobile,
                    buttonLabel = "Open App Offerwall",
                    onClick = { viewModel.openOfferwall() }
                )
            }
        }

        val hasOfferwall2 = config.offerwall2Enabled && config.offerwall2UrlTemplate.isNotBlank()
        if ((selectedCategory == "ALL" || selectedCategory == "SPONSORED") && hasOfferwall2) {
            item {
                PartnerIntegrationCard(
                    title = "${config.offerwall2ProviderName.ifBlank { "Bonus" }} Offerwall #2",
                    description = "More sponsored app tasks & micro-tasks for extra daily Coins.",
                    badgeText = "Partner #2",
                    accentColor = PrimaryBlueLight,
                    icon = Icons.Default.InstallMobile,
                    buttonLabel = "Open Offerwall #2",
                    onClick = { viewModel.openOfferwall2() }
                )
            }
        }

        val hasSurveys = config.surveysEnabled && config.surveyWallUrlTemplate.isNotBlank()
        if ((selectedCategory == "ALL" || selectedCategory == "SURVEY") && hasSurveys) {
            item {
                PartnerIntegrationCard(
                    title = "${config.surveyProviderName.ifBlank { "Partner" }} Paid Surveys",
                    description = "Share honest feedback in quick market surveys and earn USD cash.",
                    badgeText = "Live Surveys",
                    accentColor = CyanAccent,
                    icon = Icons.Default.Poll,
                    buttonLabel = "Start Surveys",
                    onClick = { viewModel.openSurveyWall() }
                )
            }
        }

        val hasSurvey2 = config.survey2Enabled && config.survey2UrlTemplate.isNotBlank()
        if ((selectedCategory == "ALL" || selectedCategory == "SURVEY") && hasSurvey2) {
            item {
                PartnerIntegrationCard(
                    title = "${config.survey2ProviderName.ifBlank { "Bonus" }} Surveys #2",
                    description = "Additional high-paying market research surveys.",
                    badgeText = "Survey #2",
                    accentColor = EmeraldGreen,
                    icon = Icons.Default.Poll,
                    buttonLabel = "Open Survey Wall #2",
                    onClick = { viewModel.openSurveyWall2() }
                )
            }
        }

        if (isOwner && !hasOfferwall && !hasSurveys) {
            item {
                OutlinedButton(
                    onClick = { viewModel.openOwnerPanel() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Owner: Manage Offerwalls & Surveys in Control Center", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (selectedCategory == "ALL" || selectedCategory == "ADMOB") {
            val isAdMob = config.adNetworkProvider.equals("ADMOB", ignoreCase = true)
            val isBoth = config.adNetworkProvider.equals("BOTH", ignoreCase = true)
            item {
                PartnerIntegrationCard(
                    title = when {
                        isAdMob -> "Google AdMob Rewarded Video"
                        isBoth -> "Unity + AdMob Rewarded Video"
                        else -> "Unity Ads Rewarded Video"
                    },
                    description = "Watch a real ${when {
                        isAdMob -> "AdMob"
                        isBoth -> "Unity Ads / AdMob"
                        else -> "Unity Ads"
                    }} video ad to earn +${config.rewardedAdPromoTokens} Promo Energy Tokens (non-cash, ad-policy compliant).",
                    badgeText = when {
                        config.useTestAds && isAdMob -> "Test Ad Mode"
                        config.useTestAds -> "Test Mode (1 Static Ad)"
                        isAdMob -> "Live AdMob"
                        isBoth -> "Live Dual Ads"
                        else -> "Live Unity Ads"
                    },
                    accentColor = AmberGold,
                    icon = Icons.Default.OndemandVideo,
                    buttonLabel = "Watch Ad (+${config.rewardedAdPromoTokens} Tokens)",
                    onClick = {
                        AdMobController.showRewardedAd(
                            activity = activity,
                            config = config,
                            onStatusMessage = { msg -> viewModel.showToast(msg) },
                            onRewardEarned = { tokens -> viewModel.onRealAdMobRewarded(tokens) }
                        )
                    }
                )
            }

            if (config.backupAdEnabled && config.backupAdUrl.isNotBlank()) {
                item {
                    val providerTitle = config.backupAdProviderName.ifBlank { "Monetag / Direct Ad" }
                    PartnerIntegrationCard(
                        title = "$providerTitle Bonus Ad",
                        description = "Open partner sponsored ad to earn +${config.rewardedAdPromoTokens} Promo Energy Tokens (works even when video fill is low).",
                        badgeText = "2nd Ad Network",
                        accentColor = EmeraldGreen,
                        icon = Icons.Default.OpenInNew,
                        buttonLabel = "Open Partner Ad (+${config.rewardedAdPromoTokens} Tokens)",
                        onClick = {
                            val finalUrl = resolvePartnerUrl(
                                rawTemplate = config.backupAdUrl,
                                userUid = userId,
                                userEmail = userEmail,
                                appId = config.surveyAppId
                            )
                            if (launchOfferwallInCustomTabOrBrowser(context, finalUrl)) {
                                viewModel.onBackupDirectAdOpened(config.rewardedAdPromoTokens)
                            } else {
                                viewModel.showToast("Could not open partner ad link.")
                            }
                        }
                    )
                }
            }
        }

        item {
            AdMobBannerView(
                config = config,
                isOwner = isOwner,
                isConfigReady = isConfigReady
            )
        }

        // Policy Notice
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberGold.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Verification Policy: Cash rewards are credited only after genuine offer proof review or partner postback. Video ads grant Promo Energy tokens only.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Direct Owner-Created Tasks Section
        item {
            Text(
                text = "Available Offers & Surveys (${filteredTasks.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (filteredTasks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No direct offers available in this filter right now. Try switching to All Offers or Watch Video Ads above!",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredTasks, key = { it.id }) { task ->
                EarnTaskCard(
                    task = task,
                    onActionClick = {
                        viewModel.activeSponsoredTask.value = task
                    }
                )
            }
        }

        if (userSubmissions.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Your Recent Proof Submissions",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(userSubmissions, key = { "sub_${it.id}" }) { sub ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.taskTitle, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("Proof: ${sub.proofNote}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val statusColor = when (sub.status) {
                            "APPROVED" -> EmeraldGreen
                            "REJECTED" -> MaterialTheme.colorScheme.error
                            else -> AmberGold
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = sub.status,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerIntegrationCard(
    title: String,
    description: String,
    badgeText: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                modifier = Modifier.fillMaxWidth().height(40.dp)
            ) {
                Text(buttonLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EarnTaskCard(
    task: TaskEntity,
    onActionClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
        modifier = Modifier.fillMaxWidth().testTag("task_card_${task.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    val isSurvey = task.category.equals("SURVEY", ignoreCase = true)
                    OfferLogoBadge(
                        iconUrl = task.iconUrl,
                        category = task.category,
                        title = task.title,
                        size = 54.dp,
                        cornerRadius = 14.dp,
                        accentColor = if (isSurvey) CyanAccent else PurpleAccent
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = task.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = (if (isSurvey) CyanAccent else PrimaryBlueLight).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (isSurvey) "Survey" else "App Offer",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSurvey) CyanAccent else PrimaryBlueLight,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${task.partner} • ${task.timeEstimate}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldGreen.copy(alpha = 0.15f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "+$${"%.2f".format(task.rewardCash)}",
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGreen,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${task.rewardPoints} pts",
                            fontSize = 10.sp,
                            color = EmeraldGreen.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = task.description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Proof Verified",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = Color.White),
                    modifier = Modifier.height(36.dp).testTag("task_action_button_${task.id}")
                ) {
                    Text(
                        text = "Start & Submit Proof",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
