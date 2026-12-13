package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.EarnPayDatabase
import com.example.data.models.AppConfigEntity
import com.example.data.models.CampaignEntity
import com.example.data.models.NotificationEntity
import com.example.data.models.TaskEntity
import com.example.data.models.TaskSubmissionEntity
import com.example.data.models.TransactionEntity
import com.example.data.models.UserEntity
import com.example.data.models.WithdrawalEntity
import com.example.data.repository.EarnPayRepository
import com.example.data.repository.LeaderboardEntry
import com.example.data.repository.ReferralRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed class Screen(val route: String, val title: String) {
    object Home : Screen("home", "Home")
    object Spin : Screen("spin", "Spin")
    object Earn : Screen("earn", "Earn")
    object Leaderboard : Screen("leaderboard", "Ranks")
    object Campaigns : Screen("campaigns", "Promote")
    object Wallet : Screen("wallet", "Wallet")
    object Referral : Screen("referral", "Refer")
    object Profile : Screen("profile", "Profile")
    object OwnerAdmin : Screen("admin", "Owner Tools")
    object Notifications : Screen("notifications", "Notifications")
}

data class OfferwallLaunch(
    val title: String,
    val providerName: String,
    val urlTemplate: String,
    val appId: String,
    val isSurvey: Boolean
)

class EarnPayViewModel(application: Application) : AndroidViewModel(application) {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val repository: EarnPayRepository

    val userState: StateFlow<UserEntity?>
    val tasksState: StateFlow<List<TaskEntity>>
    val campaignsState: StateFlow<List<CampaignEntity>>
    val transactionsState: StateFlow<List<TransactionEntity>>
    val withdrawalsState: StateFlow<List<WithdrawalEntity>>
    val notificationsState: StateFlow<List<NotificationEntity>>
    val appConfigState: StateFlow<AppConfigEntity>
    val isConfigReady: StateFlow<Boolean>
    val submissionsState: StateFlow<List<TaskSubmissionEntity>>
    val referralsState: StateFlow<List<ReferralRecord>>
    val leaderboardState: StateFlow<List<LeaderboardEntry>>
    private var lastBackupAdClickMs: Long = 0L

    var pendingNewUserName: String = ""
    var pendingNewUserPhone: String = ""
    var pendingNewUserReferral: String = ""

    private val _currentScreen = MutableStateFlow<Screen>(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _isUserLoggedIn = MutableStateFlow(auth.currentUser != null)
    val isUserLoggedIn: StateFlow<Boolean> = _isUserLoggedIn.asStateFlow()

    val isSigningIn = MutableStateFlow(false)
    val ownerPinUnlocked = MutableStateFlow(false)
    val selectedEarnCategory = MutableStateFlow("ALL")

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    // Dialog & Flow States
    val activeSponsoredTask = MutableStateFlow<TaskEntity?>(null)
    val activeCampaignForVerify = MutableStateFlow<CampaignEntity?>(null)
    val activeOfferwallDialog = MutableStateFlow<OfferwallLaunch?>(null)
    val showWithdrawalSheet = MutableStateFlow(false)
    val showCreateCampaignSheet = MutableStateFlow(false)
    val showConvertPointsDialog = MutableStateFlow(false)
    val showEditProfileDialog = MutableStateFlow(false)
    val showHelpSupportDialog = MutableStateFlow(false)
    val showPrivacyPolicyDialog = MutableStateFlow(false)
    val showTermsDialog = MutableStateFlow(false)
    val showAdminPinDialog = MutableStateFlow(false)
    val showDeleteAccountDialog = MutableStateFlow(false)
    val showPermissionsDialog = MutableStateFlow(false)

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val currentUser = firebaseAuth.currentUser
        _isUserLoggedIn.value = currentUser != null
        if (currentUser != null) {
            viewModelScope.launch {
                repository.startSession(currentUser)
            }
        } else {
            ownerPinUnlocked.value = false
            repository.stopSession(clearLocalData = true)
        }
    }

    init {
        val database = EarnPayDatabase.getDatabase(application)
        val firestoreInstance = try {
            val dbId = application.getString(com.example.R.string.firestore_database_id)
            if (dbId.isNotBlank()) {
                com.google.firebase.firestore.FirebaseFirestore.getInstance(dbId)
            } else {
                com.google.firebase.firestore.FirebaseFirestore.getInstance()
            }
        } catch (_: Exception) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
        }
        repository = EarnPayRepository(database, firestore = firestoreInstance, auth = auth)

