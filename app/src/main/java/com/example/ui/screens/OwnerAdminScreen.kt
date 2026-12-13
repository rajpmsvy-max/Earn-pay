package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AppConfigEntity
import com.example.data.models.TaskEntity
import com.example.data.models.TaskSubmissionEntity
import com.example.data.models.WithdrawalEntity
import com.example.data.repository.EarnPayRepository
import com.example.ui.EarnPayViewModel
import com.example.ui.OfferwallLaunch
import com.example.ui.Screen
import com.example.ui.components.OfferLogoBadge
import com.example.ui.components.encodeImageUriToDataUrl
import com.example.ui.components.findActivity
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.PurpleAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OwnerAdminScreen(
    viewModel: EarnPayViewModel,
    config: AppConfigEntity,
    tasks: List<TaskEntity>,
    submissions: List<TaskSubmissionEntity>,
    withdrawals: List<WithdrawalEntity>,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Offers & Margin", "Survey & Offerwall", "Ads Setup", "Approvals")

    // Editable config fields synced from Firestore AppConfigEntity
    var marginText by remember(config.ownerProfitMarginPercent) { mutableStateOf(config.ownerProfitMarginPercent.toString()) }
    var pointsPerDollarText by remember(config.pointsPerDollar) { mutableStateOf(config.pointsPerDollar.toString()) }
    var minWithdrawalText by remember(config.minimumWithdrawalUsd) { mutableStateOf("%.2f".format(config.minimumWithdrawalUsd)) }
    var referralBonusText by remember(config.referralBonusUsd) { mutableStateOf("%.2f".format(config.referralBonusUsd)) }
    var dailyCheckInEnabled by remember(config.dailyCheckInEnabled) { mutableStateOf(config.dailyCheckInEnabled) }
    var dailyTokensText by remember(config.dailyCheckInPromoTokens) { mutableStateOf(config.dailyCheckInPromoTokens.toString()) }

    var surveysEnabled by remember(config.surveysEnabled) { mutableStateOf(config.surveysEnabled) }
    var surveyProvider by remember(config.surveyProviderName) { mutableStateOf(config.surveyProviderName) }
    var surveyAppId by remember(config.surveyAppId) { mutableStateOf(config.surveyAppId) }
    var surveyUrlTemplate by remember(config.surveyWallUrlTemplate) { mutableStateOf(config.surveyWallUrlTemplate) }

    var survey2Enabled by remember(config.survey2Enabled) { mutableStateOf(config.survey2Enabled) }
    var survey2Provider by remember(config.survey2ProviderName) { mutableStateOf(config.survey2ProviderName) }
    var survey2UrlTemplate by remember(config.survey2UrlTemplate) { mutableStateOf(config.survey2UrlTemplate) }

    var offerwallEnabled by remember(config.offerwallEnabled) { mutableStateOf(config.offerwallEnabled) }
    var offerwallProvider by remember(config.offerwallProviderName) { mutableStateOf(config.offerwallProviderName) }
    var offerwallUrlTemplate by remember(config.offerwallUrlTemplate) { mutableStateOf(config.offerwallUrlTemplate) }

    var offerwall2Enabled by remember(config.offerwall2Enabled) { mutableStateOf(config.offerwall2Enabled) }
    var offerwall2Provider by remember(config.offerwall2ProviderName) { mutableStateOf(config.offerwall2ProviderName) }
    var offerwall2UrlTemplate by remember(config.offerwall2UrlTemplate) { mutableStateOf(config.offerwall2UrlTemplate) }

    var spinWheelEnabled by remember(config.spinWheelEnabled) { mutableStateOf(config.spinWheelEnabled) }
    var dailySpinLimitText by remember(config.dailySpinLimit) { mutableStateOf(config.dailySpinLimit.toString()) }
    var requireAdBeforeSpin by remember(config.requireAdBeforeSpin) { mutableStateOf(config.requireAdBeforeSpin) }
    var requireAdToClaimSpin by remember(config.requireAdToClaimSpin) { mutableStateOf(config.requireAdToClaimSpin) }
    var spinSliceRewardsText by remember(config.spinSliceRewardsCsv) { mutableStateOf(config.spinSliceRewardsCsv) }
    var dailyMissionBonusText by remember(config.dailyMissionBonusCoins) { mutableStateOf(config.dailyMissionBonusCoins.toString()) }

    var adsEnabled by remember(config.adsEnabled) { mutableStateOf(config.adsEnabled) }
    var useTestAds by remember(config.useTestAds) { mutableStateOf(config.useTestAds) }
    var popupAdsEnabled by remember(config.popupAdsEnabled) { mutableStateOf(config.popupAdsEnabled) }
    var popupCooldownText by remember(config.popupCooldownSeconds) { mutableStateOf(config.popupCooldownSeconds.toString()) }
    var adNetworkProvider by remember(config.adNetworkProvider) { mutableStateOf(config.adNetworkProvider.ifBlank { "UNITY" }) }
    var unityGameId by remember(config.unityGameId) { mutableStateOf(config.unityGameId) }
    var unityBannerId by remember(config.unityBannerPlacementId) { mutableStateOf(config.unityBannerPlacementId) }
    var unityInterstitialId by remember(config.unityInterstitialPlacementId) { mutableStateOf(config.unityInterstitialPlacementId) }
    var unityRewardedId by remember(config.unityRewardedPlacementId) { mutableStateOf(config.unityRewardedPlacementId) }
    var admobBannerId by remember(config.admobBannerUnitId) { mutableStateOf(config.admobBannerUnitId) }
    var admobInterstitialId by remember(config.admobInterstitialUnitId) { mutableStateOf(config.admobInterstitialUnitId) }
    var admobRewardedId by remember(config.admobRewardedUnitId) { mutableStateOf(config.admobRewardedUnitId) }
    var rewardedTokensText by remember(config.rewardedAdPromoTokens) { mutableStateOf(config.rewardedAdPromoTokens.toString()) }
    var backupAdEnabled by remember(config.backupAdEnabled) { mutableStateOf(config.backupAdEnabled) }
    var backupAdProviderName by remember(config.backupAdProviderName) { mutableStateOf(config.backupAdProviderName) }
    var backupAdUrl by remember(config.backupAdUrl) { mutableStateOf(config.backupAdUrl) }
    var googleWebClientId by remember(config.googleWebClientId) { mutableStateOf(config.googleWebClientId) }
    var appDownloadUrl by remember(config.appDownloadUrl) { mutableStateOf(config.appDownloadUrl) }

    // Create Direct Offer state
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    var offerCategory by remember { mutableStateOf("SPONSORED") }
    var offerTitle by remember { mutableStateOf("") }
    var offerPartner by remember { mutableStateOf("") }
    var offerIconUrl by remember { mutableStateOf("") }
    var offerUrl by remember { mutableStateOf("") }
    var offerGrossText by remember { mutableStateOf("1.00") }
    var offerMarginText by remember(config.ownerProfitMarginPercent) { mutableStateOf(config.ownerProfitMarginPercent.toString()) }
    var offerTimeText by remember { mutableStateOf("3 mins") }
    var offerDesc by remember { mutableStateOf("") }
    var editingTaskIdForLogo by remember { mutableStateOf<String?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeImageUriToDataUrl(context, uri)
                }
                if (encoded != null) {
                    offerIconUrl = encoded
                    viewModel.showToast("Offer / Survey logo ready!")
                } else {
                    viewModel.showToast("Could not read selected image.")
                }
            }
        }
    }

    val existingTaskLogoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = editingTaskIdForLogo
        editingTaskIdForLogo = null
        if (uri != null && targetId != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeImageUriToDataUrl(context, uri)
                }
                if (encoded != null) {
                    viewModel.updateTaskIcon(targetId, encoded)
                } else {
                    viewModel.showToast("Could not read selected image.")
                }
            }
        }
    }

    fun saveAllConfig() {
        val updated = config.copy(
            ownerProfitMarginPercent = marginText.toIntOrNull()?.coerceIn(0, 95) ?: config.ownerProfitMarginPercent,
            pointsPerDollar = pointsPerDollarText.toIntOrNull()?.coerceIn(10, 50000) ?: config.pointsPerDollar,
            minimumWithdrawalUsd = minWithdrawalText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: config.minimumWithdrawalUsd,
            referralBonusUsd = referralBonusText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
            dailyCheckInEnabled = dailyCheckInEnabled,
            dailyCheckInPromoTokens = dailyTokensText.toLongOrNull()?.coerceAtLeast(0L) ?: 10L,
            surveysEnabled = surveysEnabled,
            surveyProviderName = surveyProvider.trim(),
            surveyAppId = surveyAppId.trim(),
            surveyWallUrlTemplate = surveyUrlTemplate.trim(),
            survey2Enabled = survey2Enabled,
            survey2ProviderName = survey2Provider.trim().ifBlank { "CPX Research" },
            survey2UrlTemplate = survey2UrlTemplate.trim(),
            offerwallEnabled = offerwallEnabled,
            offerwallProviderName = offerwallProvider.trim(),
            offerwallUrlTemplate = offerwallUrlTemplate.trim(),
            offerwall2Enabled = offerwall2Enabled,
            offerwall2ProviderName = offerwall2Provider.trim().ifBlank { "Notik" },
            offerwall2UrlTemplate = offerwall2UrlTemplate.trim(),
            spinWheelEnabled = spinWheelEnabled,
            dailySpinLimit = dailySpinLimitText.toIntOrNull()?.coerceIn(1, 50) ?: config.dailySpinLimit,
            requireAdBeforeSpin = requireAdBeforeSpin,
            requireAdToClaimSpin = requireAdToClaimSpin,
            spinSliceRewardsCsv = spinSliceRewardsText.trim().ifBlank { "1,2,3,5,8,10,12,20" },
            dailyMissionBonusCoins = dailyMissionBonusText.toLongOrNull()?.coerceIn(1L, 50L) ?: config.dailyMissionBonusCoins,
            adsEnabled = adsEnabled,
            useTestAds = useTestAds,
            popupAdsEnabled = popupAdsEnabled,
            popupCooldownSeconds = popupCooldownText.toIntOrNull()?.coerceIn(15, 600) ?: config.popupCooldownSeconds,
            adNetworkProvider = adNetworkProvider,
            unityGameId = unityGameId.trim(),
            unityBannerPlacementId = unityBannerId.trim(),
            unityInterstitialPlacementId = unityInterstitialId.trim(),
            unityRewardedPlacementId = unityRewardedId.trim(),
            admobBannerUnitId = admobBannerId.trim(),
            admobInterstitialUnitId = admobInterstitialId.trim(),
            admobRewardedUnitId = admobRewardedId.trim(),
            rewardedAdPromoTokens = rewardedTokensText.toLongOrNull()?.coerceAtLeast(1L) ?: 25L,
            backupAdEnabled = backupAdEnabled,
            backupAdProviderName = backupAdProviderName.trim().ifBlank { "Monetag / Direct Ad" },
            backupAdUrl = backupAdUrl.trim(),
            googleWebClientId = googleWebClientId.trim(),
            appDownloadUrl = appDownloadUrl.trim().ifBlank { EarnPayRepository.DEFAULT_APP_DOWNLOAD_URL }
        )
        viewModel.saveMonetizationConfig(updated)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("owner_admin_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.navigateTo(Screen.Profile) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Owner Control Center", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("Manage Profit Margin, Offerwalls, Surveys & Unity Ads", fontSize = 11.sp, color = PurpleAccent)
                    }
                }
            }
        }

        // Instant Quick Ad & Popup ON/OFF Card (always accessible right at top!)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quick Ad & Popup ON / OFF", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PrimaryBlue)
                        Button(
                            onClick = { saveAllConfig() },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("App Ads (Banner / Spin / Video)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto Popup Ads (Check-In / Missions)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Switch(checked = popupAdsEnabled, onCheckedChange = { popupAdsEnabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (useTestAds) "Test Ads Mode (ON = $0 Test Ad)" else "Real Live Ads (Test Mode OFF)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (useTestAds) AmberGold else EmeraldGreen
                        )
                        Switch(checked = useTestAds, onCheckedChange = { useTestAds = it })
                    }
                }
            }
        }

        item {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = PrimaryBlueLight,
                edgePadding = 4.dp,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // Global Margin & Economy Settings
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Profit Margin & Economy", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = marginText,
                                    onValueChange = { marginText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Your Margin %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = pointsPerDollarText,
                                    onValueChange = { pointsPerDollarText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Coins per $1 (1500)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = minWithdrawalText,
                                    onValueChange = { minWithdrawalText = it },
                                    label = { Text("Min Payout ($)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = referralBonusText,
                                    onValueChange = { referralBonusText = it },
                                    label = { Text("Referral ($)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Daily Promo Check-In", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Grants non-cash promo tokens daily", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = dailyCheckInEnabled, onCheckedChange = { dailyCheckInEnabled = it })
                            }
                            if (dailyCheckInEnabled) {
                                OutlinedTextField(
                                    value = dailyTokensText,
                                    onValueChange = { dailyTokensText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Check-In Promo Tokens") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                            Button(
                                onClick = { saveAllConfig() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text("Save Economy Settings", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Spin Wheel & Daily Missions Profit Controls
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Spin Wheel & Daily Missions", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("Control daily spins, ad triggers & coin slices", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = spinWheelEnabled, onCheckedChange = { spinWheelEnabled = it })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Show Ad on Start Spin", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Interstitial ad plays before wheel spins", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = requireAdBeforeSpin, onCheckedChange = { requireAdBeforeSpin = it })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Watch Video Ad to Claim Coins", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Coins credit ONLY after Rewarded Ad completes", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = requireAdToClaimSpin, onCheckedChange = { requireAdToClaimSpin = it })
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = dailySpinLimitText,
                                    onValueChange = { dailySpinLimitText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Spins / Day") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = dailyMissionBonusText,
                                    onValueChange = { dailyMissionBonusText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Mission Bonus") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }

                            OutlinedTextField(
                                value = spinSliceRewardsText,
                                onValueChange = { spinSliceRewardsText = it },
                                label = { Text("8 Wheel Coin Slices (CSV, max 50)") },
                                placeholder = { Text("1,2,3,5,8,10,12,20") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Button(
                                onClick = { saveAllConfig() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text("Save Spin & Mission Settings", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Publish New Direct App Download / CPA Offer
                item {
                    val grossVal = offerGrossText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val marginVal = offerMarginText.toIntOrNull()?.coerceIn(0, 95) ?: config.ownerProfitMarginPercent
                    val ptsRate = pointsPerDollarText.toIntOrNull()?.coerceAtLeast(10) ?: config.pointsPerDollar
                    val (userCash, ownerProfit, userPts) = EarnPayRepository.calculateUserShare(grossVal, marginVal, ptsRate)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Publish Direct Offer or Survey", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val isSurveyCat = offerCategory == "SURVEY"
                                Button(
                                    onClick = { offerCategory = "SPONSORED" },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (!isSurveyCat) PrimaryBlue else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (!isSurveyCat) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Text("App / CPA Offer", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { offerCategory = "SURVEY" },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSurveyCat) CyanAccent else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isSurveyCat) androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Text("Survey / Form", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedTextField(
                                value = offerTitle,
                                onValueChange = { offerTitle = it },
                                label = { Text("Offer Title *") },
                                placeholder = {
                                    Text(
                                        if (offerCategory == "SURVEY") "e.g. 2-Min Feedback Survey"
                                        else "e.g. Install & Register on Partner App"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = offerPartner,
                                onValueChange = { offerPartner = it },
                                label = { Text("Partner / Network Name") },
                                placeholder = { Text("e.g. Google Form / Monetag / Direct") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            // Offer / Survey Logo (URL or Gallery Picker)
                            Text(
                                text = "Offer / Survey Logo Image",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OfferLogoBadge(
                                    iconUrl = offerIconUrl,
                                    category = offerCategory,
                                    title = offerTitle.ifBlank { "Offer" },
                                    size = 54.dp,
                                    cornerRadius = 14.dp,
                                    accentColor = if (offerCategory == "SURVEY") CyanAccent else PurpleAccent
                                )
                                if (offerIconUrl.startsWith("data:image", ignoreCase = true)) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = PrimaryBlue.copy(alpha = 0.12f),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Logo image attached",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = PrimaryBlueLight,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { offerIconUrl = "" },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Clear Logo",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = offerIconUrl,
                                        onValueChange = { offerIconUrl = it },
                                        label = { Text("Logo URL (or Pick Photo)") },
                                        placeholder = { Text("https://.../logo.png") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                Button(
                                    onClick = {
                                        logoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("pick_offer_logo_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = "Pick Logo from Gallery",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Pick Logo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedTextField(
                                value = offerUrl,
                                onValueChange = { offerUrl = it },
                                label = { Text("CPA Tracking or Play Store URL *") },
                                placeholder = { Text("https://... (supports {uid})") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = offerGrossText,
                                    onValueChange = { offerGrossText = it },
                                    label = { Text("CPA Pays You ($)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = offerMarginText,
                                    onValueChange = { offerMarginText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Your Margin %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldGreen.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("User Gets", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("$${"%.2f".format(userCash)} ($userPts pts)", fontWeight = FontWeight.Bold, color = EmeraldGreen)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Your Profit", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("+$${"%.2f".format(ownerProfit)}", fontWeight = FontWeight.Bold, color = AmberGold)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = offerTimeText,
                                onValueChange = { offerTimeText = it },
                                label = { Text("Time Estimate") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = offerDesc,
                                onValueChange = { offerDesc = it },
                                label = { Text("Instructions for Users") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )

                            // Live Preview Card for Owner
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "LIVE USER CARD PREVIEW",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlueLight
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            OfferLogoBadge(
                                                iconUrl = offerIconUrl,
                                                category = offerCategory,
                                                title = offerTitle.ifBlank { "Offer Preview" },
                                                size = 48.dp,
                                                cornerRadius = 12.dp,
                                                accentColor = if (offerCategory == "SURVEY") CyanAccent else PurpleAccent
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = offerTitle.ifBlank {
                                                        if (offerCategory == "SURVEY") "Sample Survey Title" else "Sample App Offer Title"
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "${offerPartner.ifBlank { "Direct Partner" }} • ${offerTimeText.ifBlank { "3 mins" }}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = EmeraldGreen.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "+$${"%.2f".format(userCash)}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldGreen,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    viewModel.createOwnerTask(
                                        title = offerTitle,
                                        description = offerDesc,
                                        category = offerCategory,
                                        partner = offerPartner,
                                        actionUrl = offerUrl,
                                        grossPayoutUsd = grossVal,
                                        marginPercent = marginVal,
                                        timeEstimate = offerTimeText,
                                        iconUrl = offerIconUrl
                                    )
                                    offerTitle = ""
                                    offerPartner = ""
                                    offerIconUrl = ""
                                    offerUrl = ""
                                    offerDesc = ""
                                },
                                enabled = offerTitle.isNotBlank() && offerUrl.isNotBlank() && grossVal > 0.0,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Publish Live Offer", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    Text("Live Published Offers (${tasks.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                items(tasks, key = { it.id }) { task ->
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
                            OfferLogoBadge(
                                iconUrl = task.iconUrl,
                                category = task.category,
                                title = task.title,
                                size = 44.dp,
                                cornerRadius = 11.dp,
                                accentColor = if (task.category == "SURVEY") CyanAccent else PurpleAccent
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(task.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (task.category == "SURVEY") CyanAccent.copy(alpha = 0.16f) else PrimaryBlue.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = if (task.category == "SURVEY") "SURVEY" else "OFFER",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (task.category == "SURVEY") CyanAccent else PrimaryBlueLight,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    "Gross: $${"%.2f".format(task.grossPayoutUsd)} | Margin: ${task.ownerMarginPercent}% | User: $${"%.2f".format(task.rewardCash)}",
                                    fontSize = 11.sp,
                                    color = PrimaryBlueLight
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingTaskIdForLogo = task.id
                                    existingTaskLogoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) {
                                Icon(
                                    Icons.Default.AddPhotoAlternate,
                                    contentDescription = "Add or Change Logo",
                                    tint = CyanAccent
                                )
                            }
                            IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Offer", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            1 -> {
                // Survey Wall & Offerwall Setup
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Paid Survey Wall", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Switch(checked = surveysEnabled, onCheckedChange = { surveysEnabled = it })
                            }
                            OutlinedTextField(
                                value = surveyProvider,
                                onValueChange = { surveyProvider = it },
                                label = { Text("Survey Network (e.g. CPX Research, BitLabs)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = surveyAppId,
                                onValueChange = { surveyAppId = it },
                                label = { Text("Publisher App ID") },
                                placeholder = { Text("From your CPX / BitLabs dashboard") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = surveyUrlTemplate,
                                onValueChange = { surveyUrlTemplate = it },
                                label = { Text("Survey Wall URL Template") },
                                placeholder = { Text("https://offers.cpx-research.com/index.php?app_id={app_id}&ext_user_id={uid}") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            if (surveyUrlTemplate.isNotBlank() && !surveysEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AmberGold.copy(alpha = 0.16f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Switch is OFF! Turn ON the Paid Survey Wall switch above and tap Save so users can open this link.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmberGold,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            if (surveyUrlTemplate.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.activeOfferwallDialog.value = OfferwallLaunch(
                                            title = "${surveyProvider.ifBlank { "Partner" }} Surveys (Test)",
                                            providerName = surveyProvider.ifBlank { "Partner" },
                                            urlTemplate = surveyUrlTemplate,
                                            appId = surveyAppId,
                                            isSurvey = true
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(42.dp)
                                ) {
                                    Text("Test Survey Link (Custom Tab)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("App Download Offerwall (CPA)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Switch(checked = offerwallEnabled, onCheckedChange = { offerwallEnabled = it })
                            }
                            OutlinedTextField(
                                value = offerwallProvider,
                                onValueChange = { offerwallProvider = it },
                                label = { Text("Offerwall Network (e.g. RewardTym, Notik, Lootably)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = offerwallUrlTemplate,
                                onValueChange = { offerwallUrlTemplate = it },
                                label = { Text("Offerwall URL Template (with {uid} or {user_id})") },
                                placeholder = { Text("https://rewardtym.online/...?user_id={uid}") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            if (offerwallUrlTemplate.isNotBlank() && !offerwallEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AmberGold.copy(alpha = 0.16f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Switch is OFF! Turn ON the App Offerwall switch above and tap Save so users can open RewardTym / Offerwall.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmberGold,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            if (offerwallUrlTemplate.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.activeOfferwallDialog.value = OfferwallLaunch(
                                            title = "${offerwallProvider.ifBlank { "Partner" }} Offerwall (Test)",
                                            providerName = offerwallProvider.ifBlank { "Partner" },
                                            urlTemplate = offerwallUrlTemplate,
                                            appId = surveyAppId,
                                            isSurvey = false
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(42.dp)
                                ) {
                                    Text("Test Offerwall Link (Custom Tab)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CyanAccent.copy(alpha = 0.10f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Links launch cleanly in branded Chrome Custom Tabs with automatic {uid} tracking. If TheoremReach/BitLabs reject pre-Play-Store apps, use RewardTym, TimeWall, Lootably, Notik, or Direct Offers.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Button(
                                onClick = { saveAllConfig() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Save Primary Partner Settings", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Backup Survey Network #2 (CPX Research / BitLabs)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Backup Survey / Micro-Tasks #2 (TimeWall / TheoremReach)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Switch(checked = survey2Enabled, onCheckedChange = { survey2Enabled = it })
                            }
                            OutlinedTextField(
                                value = survey2Provider,
                                onValueChange = { survey2Provider = it },
                                label = { Text("Network #2 Name") },
                                placeholder = { Text("TimeWall / TheoremReach / Wannads") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = survey2UrlTemplate,
                                onValueChange = { survey2UrlTemplate = it },
                                label = { Text("Network #2 URL Template ({uid})") },
                                placeholder = { Text("https://timewall.io/users/login?oid=YOUR_OID&uid={uid}") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                        }
                    }
                }

                // Backup App Offerwall #2 (Notik / Lootably)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Backup Offerwall #2 (ayeT-Studios / Lootably)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Switch(checked = offerwall2Enabled, onCheckedChange = { offerwall2Enabled = it })
                            }
                            OutlinedTextField(
                                value = offerwall2Provider,
                                onValueChange = { offerwall2Provider = it },
                                label = { Text("Offerwall #2 Network Name") },
                                placeholder = { Text("ayeT-Studios or Lootably") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = offerwall2UrlTemplate,
                                onValueChange = { offerwall2UrlTemplate = it },
                                label = { Text("Offerwall #2 URL Template ({uid})") },
                                placeholder = { Text("https://wall.lootably.com/?placementID=YOUR_ID&sid={uid}") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            Button(
                                onClick = { saveAllConfig() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Save All Survey & Offerwall Settings", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            2 -> {
                // Unity Ads / Google AdMob & Google Sign-In Configuration
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Ads SDK Controls (Unity Ads / AdMob / Dual)", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                            // Ad Network Provider Switcher (3-way)
                            val isAdMobOnly = adNetworkProvider.equals("ADMOB", ignoreCase = true)
                            val isBoth = adNetworkProvider.equals("BOTH", ignoreCase = true)
                            val isUnityOnly = !isAdMobOnly && !isBoth
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Button(
                                    onClick = { adNetworkProvider = "UNITY" },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isUnityOnly) PrimaryBlue else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isUnityOnly) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Text("Unity Ads", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                }
                                Button(
                                    onClick = { adNetworkProvider = "ADMOB" },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isAdMobOnly) PrimaryBlue else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isAdMobOnly) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Text("AdMob", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                }
                                Button(
                                    onClick = { adNetworkProvider = "BOTH" },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isBoth) PrimaryBlue else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isBoth) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Text("Unity+AdMob", fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Enable App Ads", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("Banner, Interstitial, and Rewarded ads", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Use Official Test Ads", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        text = "OFF = Live Real Ads (multiple rotating ads & real earnings). ON = Only 1 Static Test Ad ($0).",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = useTestAds, onCheckedChange = { useTestAds = it })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auto Popup Interstitial Ads", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = CyanAccent)
                                    Text(
                                        text = "Show full-screen popup ads after Daily Check-In, Missions & Offer proof submissions (easy ON/OFF anytime).",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = popupAdsEnabled, onCheckedChange = { popupAdsEnabled = it })
                            }

                            if (popupAdsEnabled) {
                                OutlinedTextField(
                                    value = popupCooldownText,
                                    onValueChange = { popupCooldownText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Popup Cooldown (Seconds, 15–600)") },
                                    placeholder = { Text("90") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            if (!isAdMobOnly) {
                                OutlinedTextField(
                                    value = unityGameId,
                                    onValueChange = { unityGameId = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Unity Game ID (Android)") },
                                    placeholder = { Text("800450300") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = unityBannerId,
                                    onValueChange = { unityBannerId = it },
                                    label = { Text("Unity Banner Placement ID") },
                                    placeholder = { Text("BP_Banner_Android") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = unityInterstitialId,
                                    onValueChange = { unityInterstitialId = it },
                                    label = { Text("Unity Interstitial Placement ID") },
                                    placeholder = { Text("BP_Interstitial_Android") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = unityRewardedId,
                                    onValueChange = { unityRewardedId = it },
                                    label = { Text("Unity Rewarded Placement ID") },
                                    placeholder = { Text("BP_Rewarded_Android") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            if (!isUnityOnly) {
                                OutlinedTextField(
                                    value = admobBannerId,
                                    onValueChange = { admobBannerId = it },
                                    label = { Text("Live AdMob Banner Ad Unit ID") },
                                    placeholder = { Text("ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = admobInterstitialId,
                                    onValueChange = { admobInterstitialId = it },
                                    label = { Text("Live AdMob Interstitial Ad Unit ID") },
                                    placeholder = { Text("ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = admobRewardedId,
                                    onValueChange = { admobRewardedId = it },
                                    label = { Text("Live AdMob Rewarded Ad Unit ID") },
                                    placeholder = { Text("ca-app-pub-XXXXXXXXXXXXXXXX/XXXXXXXXXX") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            OutlinedTextField(
                                value = rewardedTokensText,
                                onValueChange = { rewardedTokensText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Promo Tokens per Rewarded Ad") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            androidx.compose.material3.HorizontalDivider(color = DarkSurfaceBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("2nd Ad Network: Backup Direct Ad", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = CyanAccent)
                                    Text(
                                        text = "Show Monetag / Adsterra Smartlink alongside Unity Ads (instant approval, no AdMob required)",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = backupAdEnabled, onCheckedChange = { backupAdEnabled = it })
                            }

                            if (backupAdEnabled) {
                                OutlinedTextField(
                                    value = backupAdProviderName,
                                    onValueChange = { backupAdProviderName = it },
                                    label = { Text("2nd Ad Network Name") },
                                    placeholder = { Text("Monetag / Adsterra") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = backupAdUrl,
                                    onValueChange = { backupAdUrl = it },
                                    label = { Text("Direct Ad / Smartlink URL") },
                                    placeholder = { Text("https://your-smartlink.com/?subid={uid}") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }

                            OutlinedTextField(
                                value = googleWebClientId,
                                onValueChange = { googleWebClientId = it },
                                label = { Text("Firebase Google Web Client ID (Optional)") },
                                placeholder = { Text("From Google Cloud / Firebase OAuth") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = appDownloadUrl,
                                onValueChange = { appDownloadUrl = it },
                                label = { Text("App Share / Download URL") },
                                placeholder = { Text(EarnPayRepository.DEFAULT_APP_DOWNLOAD_URL) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (useTestAds) AmberGold.copy(alpha = 0.14f) else EmeraldGreen.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (useTestAds) {
                                        "TEST MODE IS ON: Unity SDK serves ONLY 1 static test ad ($0 revenue). Turn OFF 'Use Official Test Ads', tap Save below, and close & reopen the app to see multiple real ads!"
                                    } else {
                                        "LIVE ADS ACTIVE: Multiple real advertisers rotate on Unity Ads" +
                                            (if (isBoth) " + AdMob fallback" else "") +
                                            (if (popupAdsEnabled) " + Auto Popup (${popupCooldownText.ifBlank { "60" }}s cooldown)" else "") +
                                            (if (backupAdEnabled && backupAdUrl.isNotBlank()) " + ${backupAdProviderName.ifBlank { "2nd Ad Network" }}" else "") +
                                            "."
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (useTestAds) AmberGold else EmeraldGreen,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CyanAccent.copy(alpha = 0.10f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Popup Ads Guide: Turn ON 'Auto Popup Interstitial Ads' above and fill Unity Interstitial ID (BP_Interstitial_Android) or AdMob Interstitial ID. For instant approval without AdMob, paste Monetag/Adsterra Direct Smartlink in '2nd Ad Network' above.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val testCfg = config.copy(
                                            adsEnabled = adsEnabled,
                                            useTestAds = useTestAds,
                                            adNetworkProvider = adNetworkProvider,
                                            unityGameId = unityGameId.trim(),
                                            unityBannerPlacementId = unityBannerId.trim(),
                                            unityInterstitialPlacementId = unityInterstitialId.trim(),
                                            unityRewardedPlacementId = unityRewardedId.trim(),
                                            admobBannerUnitId = admobBannerId.trim(),
                                            admobInterstitialUnitId = admobInterstitialId.trim(),
                                            admobRewardedUnitId = admobRewardedId.trim()
                                        )
                                        com.example.ui.components.AdMobController.showRewardedAd(
                                            activity = activity,
                                            config = testCfg,
                                            onStatusMessage = { msg -> viewModel.showToast(msg) },
                                            onRewardEarned = { tokens -> viewModel.onRealAdMobRewarded(tokens) }
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Text("Test Rewarded", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val testCfg = config.copy(
                                            adsEnabled = adsEnabled,
                                            useTestAds = useTestAds,
                                            adNetworkProvider = adNetworkProvider,
                                            unityGameId = unityGameId.trim(),
                                            unityBannerPlacementId = unityBannerId.trim(),
                                            unityInterstitialPlacementId = unityInterstitialId.trim(),
                                            unityRewardedPlacementId = unityRewardedId.trim(),
                                            admobBannerUnitId = admobBannerId.trim(),
                                            admobInterstitialUnitId = admobInterstitialId.trim(),
                                            admobRewardedUnitId = admobRewardedId.trim()
                                        )
                                        com.example.ui.components.AdMobController.showInterstitialAd(
                                            activity = activity,
                                            config = testCfg,
                                            onStatusMessage = { msg -> viewModel.showToast(msg) }
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Text("Test Interstitial", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Button(
                                onClick = { saveAllConfig() },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text("Save Ads & Auth Config", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            3 -> {
                // Pending Offer / Campaign Proof Submissions
                val pendingSubs = submissions.filter { it.status == "PENDING" }
                item {
                    Text("Pending Offer Proofs (${pendingSubs.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                if (pendingSubs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No pending user offer proofs right now.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(pendingSubs, key = { it.id }) { sub ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(sub.taskTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "User: ${sub.userName} (${sub.userEmail})",
                                    fontSize = 11.sp,
                                    color = PrimaryBlueLight
                                )
                                Text(
                                    "Proof: ${sub.proofNote}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                Text(
                                    "Credit on Approval: $${"%.2f".format(sub.rewardCash)} (${sub.rewardPoints} pts)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldGreen
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.adminProcessSubmission(sub, approve = true) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Approve & Credit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.adminProcessSubmission(sub, approve = false) },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reject", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Pending Withdrawal Approvals
                val pendingWithdrawals = withdrawals.filter { it.status == "PENDING" }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Pending Withdrawals (${pendingWithdrawals.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                if (pendingWithdrawals.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No pending withdrawal requests right now.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(pendingWithdrawals, key = { it.id }) { wd ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${wd.method}: $${"%.2f".format(wd.amount)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            if (wd.method == "UPI") "UPI ID: ${wd.upiId}" else "A/C: ${wd.accountNumber} (${wd.accountHolderName}, ${wd.ifscCode})",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AmberGold.copy(alpha = 0.15f)
                                    ) {
                                        Text("PENDING", color = AmberGold, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.padding(4.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.adminProcessWithdrawal(wd, approve = true) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Approve & Paid", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.adminProcessWithdrawal(wd, approve = false) },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reject & Refund", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
