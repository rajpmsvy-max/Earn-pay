package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.EarnPayViewModel
import com.example.ui.Screen
import com.example.ui.components.AdMobController
import com.example.ui.components.CampaignCreationSheet
import com.example.ui.components.CampaignProofDialog
import com.example.ui.components.DeleteAccountDialog
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.HelpSupportDialog
import com.example.ui.components.LegalInfoDialog
import com.example.ui.components.OfferWallWebDialog
import com.example.ui.components.PermissionsDialog
import com.example.ui.components.PointsConversionDialog
import com.example.ui.components.SponsoredOfferDialog
import com.example.ui.components.TopEarnBar
import com.example.ui.components.UnityAdsController
import com.example.ui.components.findActivity
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CampaignsScreen
import com.example.ui.screens.EarnHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OwnerAdminScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferralScreen
import com.example.ui.screens.SpinWheelScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.WithdrawalSheet
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                EarnPayApp()
            }
        }
    }
}

@Composable
fun EarnPayApp(viewModel: EarnPayViewModel = viewModel()) {
    val context = LocalContext.current
    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsStateWithLifecycle()
    val user by viewModel.userState.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfigState.collectAsStateWithLifecycle()
    val isConfigReady by viewModel.isConfigReady.collectAsStateWithLifecycle()
    val tasks by viewModel.tasksState.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaignsState.collectAsStateWithLifecycle()
    val transactions by viewModel.transactionsState.collectAsStateWithLifecycle()
    val withdrawals by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val submissions by viewModel.submissionsState.collectAsStateWithLifecycle()
    val referrals by viewModel.referralsState.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val notifications by viewModel.notificationsState.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()

    val activeSponsored by viewModel.activeSponsoredTask.collectAsStateWithLifecycle()
    val activeCampaignForVerify by viewModel.activeCampaignForVerify.collectAsStateWithLifecycle()
    val activeOfferwallDialog by viewModel.activeOfferwallDialog.collectAsStateWithLifecycle()
    val showWithdrawalSheet by viewModel.showWithdrawalSheet.collectAsStateWithLifecycle()
    val showCreateCampaignSheet by viewModel.showCreateCampaignSheet.collectAsStateWithLifecycle()
    val showConvertPointsDialog by viewModel.showConvertPointsDialog.collectAsStateWithLifecycle()
    val showEditProfileDialog by viewModel.showEditProfileDialog.collectAsStateWithLifecycle()
    val showHelpSupportDialog by viewModel.showHelpSupportDialog.collectAsStateWithLifecycle()
    val showPrivacyPolicyDialog by viewModel.showPrivacyPolicyDialog.collectAsStateWithLifecycle()
    val showTermsDialog by viewModel.showTermsDialog.collectAsStateWithLifecycle()
    val showDeleteAccountDialog by viewModel.showDeleteAccountDialog.collectAsStateWithLifecycle()
    val showPermissionsDialog by viewModel.showPermissionsDialog.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(
        isUserLoggedIn,
        isConfigReady,
        appConfig.adsEnabled,
        appConfig.adNetworkProvider,
        appConfig.unityGameId,
        appConfig.useTestAds
    ) {
        if (!isUserLoggedIn || !isConfigReady || !appConfig.adsEnabled) return@LaunchedEffect

        val useAdMob = appConfig.adNetworkProvider.equals("ADMOB", ignoreCase = true) ||
            appConfig.adNetworkProvider.equals("BOTH", ignoreCase = true)
        if (useAdMob) {
            try {
                MobileAds.initialize(context.applicationContext) {}
            } catch (_: Exception) {
                // Safe guard for environments without Google Play Services
            }
        }

        if (!appConfig.adNetworkProvider.equals("ADMOB", ignoreCase = true) &&
            appConfig.unityGameId.isNotBlank()
        ) {
            UnityAdsController.ensureInitialized(
                context = context,
                gameId = appConfig.unityGameId,
                testMode = appConfig.useTestAds
            )
        }
    }

    if (!isUserLoggedIn) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            AuthScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(padding)
            )
        }
        return
    }

    BackHandler(enabled = currentScreen != Screen.Home) {
        viewModel.navigateTo(Screen.Home)
    }

    val unreadNotifsCount = remember(notifications) {
        notifications.count { !it.isRead }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (currentScreen != Screen.Notifications && currentScreen != Screen.OwnerAdmin) {
                TopEarnBar(
                    user = user,
                    unreadNotificationsCount = unreadNotifsCount,
                    onProfileClick = { viewModel.navigateTo(Screen.Profile) },
                    onNotificationsClick = { viewModel.navigateTo(Screen.Notifications) },
                    onWalletClick = { viewModel.navigateTo(Screen.Wallet) },
                    onOwnerClick = { viewModel.openOwnerPanel() }
                )
            }
        },
        bottomBar = {
            if (currentScreen != Screen.OwnerAdmin) {
                EarnPayBottomNavigation(
                    currentScreen = currentScreen,
                    onNavigate = { viewModel.navigateTo(it) }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screen_transition"
            ) { target ->
                when (target) {
                    Screen.Home -> HomeScreen(
                        viewModel = viewModel,
                        user = user,
                        config = appConfig,
                        tasks = tasks,
                        transactions = transactions,
                        isConfigReady = isConfigReady
                    )
                    Screen.Spin -> SpinWheelScreen(
                        viewModel = viewModel,
                        user = user,
                        config = appConfig,
                        isConfigReady = isConfigReady
                    )
                    Screen.Earn -> EarnHubScreen(
                        viewModel = viewModel,
                        config = appConfig,
                        tasks = tasks,
                        submissions = submissions,
                        isOwner = user?.isOwner == true,
                        userId = user?.id ?: "",
                        userEmail = user?.email ?: "",
                        isConfigReady = isConfigReady
                    )
                    Screen.Leaderboard -> LeaderboardScreen(
                        viewModel = viewModel,
                        user = user,
                        leaderboard = leaderboard,
                        pointsPerDollar = appConfig.pointsPerDollar
                    )
                    Screen.Campaigns -> CampaignsScreen(
                        viewModel = viewModel,
                        user = user,
                        campaigns = campaigns
                    )
                    Screen.Wallet -> WalletScreen(
                        viewModel = viewModel,
                        user = user,
                        config = appConfig,
                        transactions = transactions,
                        withdrawals = withdrawals,
                        isConfigReady = isConfigReady
                    )
                    Screen.Referral -> ReferralScreen(
                        viewModel = viewModel,
                        user = user,
                        config = appConfig,
                        referrals = referrals
                    )
                    Screen.Profile -> ProfileScreen(
                        viewModel = viewModel,
                        user = user,
                        appDownloadUrl = appConfig.appDownloadUrl
                    )
                    Screen.OwnerAdmin -> OwnerAdminScreen(
                        viewModel = viewModel,
                        config = appConfig,
                        tasks = tasks,
                        submissions = submissions,
                        withdrawals = withdrawals
                    )
                    Screen.Notifications -> NotificationsScreen(
                        viewModel = viewModel,
                        notifications = notifications
                    )
                }
            }
        }
    }

    activeOfferwallDialog?.let { launch ->
        OfferWallWebDialog(
            launch = launch,
            userUid = user?.id ?: "",
            userEmail = user?.email ?: "",
            isOwner = user?.isOwner == true,
            onOpenOwnerSetup = { viewModel.openOwnerPanel() },
            onDismiss = { viewModel.activeOfferwallDialog.value = null }
        )
    }

    activeSponsored?.let { task ->
        SponsoredOfferDialog(
            task = task,
            userUid = user?.id ?: "",
            onDismiss = { viewModel.activeSponsoredTask.value = null },
            onSubmitProof = { selectedTask, note ->
                viewModel.submitTaskProof(selectedTask, note)
                if (appConfig.adsEnabled && appConfig.popupAdsEnabled) {
                    AdMobController.showInterstitialWithCooldown(
                        activity = context.findActivity(),
                        config = appConfig,
                        cooldownMs = appConfig.popupCooldownSeconds.coerceIn(15, 600) * 1000L
                    )
                }
            }
        )
    }

    activeCampaignForVerify?.let { campaign ->
        CampaignProofDialog(
            campaign = campaign,
            onDismiss = { viewModel.activeCampaignForVerify.value = null },
            onSubmitProof = { selectedCampaign, note ->
                viewModel.submitCampaignProof(selectedCampaign, note)
            }
        )
    }

    if (showWithdrawalSheet) {
        WithdrawalSheet(
            viewModel = viewModel,
            user = user,
            config = appConfig,
            withdrawals = withdrawals,
            onDismiss = { viewModel.showWithdrawalSheet.value = false }
        )
    }

    if (showCreateCampaignSheet) {
        CampaignCreationSheet(
            viewModel = viewModel,
            config = appConfig,
            onDismiss = { viewModel.showCreateCampaignSheet.value = false }
        )
    }

    if (showConvertPointsDialog) {
        PointsConversionDialog(
            user = user,
            pointsPerDollar = appConfig.pointsPerDollar,
            onDismiss = { viewModel.showConvertPointsDialog.value = false },
            onConvert = { pts -> viewModel.convertPoints(pts) }
        )
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            user = user,
            onDismiss = { viewModel.showEditProfileDialog.value = false },
            onSave = { name, phone -> viewModel.updateProfile(name, phone) }
        )
    }

    if (showHelpSupportDialog) {
        HelpSupportDialog(
            onDismiss = { viewModel.showHelpSupportDialog.value = false },
            onSubmitTicket = { subject, message ->
                try {
                    val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                        data = android.net.Uri.parse("mailto:${com.example.data.repository.EarnPayRepository.OWNER_EMAIL}")
                        putExtra(android.content.Intent.EXTRA_SUBJECT, "[Earn & Pay Support] $subject")
                        putExtra(
                            android.content.Intent.EXTRA_TEXT,
                            "User ID: ${user?.uniqueUserId ?: "N/A"}\nEmail: ${user?.email ?: "N/A"}\n\n$message"
                        )
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                    viewModel.showToast("No email app found. Contact ${com.example.data.repository.EarnPayRepository.OWNER_EMAIL}")
                }
            }
        )
    }

    if (showPrivacyPolicyDialog) {
        LegalInfoDialog(
            title = "Privacy Policy",
            content = "Earn & Pay safeguards your personal data in compliance with Google Play User Data policies.\n\n" +
                    "1. Data Collection: We collect only your Firebase account UID, email address, and display name for wallet accounting and payout dispatch.\n\n" +
                    "2. Payout Information: Payment identifiers (UPI VPA, Bank Account numbers) are strictly used for verified withdrawal processing.\n\n" +
                    "3. Advertising Policies: Unity Ads and Google AdMob ads are displayed in accordance with Play Developer Advertising Policies.\n\n" +
                    "4. Data Deletion: Users can delete their account and wipe data at any time from Profile settings.",
            onDismiss = { viewModel.showPrivacyPolicyDialog.value = false }
        )
    }

    if (showTermsDialog) {
        LegalInfoDialog(
            title = "Terms & Conditions",
            content = "Welcome to Earn & Pay.\n\n" +
                    "1. Account Eligibility: One personal account per physical device. Emulators, VPNs, proxies, or multiple accounts result in forfeiture.\n\n" +
                    "2. Earning Mechanics: Cash is credited exclusively after genuine verification of partner offerwalls, surveys, or owner-approved offers. Rewarded video ads grant non-cash promo tokens only.\n\n" +
                    "3. Minimum Payouts: Configured minimum threshold applies to all UPI and Bank Transfer withdrawals.",
            onDismiss = { viewModel.showTermsDialog.value = false }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            onDismiss = { viewModel.showDeleteAccountDialog.value = false },
            onConfirmDelete = { viewModel.deleteAccount(context) }
        )
    }

    if (showPermissionsDialog) {
        PermissionsDialog(
            onDismiss = { viewModel.showPermissionsDialog.value = false }
        )
    }
}

@Composable
fun EarnPayBottomNavigation(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        modifier = Modifier.navigationBarsPadding().testTag("bottom_nav_bar")
    ) {
        val navItems = listOf(
            Triple(Screen.Home, Icons.Filled.Home, Icons.Outlined.Home),
            Triple(Screen.Spin, Icons.Filled.Casino, Icons.Outlined.Casino),
            Triple(Screen.Earn, Icons.Filled.TaskAlt, Icons.Outlined.TaskAlt),
            Triple(Screen.Leaderboard, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
            Triple(Screen.Wallet, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            Triple(Screen.Profile, Icons.Filled.Person, Icons.Outlined.Person)
        )

        navItems.forEach { (screen, activeIcon, inactiveIcon) ->
            val isSelected = currentScreen == screen
            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(screen) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) activeIcon else inactiveIcon,
                        contentDescription = screen.title
                    )
                },
                label = {
                    Text(
                        text = screen.title,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 10.sp
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryBlue,
                    selectedTextColor = PrimaryBlueLight,
                    indicatorColor = PrimaryBlue.copy(alpha = 0.15f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_item_${screen.route}")
            )
        }
    }
}