        userState = repository.userFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            null
        )
        tasksState = repository.tasksFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        campaignsState = repository.campaignsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        transactionsState = repository.transactionsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        withdrawalsState = repository.withdrawalsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        notificationsState = repository.notificationsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        appConfigState = repository.appConfigFlow
            .map { it ?: AppConfigEntity() }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                AppConfigEntity()
            )
        submissionsState = repository.submissionsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        referralsState = repository.referralsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        leaderboardState = repository.leaderboardFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        val configReadyInternal = MutableStateFlow(false)
        isConfigReady = configReadyInternal.asStateFlow()

        viewModelScope.launch {
            repository.configReadyFlow.collect { ready ->
                if (ready) configReadyInternal.value = true
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.delay(1500)
            configReadyInternal.value = true
        }

        auth.addAuthStateListener(authListener)
        auth.currentUser?.let { existing ->
            viewModelScope.launch {
                repository.startSession(existing)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
        repository.stopSession(clearLocalData = false)
    }

    fun navigateTo(screen: Screen) {
        if (screen == Screen.OwnerAdmin && userState.value?.isOwner != true && !repository.isCurrentUserOwnerEmail()) {
            showToast("Owner access is restricted to the registered app owner account.")
            return
        }
        _currentScreen.value = screen
    }

    fun showToast(message: String) {
        viewModelScope.launch {
            _snackbarMessage.emit(message)
        }
    }

    fun navigateToEarnCategory(category: String) {
        selectedEarnCategory.value = category
        _currentScreen.value = Screen.Earn
    }

    // --- REAL FIREBASE AUTHENTICATION (GOOGLE SIGN-IN + BROWSER OAUTH) ---

    fun signInWithGoogleIdToken(idToken: String) {
        viewModelScope.launch {
            isSigningIn.value = true
            try {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val res = auth.signInWithCredential(credential).await()
                res.user?.let {
                    repository.startSession(it)
                    applyPendingNewUserOnboarding()
                }
                _isUserLoggedIn.value = true
                _currentScreen.value = Screen.Home
                showToast("Signed in with Google!")
            } catch (e: Exception) {
                Log.e("Auth", "Google credential sign-in failed", e)
                showToast(e.localizedMessage ?: "Google Sign-In failed.")
            } finally {
                isSigningIn.value = false
            }
        }
    }

    fun checkPendingGoogleOAuth() {
        val pending = auth.pendingAuthResult ?: return
        viewModelScope.launch {
            isSigningIn.value = true
            try {
                val res = pending.await()
                res.user?.let {
                    repository.startSession(it)
                    applyPendingNewUserOnboarding()
                }
                _isUserLoggedIn.value = true
                _currentScreen.value = Screen.Home
                showToast("Signed in with Google!")
            } catch (e: Exception) {
                Log.e("Auth", "Pending Google OAuth failed", e)
                showToast(e.localizedMessage ?: "Google Sign-In failed.")
            } finally {
                isSigningIn.value = false
            }
        }
    }

    fun signInWithGoogleWebOAuth(activity: Activity, loginHint: String? = null) {
        viewModelScope.launch {
            isSigningIn.value = true
            try {
                val pending = auth.pendingAuthResult
                val res = if (pending != null) {
                    pending.await()
                } else {
                    val builder = OAuthProvider.newBuilder("google.com")
                        .addCustomParameter("prompt", "select_account")
                    if (!loginHint.isNullOrBlank()) {
                        builder.addCustomParameter("login_hint", loginHint.trim())
                    }
                    auth.startActivityForSignInWithProvider(activity, builder.build()).await()
                }
                res.user?.let {
                    repository.startSession(it)
                    applyPendingNewUserOnboarding()
                }
                _isUserLoggedIn.value = true
                _currentScreen.value = Screen.Home
                showToast("Signed in with Google!")
            } catch (e: Exception) {
                Log.e("Auth", "Google Web OAuth sign-in failed", e)
                val msg = e.localizedMessage ?: "Google Sign-In failed."
                if (msg.contains("not enabled", ignoreCase = true) ||
                    msg.contains("operation-not-allowed", ignoreCase = true)
                ) {
                    showToast("Please enable Google in Firebase Console -> Authentication -> Sign-in method.")
                } else {
                    showToast(msg)
                }
            } finally {
                isSigningIn.value = false
            }
        }
    }

    private suspend fun applyPendingNewUserOnboarding() {
        val name = pendingNewUserName.trim()
        val phone = pendingNewUserPhone.trim()
        val ref = pendingNewUserReferral.trim()
        pendingNewUserName = ""
        pendingNewUserPhone = ""
        pendingNewUserReferral = ""
        if (name.isNotBlank() || phone.isNotBlank()) {
            try {
                val finalName = name.ifBlank { userState.value?.username ?: "User" }
                val finalPhone = phone.ifBlank { userState.value?.phoneNumber ?: "" }
                repository.updateUserProfile(finalName, finalPhone)
            } catch (_: Exception) {}
        }
        if (ref.isNotBlank()) {
            try {
                repository.applyReferralCode(ref)
            } catch (_: Exception) {}
        }
    }

    fun logout(context: Context? = null) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                repository.stopSession(clearLocalData = true)
                if (context != null) {
                    try {
                        val credentialManager = CredentialManager.create(context)
                        credentialManager.clearCredentialState(ClearCredentialStateRequest())
                    } catch (_: Exception) {}
                }
                auth.signOut()
            }
            ownerPinUnlocked.value = false
            _isUserLoggedIn.value = false
            _currentScreen.value = Screen.Home
            showToast("Signed out safely.")
        }
    }

    fun deleteAccount(context: Context? = null) {
        viewModelScope.launch {
            val res = repository.deleteAccountData()
            res.onSuccess {
                if (context != null) {
                    try {
                        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                    } catch (_: Exception) {}
                }
                showDeleteAccountDialog.value = false
                _isUserLoggedIn.value = false
                _currentScreen.value = Screen.Home
                showToast("Account and wallet data deleted.")
            }.onFailure { err ->
                showToast(err.message ?: "Failed to delete account.")
            }
        }
    }

    // --- PARTNER OFFERWALL & SURVEY WALL ---

    fun openSurveyWall() {
        val cfg = appConfigState.value
        val isOwner = userState.value?.isOwner == true || repository.isCurrentUserOwnerEmail()
        val hasDirectSurveys = tasksState.value.any { it.category.equals("SURVEY", ignoreCase = true) }
        when {
            cfg.surveysEnabled && cfg.surveyWallUrlTemplate.isNotBlank() -> {
                activeOfferwallDialog.value = OfferwallLaunch(
                    title = "${cfg.surveyProviderName.ifBlank { "Partner" }} Surveys",
                    providerName = cfg.surveyProviderName.ifBlank { "Survey Partner" },
                    urlTemplate = cfg.surveyWallUrlTemplate,
                    appId = cfg.surveyAppId,
                    isSurvey = true
                )
            }
            cfg.survey2Enabled && cfg.survey2UrlTemplate.isNotBlank() -> {
                openSurveyWall2()
            }
            hasDirectSurveys -> {
                navigateToEarnCategory("SURVEY")
            }
            isOwner -> {
                activeOfferwallDialog.value = OfferwallLaunch(
                    title = "${cfg.surveyProviderName.ifBlank { "Partner" }} Surveys",
                    providerName = cfg.surveyProviderName.ifBlank { "Survey Partner" },
                    urlTemplate = "",
                    appId = cfg.surveyAppId,
                    isSurvey = true
                )
            }
            else -> {
                navigateToEarnCategory("SURVEY")
                showToast("Surveys are being updated. Try App Offerwall or Watch Ads!")
            }
        }
    }

    fun openOfferwall() {
        val cfg = appConfigState.value
        val isOwner = userState.value?.isOwner == true || repository.isCurrentUserOwnerEmail()
        val hasDirectOffers = tasksState.value.any { it.category.equals("SPONSORED", ignoreCase = true) }
        when {
            cfg.offerwallEnabled && cfg.offerwallUrlTemplate.isNotBlank() -> {
                activeOfferwallDialog.value = OfferwallLaunch(
                    title = "${cfg.offerwallProviderName.ifBlank { "Partner" }} App Offers",
                    providerName = cfg.offerwallProviderName.ifBlank { "Offerwall Partner" },
                    urlTemplate = cfg.offerwallUrlTemplate,
                    appId = cfg.surveyAppId,
                    isSurvey = false
                )
            }
            cfg.offerwall2Enabled && cfg.offerwall2UrlTemplate.isNotBlank() -> {
                openOfferwall2()
            }
            hasDirectOffers -> {
                navigateToEarnCategory("SPONSORED")
            }
            isOwner -> {
                activeOfferwallDialog.value = OfferwallLaunch(
                    title = "${cfg.offerwallProviderName.ifBlank { "Partner" }} App Offers",
                    providerName = cfg.offerwallProviderName.ifBlank { "Offerwall Partner" },
                    urlTemplate = "",
                    appId = cfg.surveyAppId,
                    isSurvey = false
                )
            }
            else -> {
                navigateToEarnCategory("SPONSORED")
                showToast("Offerwall is being updated. Check Direct Offers or Watch Ads!")
            }
        }
    }

    fun openSurveyWall2() {
        val cfg = appConfigState.value
        val isOwner = userState.value?.isOwner == true || repository.isCurrentUserOwnerEmail()
        if ((!cfg.survey2Enabled || cfg.survey2UrlTemplate.isBlank()) && !isOwner) {
            navigateToEarnCategory("SURVEY")
            showToast("Survey #2 is not active yet.")
            return
        }
        activeOfferwallDialog.value = OfferwallLaunch(
            title = "${cfg.survey2ProviderName.ifBlank { "Backup Survey" }} Surveys",
            providerName = cfg.survey2ProviderName.ifBlank { "Backup Survey" },
            urlTemplate = if (cfg.survey2Enabled) cfg.survey2UrlTemplate else "",
            appId = cfg.surveyAppId,
            isSurvey = true
        )
    }

    fun openOfferwall2() {
        val cfg = appConfigState.value
        val isOwner = userState.value?.isOwner == true || repository.isCurrentUserOwnerEmail()
        if ((!cfg.offerwall2Enabled || cfg.offerwall2UrlTemplate.isBlank()) && !isOwner) {
            navigateToEarnCategory("SPONSORED")
            showToast("Offerwall #2 is not active yet.")
            return
        }
        activeOfferwallDialog.value = OfferwallLaunch(
            title = "${cfg.offerwall2ProviderName.ifBlank { "Backup Wall" }} App Offers",
            providerName = cfg.offerwall2ProviderName.ifBlank { "Backup Wall" },
            urlTemplate = if (cfg.offerwall2Enabled) cfg.offerwall2UrlTemplate else "",
            appId = cfg.surveyAppId,
            isSurvey = false
        )
    }

    // --- SPIN WHEEL & DAILY MISSIONS ---

    fun recordSpinUsed(onAllowed: () -> Unit, onDenied: (String) -> Unit) {
        viewModelScope.launch {
            val res = repository.recordSpinUsed()
            res.onSuccess {
                onAllowed()
            }.onFailure { err ->
                val msg = err.message ?: "Spin unavailable right now."
                showToast(msg)
                onDenied(msg)
            }
        }
    }

    fun claimSpinRewardCoins(coins: Long, onFinished: () -> Unit) {
        viewModelScope.launch {
            val res = repository.claimSpinRewardCoins(coins)
            res.onSuccess { added ->
                showToast("+$added Coins added to your wallet!")
                onFinished()
            }.onFailure { err ->
                showToast(err.message ?: "Could not add spin coins.")
                onFinished()
            }
        }
    }

    fun claimDailyMissionBonus() {
        viewModelScope.launch {
            val res = repository.claimDailyMissionBonus()
            res.onSuccess { bonus ->
                showToast("Mission Bonus unlocked! +$bonus Coins added!")
            }.onFailure { err ->
                showToast(err.message ?: "Complete today's missions first.")
            }
        }
    }

    // --- REAL OFFER VERIFICATION (NO FAKE AUTO-CREDIT) ---

    fun submitTaskProof(task: TaskEntity, proofNote: String) {
        viewModelScope.launch {
            val result = repository.submitTaskProof(task, proofNote)
            result.onSuccess {
                activeSponsoredTask.value = null
                showToast("Proof submitted! Reward will be credited once verified.")
            }.onFailure { err ->
                showToast(err.message ?: "Failed to submit proof.")
            }
        }
    }

    fun submitCampaignProof(campaign: CampaignEntity, proofNote: String) {
        viewModelScope.launch {
            val result = repository.submitCampaignProof(campaign, proofNote)
            result.onSuccess {
                activeCampaignForVerify.value = null
                showToast("Install proof submitted for review!")
            }.onFailure { err ->
                showToast(err.message ?: "Failed to submit install proof.")
            }
        }
    }

    fun adminProcessSubmission(submission: TaskSubmissionEntity, approve: Boolean, remarks: String = "") {
        viewModelScope.launch {
            val res = repository.adminProcessSubmission(submission, approve, remarks)
            res.onSuccess {
                showToast(
                    if (approve) "Approved! Credited $${"%.2f".format(submission.rewardCash)} to ${submission.userName}"
                    else "Submission rejected."
                )
            }.onFailure { err ->
                showToast(err.message ?: "Action failed. Check Firestore Owner rules.")
            }
        }
    }

    fun adminProcessWithdrawal(withdrawal: WithdrawalEntity, approve: Boolean, remarks: String = "") {
        viewModelScope.launch {
            val res = repository.adminProcessWithdrawal(withdrawal, approve, remarks)
            res.onSuccess {
                showToast(
                    if (approve) "Payout of $${"%.2f".format(withdrawal.amount)} marked PAID."
                    else "Payout rejected and balance refunded to user."
                )
            }.onFailure { err ->
                showToast(err.message ?: "Could not process withdrawal.")
            }
        }
    }

    // --- REAL ADMOB PROMO TOKENS & CHECK-IN ---

    fun onRealAdMobRewarded(tokens: Long) {
        viewModelScope.launch {
            val res = repository.awardAdMobPromoTokens(tokens)
            res.onSuccess { awarded ->
                showToast("Ad completed! +$awarded Promo Energy Tokens credited.")
            }.onFailure {
                showToast("Could not record ad reward.")
            }
        }
    }

    fun onBackupDirectAdOpened(tokens: Long) {
        val now = System.currentTimeMillis()
        if (now - lastBackupAdClickMs < 45_000L) {
            showToast("Partner ad opened! Please wait 45 seconds before claiming another ad bonus.")
            return
        }
        lastBackupAdClickMs = now
        val safeTokens = tokens.coerceIn(1L, 50L)
        viewModelScope.launch {
            val res = repository.awardAdMobPromoTokens(safeTokens)
            res.onSuccess { awarded ->
                showToast("Partner ad visited! +$awarded Promo Energy Tokens credited.")
            }
        }
    }

    fun claimDailyPromoCheckIn() {
        viewModelScope.launch {
            val res = repository.claimDailyPromoCheckIn()
            res.onSuccess { tokens ->
                showToast("Daily check-in complete! +$tokens Promo Tokens added.")
            }.onFailure { err ->
                showToast(err.message ?: "Daily check-in unavailable.")
            }
        }
    }

    // --- OWNER MONETIZATION & OFFER MANAGEMENT ---

    fun saveMonetizationConfig(config: AppConfigEntity) {
        val modeChanged = appConfigState.value.useTestAds != config.useTestAds ||
            appConfigState.value.unityGameId != config.unityGameId
        viewModelScope.launch {
            val res = repository.saveMonetizationConfig(config)
            res.onSuccess {
                if (modeChanged) {
                    showToast("Ads settings saved! Close & reopen app once to apply Test/Live mode.")
                } else {
                    showToast("Monetization & Ad settings saved to Firebase!")
                }
            }.onFailure { err ->
                showToast(err.message ?: "Save failed. Make sure Firestore rules allow Owner write.")
            }
        }
    }

    fun createOwnerTask(
        title: String,
        description: String,
        category: String,
        partner: String,
        actionUrl: String,
        grossPayoutUsd: Double,
        marginPercent: Int,
        timeEstimate: String,
        iconUrl: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.createOwnerTask(
                title = title,
                description = description,
                category = category,
                partner = partner,
                actionUrl = actionUrl,
                grossPayoutUsd = grossPayoutUsd,
                marginPercent = marginPercent,
                timeEstimate = timeEstimate,
                iconUrl = iconUrl
            )
            res.onSuccess { task ->
                showToast("Offer '${task.title}' published! User reward: $${"%.2f".format(task.rewardCash)}")
            }.onFailure { err ->
                showToast(err.message ?: "Could not publish offer.")
            }
        }
    }

    fun updateTaskIcon(taskId: String, iconUrl: String) {
        viewModelScope.launch {
            repository.updateTaskIcon(taskId, iconUrl).onSuccess {
                showToast("Offer / Survey logo updated!")
            }.onFailure { err ->
                showToast(err.message ?: "Failed to update logo.")
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId).onSuccess {
                showToast("Offer removed.")
            }.onFailure { err ->
                showToast(err.message ?: "Failed to remove offer.")
            }
        }
    }

    fun deleteCampaign(campaignId: String) {
        viewModelScope.launch {
            repository.deleteCampaign(campaignId).onSuccess {
                showToast("Campaign deleted.")
            }.onFailure { err ->
                showToast(err.message ?: "Failed to delete campaign.")
            }
        }
    }

    // --- WALLET, WITHDRAWAL, CAMPAIGN, REFERRAL ---

    fun convertPoints(points: Long) {
        viewModelScope.launch {
            val result = repository.convertPointsToCash(points)
            result.onSuccess { cash ->
                showToast("Converted $points points to $${"%.2f".format(cash)} cash balance!")
                showConvertPointsDialog.value = false
            }.onFailure { err ->
                showToast(err.message ?: "Conversion failed.")
            }
        }
    }

    fun submitWithdrawal(
        method: String,
        amount: Double,
        upiId: String = "",
        accountHolderName: String = "",
        accountNumber: String = "",
        ifscCode: String = ""
    ) {
        viewModelScope.launch {
            val result = repository.requestWithdrawal(
                method = method,
                amount = amount,
                upiId = upiId,
                accountHolderName = accountHolderName,
                accountNumber = accountNumber,
                ifscCode = ifscCode
            )
            result.onSuccess {
                showToast("Withdrawal request for $${"%.2f".format(amount)} submitted!")
                showWithdrawalSheet.value = false
            }.onFailure { err ->
                showToast(err.message ?: "Withdrawal request failed.")
            }
        }
    }

    fun createCampaign(
        appName: String,
        packageName: String,
        playStoreUrl: String,
        description: String,
        grossPayoutUsd: Double,
        marginPercent: Int,
        durationDays: Int,
        totalBudget: Double,
        instructions: String,
        eligibility: String,
        iconUrl: String = ""
    ) {
        viewModelScope.launch {
            val result = repository.createCampaign(
                appName = appName,
                packageName = packageName,
                playStoreUrl = playStoreUrl,
                description = description,
                grossPayoutUsd = grossPayoutUsd,
                marginPercent = marginPercent,
                durationDays = durationDays,
                totalBudget = totalBudget,
                instructions = instructions,
                eligibility = eligibility,
                iconUrl = iconUrl
            )
            result.onSuccess {
                showToast("Campaign for '$appName' published!")
                showCreateCampaignSheet.value = false
            }.onFailure { err ->
                showToast(err.message ?: "Could not create campaign.")
            }
        }
    }

    fun applyReferral(code: String) {
        viewModelScope.launch {
            val result = repository.applyReferralCode(code)
            result.onSuccess { bonus ->
                if (bonus > 0) {
                    showToast("Referral applied! Invite recorded ($${"%.2f".format(bonus)} reward).")
                } else {
                    showToast("Referral code linked to your account!")
                }
            }.onFailure { err ->
                showToast(err.message ?: "Invalid referral code.")
            }
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch {
            repository.markNotificationsRead()
        }
    }

    fun clearNotifications() {
        viewModelScope.launch {
            repository.clearNotifications()
            showToast("Notifications cleared.")
        }
    }

    fun updateProfile(username: String, phoneNumber: String) {
        viewModelScope.launch {
            repository.updateUserProfile(username, phoneNumber).onSuccess {
                showToast("Profile & mobile number saved!")
                showEditProfileDialog.value = false
            }.onFailure { err ->
                showToast(err.message ?: "Update failed.")
            }
        }
    }

    fun openOwnerPanel() {
        if (userState.value?.isOwner == true || repository.isCurrentUserOwnerEmail()) {
            ownerPinUnlocked.value = true
            _currentScreen.value = Screen.OwnerAdmin
        } else {
            showToast("Only the app owner (${EarnPayRepository.OWNER_EMAIL}) can open Owner Tools.")
        }
    }
}
