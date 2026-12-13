package com.example.data.repository

import android.util.Log
import com.example.data.local.EarnPayDatabase
import com.example.data.models.AppConfigEntity
import com.example.data.models.CampaignEntity
import com.example.data.models.NotificationEntity
import com.example.data.models.TaskEntity
import com.example.data.models.TaskSubmissionEntity
import com.example.data.models.TransactionEntity
import com.example.data.models.UserEntity
import com.example.data.models.WithdrawalEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

data class ReferralRecord(
    val id: String = "",
    val referredUsername: String = "",
    val rewardCash: Double = 0.0,
    val status: String = "ACTIVE",
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    val userId: String = "",
    val username: String = "Player",
    val uniqueUserId: String = "",
    val totalPoints: Long = 0L,
    val totalReferrals: Int = 0
)

class EarnPayRepository(
    private val database: EarnPayDatabase,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    companion object {
        const val OWNER_EMAIL = "rajpmsvy@gmail.com"
        const val CONFIG_COLLECTION = "app_config"
        const val CONFIG_DOC_ID = "monetization"
        const val DEFAULT_APP_DOWNLOAD_URL = "https://apkpure.com/earn-pay/com.aistudio.earnpay.rqwvnm/versions"

        fun calculateUserShare(
            grossUsd: Double,
            marginPercent: Int,
            pointsPerDollar: Int = 1500
        ): Triple<Double, Double, Long> {
            val clampedMargin = marginPercent.coerceIn(0, 95)
            val rawUserCash = grossUsd * (100 - clampedMargin) / 100.0
            val userCash = (rawUserCash * 100.0).roundToLong() / 100.0
            val ownerProfit = ((grossUsd - userCash).coerceAtLeast(0.0) * 100.0).roundToLong() / 100.0
            val userPoints = (userCash * pointsPerDollar).roundToLong()
            return Triple(userCash, ownerProfit, userPoints)
        }

        fun todayDayKey(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
    }

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val listeners = mutableListOf<ListenerRegistration>()
    private var activeSessionUid: String? = null

    val userFlow: Flow<UserEntity?> = database.userDao().getUser()
    val tasksFlow: Flow<List<TaskEntity>> = database.taskDao().getAllTasks()
    val campaignsFlow: Flow<List<CampaignEntity>> = database.campaignDao().getAllCampaigns()
    val transactionsFlow: Flow<List<TransactionEntity>> = database.transactionDao().getAllTransactions()
    val withdrawalsFlow: Flow<List<WithdrawalEntity>> = database.withdrawalDao().getAllWithdrawals()
    val notificationsFlow: Flow<List<NotificationEntity>> = database.notificationDao().getAllNotifications()
    val appConfigFlow: Flow<AppConfigEntity?> = database.appConfigDao().getConfig()
    val submissionsFlow: Flow<List<TaskSubmissionEntity>> = database.taskSubmissionDao().getAllSubmissions()

    private val _referralsFlow = MutableStateFlow<List<ReferralRecord>>(emptyList())
    val referralsFlow: StateFlow<List<ReferralRecord>> = _referralsFlow.asStateFlow()

    private val _leaderboardFlow = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val leaderboardFlow: StateFlow<List<LeaderboardEntry>> = _leaderboardFlow.asStateFlow()

    private val _configReadyFlow = MutableStateFlow(false)
    val configReadyFlow: StateFlow<Boolean> = _configReadyFlow.asStateFlow()

    private var lastLeaderboardSyncSignature: String? = null

    private fun requireUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in first.")
    }

    fun isCurrentUserOwnerEmail(): Boolean {
        return auth.currentUser?.email.equals(OWNER_EMAIL, ignoreCase = true)
    }

    suspend fun startSession(firebaseUser: FirebaseUser) {
        val uid = firebaseUser.uid
        if (activeSessionUid == uid && listeners.isNotEmpty()) return

        stopSession(clearLocalData = activeSessionUid != null && activeSessionUid != uid)
        activeSessionUid = uid

        // Ensure legacy hardcoded demo user (if any) is wiped
        val cachedUser = database.userDao().getUserSync()
        if (cachedUser != null && (cachedUser.id == "primary_user" || cachedUser.id != uid)) {
            clearLocalTables()
        }

        val userDocRef = firestore.collection("users").document(uid)
        val isOwnerEmail = firebaseUser.email.equals(OWNER_EMAIL, ignoreCase = true)

        try {
            val snapshot = userDocRef.get().await()
            val userEntity = if (snapshot.exists()) {
                UserEntity(
                    id = uid,
                    email = snapshot.getString("email") ?: (firebaseUser.email ?: ""),
                    username = snapshot.getString("username")
                        ?: (firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "User"),
                    phoneNumber = snapshot.getString("phoneNumber") ?: (firebaseUser.phoneNumber ?: ""),
                    uniqueUserId = snapshot.getString("uniqueUserId")
                        ?: ("EP-" + uid.take(6).uppercase()),
                    totalPoints = snapshot.getLong("totalPoints") ?: 0L,
                    cashBalance = snapshot.getDouble("cashBalance") ?: 0.0,
                    totalEarnings = snapshot.getDouble("totalEarnings") ?: 0.0,
                    adTokens = snapshot.getLong("adTokens") ?: 0L,
                    dailyCheckInStreak = (snapshot.getLong("dailyCheckInStreak") ?: 0L).toInt(),
                    lastCheckInTimestamp = snapshot.getLong("lastCheckInTimestamp") ?: 0L,
                    spinsUsedToday = (snapshot.getLong("spinsUsedToday") ?: 0L).toInt(),
                    lastSpinDayKey = snapshot.getString("lastSpinDayKey") ?: "",
                    dailyAdsWatchedToday = (snapshot.getLong("dailyAdsWatchedToday") ?: 0L).toInt(),
                    lastAdDayKey = snapshot.getString("lastAdDayKey") ?: "",
                    dailyMissionsClaimedDayKey = snapshot.getString("dailyMissionsClaimedDayKey") ?: "",
                    referralCode = snapshot.getString("referralCode")
                        ?: ("EP" + uid.take(6).uppercase()),
                    referredBy = snapshot.getString("referredBy") ?: "",
                    totalReferrals = (snapshot.getLong("totalReferrals") ?: 0L).toInt(),
                    memberTier = snapshot.getString("memberTier") ?: "Standard",
                    isOwner = snapshot.getBoolean("isOwner") ?: isOwnerEmail,
                    isRegistered = true,
                    createdAt = snapshot.getLong("createdAt") ?: System.currentTimeMillis()
                )
            } else {
                val refCode = "EP" + uid.take(6).uppercase()
                val newUser = UserEntity(
                    id = uid,
                    email = firebaseUser.email ?: "",
                    username = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                        ?: (firebaseUser.email?.substringBefore("@") ?: "User"),
                    phoneNumber = firebaseUser.phoneNumber ?: "",
                    uniqueUserId = "EP-" + uid.take(6).uppercase(),
                    totalPoints = 0L,
                    cashBalance = 0.0,
                    totalEarnings = 0.0,
                    adTokens = 0L,
                    dailyCheckInStreak = 0,
                    lastCheckInTimestamp = 0L,
                    spinsUsedToday = 0,
                    lastSpinDayKey = "",
                    dailyAdsWatchedToday = 0,
                    lastAdDayKey = "",
                    dailyMissionsClaimedDayKey = "",
                    referralCode = refCode,
                    referredBy = "",
                    totalReferrals = 0,
                    memberTier = "Standard",
                    isOwner = isOwnerEmail,
                    isRegistered = true,
                    createdAt = System.currentTimeMillis()
                )
                val userPayload = hashMapOf(
                    "userId" to uid,
                    "email" to newUser.email,
                    "username" to newUser.username,
                    "phoneNumber" to newUser.phoneNumber,
                    "uniqueUserId" to newUser.uniqueUserId,
                    "totalPoints" to 0L,
                    "cashBalance" to 0.0,
                    "totalEarnings" to 0.0,
                    "adTokens" to 0L,
                    "dailyCheckInStreak" to 0,
                    "lastCheckInTimestamp" to 0L,
                    "spinsUsedToday" to 0,
                    "lastSpinDayKey" to "",
                    "dailyAdsWatchedToday" to 0,
                    "lastAdDayKey" to "",
                    "dailyMissionsClaimedDayKey" to "",
                    "referralCode" to newUser.referralCode,
                    "referredBy" to "",
                    "totalReferrals" to 0,
                    "memberTier" to "Standard",
                    "isOwner" to isOwnerEmail,
                    "isRegistered" to true,
                    "createdAt" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDocRef.set(userPayload).await()

                // Register lookup document for referral validation (no PII)
                firestore.collection("referral_codes").document(refCode).set(
                    mapOf(
                        "referralCode" to refCode,
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                newUser
            }
            database.userDao().insertUser(userEntity)
            attachRealtimeListeners(uid, userEntity.isOwner || isOwnerEmail)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, userDocRef.path)
            // Keep minimal signed-in profile locally without any fake balance
            val fallbackUser = UserEntity(
                id = uid,
                email = firebaseUser.email ?: "",
                username = firebaseUser.displayName ?: (firebaseUser.email?.substringBefore("@") ?: "User"),
                uniqueUserId = "EP-" + uid.take(6).uppercase(),
                referralCode = "EP" + uid.take(6).uppercase(),
                isOwner = isOwnerEmail,
                isRegistered = true
            )
            database.userDao().insertUser(fallbackUser)
            attachRealtimeListeners(uid, isOwnerEmail)
        }
    }

    fun stopSession(clearLocalData: Boolean = true) {
        listeners.forEach { it.remove() }
        listeners.clear()
        activeSessionUid = null
        lastLeaderboardSyncSignature = null
        _referralsFlow.value = emptyList()
        _leaderboardFlow.value = emptyList()
        if (clearLocalData) {
            repoScope.launch {
                clearLocalTables()
            }
        }
    }

    private suspend fun clearLocalTables() {
        database.userDao().clearAll()
        database.taskDao().clearAll()
        database.campaignDao().clearAll()
        database.transactionDao().clearAll()
        database.withdrawalDao().clearAll()
        database.notificationDao().clearAll()
        database.taskSubmissionDao().clearAll()
    }

    private fun attachRealtimeListeners(uid: String, isOwner: Boolean) {
        // 1. User document
        listeners += firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "users/$uid")
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    repoScope.launch {
                        val current = database.userDao().getUserSync()
                        val updated = UserEntity(
                            id = uid,
                            email = snapshot.getString("email") ?: (current?.email ?: ""),
                            username = snapshot.getString("username") ?: (current?.username ?: "User"),
                            phoneNumber = snapshot.getString("phoneNumber") ?: (current?.phoneNumber ?: ""),
                            uniqueUserId = snapshot.getString("uniqueUserId") ?: (current?.uniqueUserId ?: "EP-" + uid.take(6).uppercase()),
                            totalPoints = snapshot.getLong("totalPoints") ?: 0L,
                            cashBalance = snapshot.getDouble("cashBalance") ?: 0.0,
                            totalEarnings = snapshot.getDouble("totalEarnings") ?: 0.0,
                            adTokens = snapshot.getLong("adTokens") ?: 0L,
                            dailyCheckInStreak = (snapshot.getLong("dailyCheckInStreak") ?: 0L).toInt(),
                            lastCheckInTimestamp = snapshot.getLong("lastCheckInTimestamp") ?: 0L,
                            spinsUsedToday = (snapshot.getLong("spinsUsedToday") ?: 0L).toInt(),
                            lastSpinDayKey = snapshot.getString("lastSpinDayKey") ?: "",
                            dailyAdsWatchedToday = (snapshot.getLong("dailyAdsWatchedToday") ?: 0L).toInt(),
                            lastAdDayKey = snapshot.getString("lastAdDayKey") ?: "",
                            dailyMissionsClaimedDayKey = snapshot.getString("dailyMissionsClaimedDayKey") ?: "",
                            referralCode = snapshot.getString("referralCode") ?: (current?.referralCode ?: ""),
                            referredBy = snapshot.getString("referredBy") ?: "",
                            totalReferrals = (snapshot.getLong("totalReferrals") ?: 0L).toInt(),
                            memberTier = snapshot.getString("memberTier") ?: "Standard",
                            isOwner = snapshot.getBoolean("isOwner") ?: isOwner,
                            isRegistered = true,
                            createdAt = snapshot.getLong("createdAt") ?: (current?.createdAt ?: System.currentTimeMillis())
                        )
                        database.userDao().insertUser(updated)
                        syncPublicLeaderboardEntry(updated)
                    }
                }
            }

        // 2. App Config (Owner-managed monetization, 1500 pts/USD, spin wheel, survey wall, offerwall, AdMob IDs, margin %)
        listeners += firestore.collection(CONFIG_COLLECTION).document(CONFIG_DOC_ID)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "$CONFIG_COLLECTION/$CONFIG_DOC_ID")
                    return@addSnapshotListener
                }
                repoScope.launch {
                    val config = if (snapshot != null && snapshot.exists()) {
                        AppConfigEntity(
                            id = CONFIG_DOC_ID,
                            ownerProfitMarginPercent = (snapshot.getLong("ownerProfitMarginPercent") ?: 40L).toInt(),
                            pointsPerDollar = (snapshot.getLong("pointsPerDollar") ?: 1500L).toInt(),
                            minimumWithdrawalUsd = snapshot.getDouble("minimumWithdrawalUsd") ?: 5.0,
                            dailyCheckInEnabled = snapshot.getBoolean("dailyCheckInEnabled") ?: true,
                            dailyCheckInPromoTokens = snapshot.getLong("dailyCheckInPromoTokens") ?: 10L,
                            referralBonusUsd = snapshot.getDouble("referralBonusUsd") ?: 0.0,
                            surveysEnabled = snapshot.getBoolean("surveysEnabled") ?: false,
                            surveyProviderName = snapshot.getString("surveyProviderName") ?: "RapidoReach",
                            surveyAppId = snapshot.getString("surveyAppId") ?: "",
                            surveyWallUrlTemplate = snapshot.getString("surveyWallUrlTemplate") ?: "",
                            survey2Enabled = snapshot.getBoolean("survey2Enabled") ?: false,
                            survey2ProviderName = snapshot.getString("survey2ProviderName") ?: "CPX Research",
                            survey2UrlTemplate = snapshot.getString("survey2UrlTemplate") ?: "",
                            offerwallEnabled = snapshot.getBoolean("offerwallEnabled") ?: false,
                            offerwallProviderName = snapshot.getString("offerwallProviderName") ?: "RewardTym",
                            offerwallUrlTemplate = snapshot.getString("offerwallUrlTemplate") ?: "",
                            offerwall2Enabled = snapshot.getBoolean("offerwall2Enabled") ?: false,
                            offerwall2ProviderName = snapshot.getString("offerwall2ProviderName") ?: "Notik",
                            offerwall2UrlTemplate = snapshot.getString("offerwall2UrlTemplate") ?: "",
                            spinWheelEnabled = snapshot.getBoolean("spinWheelEnabled") ?: true,
                            dailySpinLimit = (snapshot.getLong("dailySpinLimit") ?: 1L).toInt().coerceIn(1, 50),
                            requireAdBeforeSpin = snapshot.getBoolean("requireAdBeforeSpin") ?: true,
                            requireAdToClaimSpin = snapshot.getBoolean("requireAdToClaimSpin") ?: true,
                            spinSliceRewardsCsv = snapshot.getString("spinSliceRewardsCsv")?.takeIf { it.isNotBlank() } ?: "1,2,3,5,8,10,12,20",
                            dailyMissionBonusCoins = (snapshot.getLong("dailyMissionBonusCoins") ?: 10L).coerceIn(1L, 50L),
                            adsEnabled = snapshot.getBoolean("adsEnabled") ?: true,
                            popupAdsEnabled = snapshot.getBoolean("popupAdsEnabled") ?: false,
                            popupCooldownSeconds = (snapshot.getLong("popupCooldownSeconds") ?: 90L).toInt().coerceIn(15, 600),
                            useTestAds = snapshot.getBoolean("useTestAds") ?: false,
                            adNetworkProvider = snapshot.getString("adNetworkProvider")?.takeIf { it.isNotBlank() } ?: "UNITY",
                            unityGameId = snapshot.getString("unityGameId")?.takeIf { it.isNotBlank() } ?: "800450300",
                            unityBannerPlacementId = snapshot.getString("unityBannerPlacementId")?.takeIf { it.isNotBlank() } ?: "BP_Banner_Android",
                            unityInterstitialPlacementId = snapshot.getString("unityInterstitialPlacementId")?.takeIf { it.isNotBlank() } ?: "BP_Interstitial_Android",
                            unityRewardedPlacementId = snapshot.getString("unityRewardedPlacementId")?.takeIf { it.isNotBlank() } ?: "BP_Rewarded_Android",
                            admobAppId = snapshot.getString("admobAppId") ?: "ca-app-pub-3940256099942544~3347511713",
                            admobBannerUnitId = snapshot.getString("admobBannerUnitId") ?: "",
                            admobInterstitialUnitId = snapshot.getString("admobInterstitialUnitId") ?: "",
                            admobRewardedUnitId = snapshot.getString("admobRewardedUnitId") ?: "",
                            backupAdEnabled = snapshot.getBoolean("backupAdEnabled") ?: false,
                            backupAdProviderName = snapshot.getString("backupAdProviderName")?.takeIf { it.isNotBlank() } ?: "Monetag / Direct Ad",
                            backupAdUrl = snapshot.getString("backupAdUrl") ?: "",
                            rewardedAdPromoTokens = snapshot.getLong("rewardedAdPromoTokens") ?: 25L,
                            googleWebClientId = snapshot.getString("googleWebClientId") ?: "",
                            appDownloadUrl = snapshot.getString("appDownloadUrl")?.takeIf { it.isNotBlank() } ?: DEFAULT_APP_DOWNLOAD_URL,
                            updatedAt = snapshot.getLong("updatedAt") ?: 0L
                        )
                    } else {
                        AppConfigEntity()
                    }
                    database.appConfigDao().insertConfig(config)
                    _configReadyFlow.value = true
                }
            }

        // 3. Live Tasks from Firestore (NO fake fallback!)
        listeners += firestore.collection("tasks")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "tasks")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    repoScope.launch {
                        val list = snapshot.documents.map { doc ->
                            TaskEntity(
                                id = doc.id,
                                title = doc.getString("title") ?: "",
                                description = doc.getString("description") ?: "",
                                category = doc.getString("category") ?: "SPONSORED",
                                grossPayoutUsd = doc.getDouble("grossPayoutUsd") ?: 0.0,
                                ownerMarginPercent = (doc.getLong("ownerMarginPercent") ?: 40L).toInt(),
                                rewardPoints = doc.getLong("rewardPoints") ?: 0L,
                                rewardCash = doc.getDouble("rewardCash") ?: 0.0,
                                progress = (doc.getLong("progress") ?: 0L).toInt(),
                                maxProgress = (doc.getLong("maxProgress") ?: 1L).toInt(),
                                isCompleted = false,
                                isVerified = doc.getBoolean("isVerified") ?: true,
                                isActive = doc.getBoolean("isActive") ?: true,
                                partner = doc.getString("partner") ?: "",
                                iconKey = doc.getString("iconKey") ?: "task",
                                iconUrl = doc.getString("iconUrl") ?: "",
                                actionUrl = doc.getString("actionUrl") ?: "",
                                timeEstimate = doc.getString("timeEstimate") ?: "2 mins",
                                createdBy = doc.getString("createdBy") ?: "",
                                createdAt = doc.getLong("createdAt") ?: 0L
                            )
                        }
                        database.taskDao().clearAll()
                        if (list.isNotEmpty()) database.taskDao().insertTasks(list)
                    }
                }
            }

        // 4. Live Campaigns from Firestore (NO fake fallback!)
        listeners += firestore.collection("campaigns")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "campaigns")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    repoScope.launch {
                        val list = snapshot.documents.map { doc ->
                            CampaignEntity(
                                id = doc.id,
                                appName = doc.getString("appName") ?: "",
                                packageName = doc.getString("packageName") ?: "",
                                playStoreUrl = doc.getString("playStoreUrl") ?: "",
                                iconUrl = doc.getString("iconUrl") ?: "",
                                description = doc.getString("description") ?: "",
                                grossPayoutUsd = doc.getDouble("grossPayoutUsd") ?: 0.0,
                                ownerMarginPercent = (doc.getLong("ownerMarginPercent") ?: 40L).toInt(),
                                rewardPoints = doc.getLong("rewardPoints") ?: 0L,
                                rewardCash = doc.getDouble("rewardCash") ?: 0.0,
                                durationDays = (doc.getLong("durationDays") ?: 14L).toInt(),
                                totalBudget = doc.getDouble("totalBudget") ?: 0.0,
                                spentBudget = doc.getDouble("spentBudget") ?: 0.0,
                                targetInstalls = (doc.getLong("targetInstalls") ?: 0L).toInt(),
                                completedInstalls = (doc.getLong("completedInstalls") ?: 0L).toInt(),
                                status = doc.getString("status") ?: "ACTIVE",
                                instructions = doc.getString("instructions") ?: "",
                                eligibility = doc.getString("eligibility") ?: "",
                                createdBy = doc.getString("createdBy") ?: "",
                                createdAt = doc.getLong("createdAt") ?: 0L
                            )
                        }
                        database.campaignDao().clearAll()
                        if (list.isNotEmpty()) database.campaignDao().insertCampaigns(list)
                    }
                }
            }

        // 5. User Transactions
        listeners += firestore.collection("transactions")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "transactions")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    repoScope.launch {
                        val list = snapshot.documents.map { doc ->
                            TransactionEntity(
                                id = doc.id,
                                userId = doc.getString("userId") ?: uid,
                                title = doc.getString("title") ?: "",
                                subtitle = doc.getString("subtitle") ?: "",
                                category = doc.getString("category") ?: "EARNING",
                                pointsChange = doc.getLong("pointsChange") ?: 0L,
                                cashChange = doc.getDouble("cashChange") ?: 0.0,
                                status = doc.getString("status") ?: "COMPLETED",
                                timestamp = doc.getLong("timestamp") ?: 0L,
                                referenceId = doc.getString("referenceId") ?: ""
                            )
                        }
                        database.transactionDao().clearAll()
                        if (list.isNotEmpty()) database.transactionDao().insertTransactions(list)
                    }
                }
            }

        // 6. Withdrawals (Owner sees all for review, regular user sees own)
        val withdrawalQuery: Query = if (isOwner) {
            firestore.collection("withdrawals")
        } else {
            firestore.collection("withdrawals").whereEqualTo("userId", uid)
        }
        listeners += withdrawalQuery.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "withdrawals")
                return@addSnapshotListener
            }
            if (snapshot != null) {
                repoScope.launch {
                    val list = snapshot.documents.map { doc ->
                        WithdrawalEntity(
                            id = doc.id,
                            userId = doc.getString("userId") ?: "",
                            method = doc.getString("method") ?: "UPI",
                            amount = doc.getDouble("amount") ?: 0.0,
                            upiId = doc.getString("upiId") ?: "",
                            accountHolderName = doc.getString("accountHolderName") ?: "",
                            accountNumber = doc.getString("accountNumber") ?: "",
                            ifscCode = doc.getString("ifscCode") ?: "",
                            status = doc.getString("status") ?: "PENDING",
                            requestDate = doc.getLong("requestDate") ?: 0L,
                            processedDate = doc.getLong("processedDate") ?: 0L,
                            transactionRef = doc.getString("transactionRef") ?: "",
                            remarks = doc.getString("remarks") ?: ""
                        )
                    }
                    database.withdrawalDao().clearAll()
                    if (list.isNotEmpty()) database.withdrawalDao().insertWithdrawals(list)
                }
            }
        }

        // 7. Task Submissions (Owner sees all for verification, regular user sees own)
        val submissionQuery: Query = if (isOwner) {
            firestore.collection("task_submissions")
        } else {
            firestore.collection("task_submissions").whereEqualTo("userId", uid)
        }
        listeners += submissionQuery.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "task_submissions")
                return@addSnapshotListener
            }
            if (snapshot != null) {
                repoScope.launch {
                    val list = snapshot.documents.map { doc ->
                        TaskSubmissionEntity(
                            id = doc.id,
                            userId = doc.getString("userId") ?: "",
                            userEmail = doc.getString("userEmail") ?: "",
                            userName = doc.getString("userName") ?: "",
                            taskId = doc.getString("taskId") ?: "",
                            taskTitle = doc.getString("taskTitle") ?: "",
                            partner = doc.getString("partner") ?: "",
                            submissionType = doc.getString("submissionType") ?: "TASK",
                            grossPayoutUsd = doc.getDouble("grossPayoutUsd") ?: 0.0,
                            rewardPoints = doc.getLong("rewardPoints") ?: 0L,
                            rewardCash = doc.getDouble("rewardCash") ?: 0.0,
                            proofNote = doc.getString("proofNote") ?: "",
                            status = doc.getString("status") ?: "PENDING",
                            submittedAt = doc.getLong("submittedAt") ?: 0L,
                            reviewedAt = doc.getLong("reviewedAt") ?: 0L,
                            reviewerNote = doc.getString("reviewerNote") ?: ""
                        )
                    }
                    database.taskSubmissionDao().clearAll()
                    if (list.isNotEmpty()) database.taskSubmissionDao().insertSubmissions(list)
                }
            }
        }

        // 8. Notifications
        listeners += firestore.collection("notifications")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "notifications")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    repoScope.launch {
                        val list = snapshot.documents.map { doc ->
                            NotificationEntity(
                                id = doc.id,
                                userId = doc.getString("userId") ?: uid,
                                title = doc.getString("title") ?: "",
                                message = doc.getString("message") ?: "",
                                category = doc.getString("category") ?: "SYSTEM",
                                timestamp = doc.getLong("timestamp") ?: 0L,
                                isRead = doc.getBoolean("isRead") ?: false
                            )
                        }
                        database.notificationDao().clearAll()
                        if (list.isNotEmpty()) database.notificationDao().insertNotifications(list)
                    }
                }
            }

        // 9. Real Referrals
        listeners += firestore.collection("referrals")
            .whereEqualTo("referrerUserId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "referrals")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    _referralsFlow.value = snapshot.documents.map { doc ->
                        ReferralRecord(
                            id = doc.id,
                            referredUsername = doc.getString("referredUsername") ?: "Friend",
                            rewardCash = doc.getDouble("rewardCash") ?: 0.0,
                            status = doc.getString("status") ?: "ACTIVE",
                            createdAt = doc.getLong("createdAt") ?: 0L
                        )
                    }.sortedByDescending { it.createdAt }
                }
            }
        // 10. Public Non-PII Leaderboard (Top 30 Earners)
        listeners += firestore.collection("leaderboard")
            .orderBy("totalPoints", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "leaderboard")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    _leaderboardFlow.value = snapshot.documents.map { doc ->
                        LeaderboardEntry(
                            userId = doc.getString("userId") ?: doc.id,
                            username = doc.getString("username") ?: "Player",
                            uniqueUserId = doc.getString("uniqueUserId") ?: "",
                            totalPoints = doc.getLong("totalPoints") ?: 0L,
                            totalReferrals = (doc.getLong("totalReferrals") ?: 0L).toInt()
                        )
                    }
                }
            }
    }

    private suspend fun syncPublicLeaderboardEntry(user: UserEntity) {
        val cleanName = user.username.trim().ifBlank { "Player" }.take(60)
        val sig = "${user.id}|$cleanName|${user.totalPoints}|${user.totalReferrals}"
        if (lastLeaderboardSyncSignature == sig) return
        lastLeaderboardSyncSignature = sig
        try {
            firestore.collection("leaderboard").document(user.id).set(
                mapOf(
                    "userId" to user.id,
                    "username" to cleanName,
                    "uniqueUserId" to user.uniqueUserId.take(30),
                    "totalPoints" to user.totalPoints.coerceAtLeast(0L),
                    "totalReferrals" to user.totalReferrals.coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            Log.w("Leaderboard", "Leaderboard sync skipped: ${e.message}")
        }
    }

    // --- OWNER CONFIG & OFFER MANAGEMENT ---

    suspend fun saveMonetizationConfig(config: AppConfigEntity): Result<Unit> {
        val uid = requireUid()
        return try {
            val payload = mapOf(
                "ownerProfitMarginPercent" to config.ownerProfitMarginPercent.coerceIn(0, 95),
                "pointsPerDollar" to config.pointsPerDollar.coerceIn(10, 50000),
                "minimumWithdrawalUsd" to config.minimumWithdrawalUsd.coerceAtLeast(1.0),
                "dailyCheckInEnabled" to config.dailyCheckInEnabled,
                "dailyCheckInPromoTokens" to config.dailyCheckInPromoTokens.coerceAtLeast(0L),
                "referralBonusUsd" to config.referralBonusUsd.coerceAtLeast(0.0),
                "surveysEnabled" to config.surveysEnabled,
                "surveyProviderName" to config.surveyProviderName.trim(),
                "surveyAppId" to config.surveyAppId.trim(),
                "surveyWallUrlTemplate" to config.surveyWallUrlTemplate.trim(),
                "survey2Enabled" to config.survey2Enabled,
                "survey2ProviderName" to config.survey2ProviderName.trim(),
                "survey2UrlTemplate" to config.survey2UrlTemplate.trim(),
                "offerwallEnabled" to config.offerwallEnabled,
                "offerwallProviderName" to config.offerwallProviderName.trim(),
                "offerwallUrlTemplate" to config.offerwallUrlTemplate.trim(),
                "offerwall2Enabled" to config.offerwall2Enabled,
                "offerwall2ProviderName" to config.offerwall2ProviderName.trim(),
                "offerwall2UrlTemplate" to config.offerwall2UrlTemplate.trim(),
                "spinWheelEnabled" to config.spinWheelEnabled,
                "dailySpinLimit" to config.dailySpinLimit.coerceIn(1, 50),
                "requireAdBeforeSpin" to config.requireAdBeforeSpin,
                "requireAdToClaimSpin" to config.requireAdToClaimSpin,
                "spinSliceRewardsCsv" to config.spinSliceRewardsCsv.trim().ifBlank { "1,2,3,5,8,10,12,20" },
                "dailyMissionBonusCoins" to config.dailyMissionBonusCoins.coerceIn(1L, 50L),
                "adsEnabled" to config.adsEnabled,
                "popupAdsEnabled" to config.popupAdsEnabled,
                "popupCooldownSeconds" to config.popupCooldownSeconds.coerceIn(15, 600),
                "useTestAds" to config.useTestAds,
                "adNetworkProvider" to config.adNetworkProvider.trim().ifBlank { "UNITY" },
                "unityGameId" to config.unityGameId.trim(),
                "unityBannerPlacementId" to config.unityBannerPlacementId.trim(),
                "unityInterstitialPlacementId" to config.unityInterstitialPlacementId.trim(),
                "unityRewardedPlacementId" to config.unityRewardedPlacementId.trim(),
                "admobAppId" to config.admobAppId.trim(),
                "admobBannerUnitId" to config.admobBannerUnitId.trim(),
                "admobInterstitialUnitId" to config.admobInterstitialUnitId.trim(),
                "admobRewardedUnitId" to config.admobRewardedUnitId.trim(),
                "backupAdEnabled" to config.backupAdEnabled,
                "backupAdProviderName" to config.backupAdProviderName.trim().ifBlank { "Monetag / Direct Ad" },
                "backupAdUrl" to config.backupAdUrl.trim(),
                "rewardedAdPromoTokens" to config.rewardedAdPromoTokens.coerceAtLeast(0L),
                "googleWebClientId" to config.googleWebClientId.trim(),
                "appDownloadUrl" to config.appDownloadUrl.trim().ifBlank { DEFAULT_APP_DOWNLOAD_URL },
                "updatedBy" to uid,
                "updatedAt" to System.currentTimeMillis()
            )
            firestore.collection(CONFIG_COLLECTION).document(CONFIG_DOC_ID)
                .set(payload, SetOptions.merge()).await()
            database.appConfigDao().insertConfig(config.copy(updatedAt = System.currentTimeMillis()))
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$CONFIG_COLLECTION/$CONFIG_DOC_ID")
            Result.failure(e)
        }
    }

    suspend fun createOwnerTask(
        title: String,
        description: String,
        category: String,
        partner: String,
        actionUrl: String,
        grossPayoutUsd: Double,
        marginPercent: Int,
        timeEstimate: String,
        iconUrl: String = ""
    ): Result<TaskEntity> {
        val uid = requireUid()
        if (title.isBlank() || actionUrl.isBlank()) {
            return Result.failure(Exception("Offer Title and Tracking / Play Store URL are required."))
        }
        if (grossPayoutUsd <= 0.0) {
            return Result.failure(Exception("Advertiser payout must be greater than $0.00"))
        }

        val config = database.appConfigDao().getConfigSync() ?: AppConfigEntity()
        val (userCash, _, userPts) = calculateUserShare(grossPayoutUsd, marginPercent, config.pointsPerDollar)
        val taskId = "task_" + UUID.randomUUID().toString().take(8)
        val now = System.currentTimeMillis()

        val task = TaskEntity(
            id = taskId,
            title = title.trim(),
            description = description.trim().ifBlank { "Complete partner offer and submit proof for verification." },
            category = category,
            grossPayoutUsd = grossPayoutUsd,
            ownerMarginPercent = marginPercent.coerceIn(0, 95),
            rewardPoints = userPts,
            rewardCash = userCash,
            progress = 0,
            maxProgress = 1,
            isCompleted = false,
            isVerified = true,
            isActive = true,
            partner = partner.trim().ifBlank { "Verified Partner" },
            iconKey = if (category == "SURVEY") "poll" else "install",
            iconUrl = iconUrl.trim(),
            actionUrl = actionUrl.trim(),
            timeEstimate = timeEstimate.trim().ifBlank { "3 mins" },
            createdBy = uid,
            createdAt = now
        )

        return try {
            val payload = mapOf(
                "title" to task.title,
                "description" to task.description,
                "category" to task.category,
                "grossPayoutUsd" to task.grossPayoutUsd,
                "ownerMarginPercent" to task.ownerMarginPercent,
                "rewardPoints" to task.rewardPoints,
                "rewardCash" to task.rewardCash,
                "progress" to task.progress,
                "maxProgress" to task.maxProgress,
                "isVerified" to task.isVerified,
                "isActive" to task.isActive,
                "partner" to task.partner,
                "iconKey" to task.iconKey,
                "iconUrl" to task.iconUrl,
                "actionUrl" to task.actionUrl,
                "timeEstimate" to task.timeEstimate,
                "createdBy" to uid,
                "createdAt" to now
            )
            firestore.collection("tasks").document(taskId).set(payload).await()
            database.taskDao().insertTask(task)
            Result.success(task)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tasks/$taskId")
            Result.failure(e)
        }
    }

    suspend fun updateTaskIcon(taskId: String, iconUrl: String): Result<Unit> {
        requireUid()
        val cleanIcon = iconUrl.trim()
        return try {
            firestore.collection("tasks").document(taskId)
                .update("iconUrl", cleanIcon)
                .await()
            database.taskDao().updateTaskIcon(taskId, cleanIcon)
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "tasks/$taskId")
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        requireUid()
        return try {
            firestore.collection("tasks").document(taskId).delete().await()
            database.taskDao().deleteTask(taskId)
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tasks/$taskId")
            Result.failure(e)
        }
    }

    suspend fun deleteCampaign(campaignId: String): Result<Unit> {
        requireUid()
        return try {
            firestore.collection("campaigns").document(campaignId).delete().await()
            database.campaignDao().deleteCampaign(campaignId)
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "campaigns/$campaignId")
            Result.failure(e)
        }
    }

    // --- USER ACTIONS (NO FAKE MONEY) ---

    suspend fun submitTaskProof(task: TaskEntity, proofNote: String): Result<TaskSubmissionEntity> {
        val uid = requireUid()
        val user = database.userDao().getUserSync() ?: return Result.failure(Exception("User profile not loaded"))
        if (proofNote.isBlank()) {
            return Result.failure(Exception("Please enter your installed account email / confirmation note."))
        }

        val subId = "sub_" + UUID.randomUUID().toString().take(8)
        val now = System.currentTimeMillis()
        val sub = TaskSubmissionEntity(
            id = subId,
            userId = uid,
            userEmail = user.email,
            userName = user.username,
            taskId = task.id,
            taskTitle = task.title,
            partner = task.partner,
            submissionType = "TASK",
            grossPayoutUsd = task.grossPayoutUsd,
            rewardPoints = task.rewardPoints,
            rewardCash = task.rewardCash,
            proofNote = proofNote.trim(),
            status = "PENDING",
            submittedAt = now
        )

        return try {
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to sub.userEmail,
                "userName" to sub.userName,
                "taskId" to sub.taskId,
                "taskTitle" to sub.taskTitle,
                "partner" to sub.partner,
                "submissionType" to sub.submissionType,
                "grossPayoutUsd" to sub.grossPayoutUsd,
                "rewardPoints" to sub.rewardPoints,
                "rewardCash" to sub.rewardCash,
                "proofNote" to sub.proofNote,
                "status" to "PENDING",
                "submittedAt" to now,
                "reviewedAt" to 0L,
                "reviewerNote" to ""
            )
            firestore.collection("task_submissions").document(subId).set(payload).await()
            database.taskSubmissionDao().insertSubmission(sub)

            val tx = TransactionEntity(
                id = "tx_" + UUID.randomUUID().toString().take(8),
                userId = uid,
                title = "${task.title} (Pending Review)",
                subtitle = "${task.partner} • Proof submitted",
                category = "EARNING",
                pointsChange = 0L,
                cashChange = 0.0,
                status = "PENDING",
                timestamp = now,
                referenceId = "EP-SUB-" + subId.takeLast(6).uppercase()
            )
            writeTransactionToFirestore(tx)
            Result.success(sub)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "task_submissions/$subId")
            Result.failure(e)
        }
    }

    suspend fun submitCampaignProof(campaign: CampaignEntity, proofNote: String): Result<TaskSubmissionEntity> {
        val uid = requireUid()
        val user = database.userDao().getUserSync() ?: return Result.failure(Exception("User profile not loaded"))
        if (proofNote.isBlank()) {
            return Result.failure(Exception("Please enter your installed account email / confirmation note."))
        }

        val subId = "sub_" + UUID.randomUUID().toString().take(8)
        val now = System.currentTimeMillis()
        val sub = TaskSubmissionEntity(
            id = subId,
            userId = uid,
            userEmail = user.email,
            userName = user.username,
            taskId = campaign.id,
            taskTitle = campaign.appName,
            partner = campaign.packageName,
            submissionType = "CAMPAIGN",
            grossPayoutUsd = campaign.grossPayoutUsd,
            rewardPoints = campaign.rewardPoints,
            rewardCash = campaign.rewardCash,
            proofNote = proofNote.trim(),
            status = "PENDING",
            submittedAt = now
        )

        return try {
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to sub.userEmail,
                "userName" to sub.userName,
                "taskId" to sub.taskId,
                "taskTitle" to sub.taskTitle,
                "partner" to sub.partner,
                "submissionType" to "CAMPAIGN",
                "grossPayoutUsd" to sub.grossPayoutUsd,
                "rewardPoints" to sub.rewardPoints,
                "rewardCash" to sub.rewardCash,
                "proofNote" to sub.proofNote,
                "status" to "PENDING",
                "submittedAt" to now,
                "reviewedAt" to 0L,
                "reviewerNote" to ""
            )
            firestore.collection("task_submissions").document(subId).set(payload).await()
            database.taskSubmissionDao().insertSubmission(sub)
            Result.success(sub)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "task_submissions/$subId")
            Result.failure(e)
        }
    }

    suspend fun adminProcessSubmission(
        submission: TaskSubmissionEntity,
        approve: Boolean,
        remarks: String = ""
    ): Result<Unit> {
        requireUid()
        val now = System.currentTimeMillis()
        val newStatus = if (approve) "APPROVED" else "REJECTED"

        return try {
            firestore.collection("task_submissions").document(submission.id)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "reviewedAt" to now,
                        "reviewerNote" to remarks
                    )
                ).await()

            if (approve) {
                // Credit real user wallet in Firestore
                val userRef = firestore.collection("users").document(submission.userId)
                firestore.runTransaction { transaction ->
                    val snap = transaction.get(userRef)
                    val curPts = snap.getLong("totalPoints") ?: 0L
                    val curCash = snap.getDouble("cashBalance") ?: 0.0
                    val curTotal = snap.getDouble("totalEarnings") ?: 0.0
                    transaction.update(
                        userRef,
                        mapOf(
                            "totalPoints" to (curPts + submission.rewardPoints),
                            "cashBalance" to (curCash + submission.rewardCash),
                            "totalEarnings" to (curTotal + submission.rewardCash),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()

                val tx = TransactionEntity(
                    id = "tx_" + UUID.randomUUID().toString().take(8),
                    userId = submission.userId,
                    title = "${submission.taskTitle} Verified",
                    subtitle = "${submission.partner} • Approved by Admin",
                    category = "EARNING",
                    pointsChange = submission.rewardPoints,
                    cashChange = submission.rewardCash,
                    status = "COMPLETED",
                    timestamp = now,
                    referenceId = "EP-VER-" + submission.id.takeLast(6).uppercase()
                )
                writeTransactionToFirestore(tx)

                if (submission.submissionType == "CAMPAIGN") {
                    val campRef = firestore.collection("campaigns").document(submission.taskId)
                    firestore.runTransaction { txRun ->
                        val cSnap = txRun.get(campRef)
                        if (cSnap.exists()) {
                            val installs = (cSnap.getLong("completedInstalls") ?: 0L) + 1
                            val spent = (cSnap.getDouble("spentBudget") ?: 0.0) + submission.grossPayoutUsd
                            txRun.update(
                                campRef,
                                mapOf("completedInstalls" to installs, "spentBudget" to spent)
                            )
                        }
                    }.await()
                }
            }

            writeNotificationToFirestore(
                NotificationEntity(
                    id = "notif_" + UUID.randomUUID().toString().take(8),
                    userId = submission.userId,
                    title = if (approve) "Offer Approved: ${submission.taskTitle}" else "Offer Rejected: ${submission.taskTitle}",
                    message = if (approve) {
                        "Verified! +$${"%.2f".format(submission.rewardCash)} (${submission.rewardPoints} pts) credited."
                    } else {
                        remarks.ifBlank { "Offer verification could not be confirmed by partner." }
                    },
                    category = "TASK",
                    timestamp = now,
                    isRead = false
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "task_submissions/${submission.id}")
            Result.failure(e)
        }
    }

    suspend fun claimDailyPromoCheckIn(): Result<Long> {
        val uid = requireUid()
        val config = database.appConfigDao().getConfigSync() ?: AppConfigEntity()
        if (!config.dailyCheckInEnabled) {
            return Result.failure(Exception("Daily promo check-in is disabled by the owner."))
        }
        val user = database.userDao().getUserSync() ?: return Result.failure(Exception("User not found"))
        val now = System.currentTimeMillis()
        val hoursSinceLast = (now - user.lastCheckInTimestamp) / (1000 * 60 * 60)
        if (hoursSinceLast < 20 && user.lastCheckInTimestamp > 0) {
            return Result.failure(Exception("Already checked in today. Come back tomorrow!"))
        }

        val newStreak = if (hoursSinceLast < 48) (user.dailyCheckInStreak % 7) + 1 else 1
        val tokens = config.dailyCheckInPromoTokens.coerceAtLeast(1L)

        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "adTokens" to FieldValue.increment(tokens),
                    "dailyCheckInStreak" to newStreak,
                    "lastCheckInTimestamp" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(tokens)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun awardAdMobPromoTokens(tokens: Long): Result<Long> {
        val uid = requireUid()
        if (tokens <= 0) return Result.success(0L)
        val user = database.userDao().getUserSync()
        val today = todayDayKey()
        val currentAdsToday = if (user?.lastAdDayKey == today) user.dailyAdsWatchedToday else 0
        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "adTokens" to FieldValue.increment(tokens),
                    "dailyAdsWatchedToday" to (currentAdsToday + 1),
                    "lastAdDayKey" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(tokens)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun recordSpinUsed(): Result<Int> {
        val uid = requireUid()
        val config = database.appConfigDao().getConfigSync() ?: AppConfigEntity()
        if (!config.spinWheelEnabled) {
            return Result.failure(Exception("Spin Wheel is currently paused by the owner."))
        }
        val user = database.userDao().getUserSync() ?: return Result.failure(Exception("User profile not loaded"))
        val today = todayDayKey()
        val usedToday = if (user.lastSpinDayKey == today) user.spinsUsedToday else 0
        if (usedToday >= config.dailySpinLimit) {
            return Result.failure(Exception("Daily spin limit (${config.dailySpinLimit}) reached! Come back tomorrow."))
        }
        val newUsed = usedToday + 1
        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "spinsUsedToday" to newUsed,
                    "lastSpinDayKey" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newUsed)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimSpinRewardCoins(coins: Long): Result<Long> {
        val uid = requireUid()
        val safeCoins = coins.coerceIn(1L, 50L)
        val now = System.currentTimeMillis()
        return try {
            val userRef = firestore.collection("users").document(uid)
            firestore.runTransaction { txRun ->
                val snap = txRun.get(userRef)
                val oldPts = snap.getLong("totalPoints") ?: 0L
                txRun.update(
                    userRef,
                    mapOf(
                        "totalPoints" to (oldPts + safeCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            writeTransactionToFirestore(
                TransactionEntity(
                    id = "tx_" + UUID.randomUUID().toString().take(8),
                    userId = uid,
                    title = "Spin Wheel Reward",
                    subtitle = "Ad-verified spin win (+$safeCoins coins)",
                    category = "EARNING",
                    pointsChange = safeCoins,
                    cashChange = 0.0,
                    status = "COMPLETED",
                    timestamp = now,
                    referenceId = "EP-SPIN-" + UUID.randomUUID().toString().take(6).uppercase()
                )
            )
            Result.success(safeCoins)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimDailyMissionBonus(): Result<Long> {
        val uid = requireUid()
        val config = database.appConfigDao().getConfigSync() ?: AppConfigEntity()
        val user = database.userDao().getUserSync() ?: return Result.failure(Exception("User not found"))
        val today = todayDayKey()
        if (user.dailyMissionsClaimedDayKey == today) {
            return Result.failure(Exception("Today's Daily Mission bonus is already claimed!"))
        }
        val spinsToday = if (user.lastSpinDayKey == today) user.spinsUsedToday else 0
        val adsToday = if (user.lastAdDayKey == today) user.dailyAdsWatchedToday else 0
        if (spinsToday < 1 || adsToday < 1) {
            return Result.failure(Exception("Complete 1 Spin & 1 Video Ad today to unlock bonus!"))
        }
        val bonus = config.dailyMissionBonusCoins.coerceIn(1L, 50L)
        val now = System.currentTimeMillis()
        return try {
            val userRef = firestore.collection("users").document(uid)
            firestore.runTransaction { txRun ->
                val snap = txRun.get(userRef)
                if (snap.getString("dailyMissionsClaimedDayKey") == today) {
                    throw IllegalStateException("Already claimed today")
                }
                val oldPts = snap.getLong("totalPoints") ?: 0L
                txRun.update(
                    userRef,
                    mapOf(
                        "totalPoints" to (oldPts + bonus),
                        "dailyMissionsClaimedDayKey" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            writeTransactionToFirestore(
                TransactionEntity(
                    id = "tx_" + UUID.randomUUID().toString().take(8),
                    userId = uid,
                    title = "Daily Mission Bonus",
                    subtitle = "Completed daily spins & video ad mission",
                    category = "EARNING",
                    pointsChange = bonus,
                    cashChange = 0.0,
                    status = "COMPLETED",
                    timestamp = now,
                    referenceId = "EP-MSN-" + UUID.randomUUID().toString().take(6).uppercase()
                )
            )
            Result.success(bonus)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun convertPointsToCash(pointsToConvert: Long): Result<Double> {
        val uid = requireUid()
        val config = database.appConfigDao().getConfigSync() ?: AppConfigEntity()
        val rate = config.pointsPerDollar.coerceAtLeast(10)
        val user = database.userDao().getUserSync() ?: return Result.failure(Exception("User not found"))

        if (pointsToConvert < rate) {
            return Result.failure(Exception("Minimum conversion is $rate points ($1.00)"))
        }
        if (user.totalPoints < pointsToConvert) {
            return Result.failure(Exception("Insufficient points balance"))
        }

        val cashEarned = ((pointsToConvert.toDouble() / rate.toDouble()) * 100.0).roundToLong() / 100.0
        val now = System.currentTimeMillis()
        return try {
            val userRef = firestore.collection("users").document(uid)
            firestore.runTransaction { txRun ->
                val snap = txRun.get(userRef)
                val pts = snap.getLong("totalPoints") ?: 0L
                val cash = snap.getDouble("cashBalance") ?: 0.0
                if (pts < pointsToConvert) throw IllegalStateException("Insufficient points balance")
                txRun.update(
                    userRef,
                    mapOf(
                        "totalPoints" to (pts - pointsToConvert),
                        "cashBalance" to (cash + cashEarned),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            val tx = TransactionEntity(
                id = "tx_" + UUID.randomUUID().toString().take(8),
                userId = uid,
                title = "Points Converted to Cash",
                subtitle = "Converted $pointsToConvert pts ($rate pts = $1)",
                category = "CONVERSION",
                pointsChange = -pointsToConvert,
                cashChange = cashEarned,
                status = "COMPLETED",
                timestamp = now,
                referenceId = "EP-CNV-" + UUID.randomUUID().toString().take(6).uppercase()
            )
            writeTransactionToFirestore(tx)
            Result.success(cashEarned)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        method: String,
        amount: Double,
        upiId: String = "",
        accountHolderName: String = "",
        accountNumber: String = "",
        ifscCode: String = ""
    ): Result<WithdrawalEntity> {
        val uid = requireUid()
        val config = database.appConfigDao().getConfigSync() ?: AppConfigEntity()
        val minimumLimit = config.minimumWithdrawalUsd.coerceAtLeast(1.0)
        if (amount < minimumLimit) {
            return Result.failure(Exception("Minimum withdrawal limit is $${"%.2f".format(minimumLimit)}"))
        }
        if (method == "UPI" && (upiId.isBlank() || !upiId.contains("@"))) {
            return Result.failure(Exception("Please enter a valid UPI ID (e.g. name@upi)"))
        }
        if (method == "BANK_TRANSFER" && (accountNumber.length < 8 || ifscCode.length < 4 || accountHolderName.isBlank())) {
            return Result.failure(Exception("Please enter valid Bank Account details and IFSC code"))
        }

        val now = System.currentTimeMillis()
        val withdrawalId = "wd_" + UUID.randomUUID().toString().take(8)
        val withdrawal = WithdrawalEntity(
            id = withdrawalId,
            userId = uid,
            method = method,
            amount = amount,
            upiId = upiId.trim(),
            accountHolderName = accountHolderName.trim(),
            accountNumber = accountNumber.trim(),
            ifscCode = ifscCode.trim(),
            status = "PENDING",
            requestDate = now,
            remarks = "Withdrawal request submitted for owner review."
        )

        return try {
            val userRef = firestore.collection("users").document(uid)
            firestore.runTransaction { txRun ->
                val snap = txRun.get(userRef)
                val curCash = snap.getDouble("cashBalance") ?: 0.0
                if (curCash < amount) {
                    throw IllegalStateException("Insufficient cash balance (Available: $${"%.2f".format(curCash)})")
                }
                txRun.update(
                    userRef,
                    mapOf(
                        "cashBalance" to (curCash - amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            val wdPayload = mapOf(
                "userId" to uid,
                "method" to withdrawal.method,
                "amount" to withdrawal.amount,
                "upiId" to withdrawal.upiId,
                "accountHolderName" to withdrawal.accountHolderName,
                "accountNumber" to withdrawal.accountNumber,
                "ifscCode" to withdrawal.ifscCode,
                "status" to "PENDING",
                "requestDate" to now,
                "processedDate" to 0L,
                "transactionRef" to "",
                "remarks" to withdrawal.remarks
            )
            firestore.collection("withdrawals").document(withdrawalId).set(wdPayload).await()
            database.withdrawalDao().insertWithdrawal(withdrawal)

            val tx = TransactionEntity(
                id = "tx_" + UUID.randomUUID().toString().take(8),
                userId = uid,
                title = "$method Withdrawal Request",
                subtitle = if (method == "UPI") "To $upiId" else "To A/C *${accountNumber.takeLast(4)}",
                category = "WITHDRAWAL",
                pointsChange = 0L,
                cashChange = -amount,
                status = "PENDING",
                timestamp = now,
                referenceId = "EP-WD-" + withdrawalId.takeLast(6).uppercase()
            )
            writeTransactionToFirestore(tx)

            writeNotificationToFirestore(
                NotificationEntity(
                    id = "notif_" + UUID.randomUUID().toString().take(8),
                    userId = uid,
                    title = "Withdrawal Submitted",
                    message = "Your $method withdrawal request for $${"%.2f".format(amount)} is pending review.",
                    category = "WITHDRAWAL",
                    timestamp = now,
                    isRead = false
                )
            )
            Result.success(withdrawal)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawals/$withdrawalId")
            Result.failure(e)
        }
    }

    suspend fun adminProcessWithdrawal(
        withdrawal: WithdrawalEntity,
        approve: Boolean,
        remarks: String = ""
    ): Result<Unit> {
        requireUid()
        val now = System.currentTimeMillis()
        val newStatus = if (approve) "COMPLETED" else "REJECTED"
        val txRef = if (approve) "PAY-" + UUID.randomUUID().toString().take(8).uppercase() else ""

        return try {
            firestore.collection("withdrawals").document(withdrawal.id)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "processedDate" to now,
                        "transactionRef" to txRef,
                        "remarks" to remarks.ifBlank {
                            if (approve) "Paid by Owner" else "Rejected and refunded"
                        }
                    )
                ).await()

            if (!approve) {
                // Refund user's cashBalance
                val userRef = firestore.collection("users").document(withdrawal.userId)
                firestore.runTransaction { txRun ->
                    val snap = txRun.get(userRef)
                    val curCash = snap.getDouble("cashBalance") ?: 0.0
                    txRun.update(
                        userRef,
                        mapOf(
                            "cashBalance" to (curCash + withdrawal.amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()

                writeTransactionToFirestore(
                    TransactionEntity(
                        id = "tx_" + UUID.randomUUID().toString().take(8),
                        userId = withdrawal.userId,
                        title = "Withdrawal Refunded",
                        subtitle = remarks.ifBlank { "Request rejected by owner" },
                        category = "WITHDRAWAL",
                        pointsChange = 0L,
                        cashChange = withdrawal.amount,
                        status = "COMPLETED",
                        timestamp = now,
                        referenceId = "EP-REFUND-" + withdrawal.id.takeLast(4).uppercase()
                    )
                )
            }

            writeNotificationToFirestore(
                NotificationEntity(
                    id = "notif_" + UUID.randomUUID().toString().take(8),
                    userId = withdrawal.userId,
                    title = if (approve) "Withdrawal Approved & Paid!" else "Withdrawal Rejected & Refunded",
                    message = if (approve) {
                        "Your ${withdrawal.method} payout of $${"%.2f".format(withdrawal.amount)} has been sent (Ref: $txRef)."
                    } else {
                        "Rejected: ${remarks.ifBlank { "Verification failed" }}. $${"%.2f".format(withdrawal.amount)} refunded to your wallet."
                    },
                    category = "WITHDRAWAL",
                    timestamp = now,
                    isRead = false
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "withdrawals/${withdrawal.id}")
            Result.failure(e)
        }
    }

    suspend fun createCampaign(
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
    ): Result<CampaignEntity> {
        val uid = requireUid()
        if (appName.isBlank() || playStoreUrl.isBlank()) {
            return Result.failure(Exception("App Name and Play Store / Tracking URL are required"))
        }
        if (grossPayoutUsd <= 0.0 || totalBudget < grossPayoutUsd) {
            return Result.failure(Exception("Total budget must be at least equal to the CPA rate (> $0.00)"))
        }
        val config = database.appConfigDao().getConfigSync() ?: AppConfigEntity()
        val (userCash, _, userPts) = calculateUserShare(grossPayoutUsd, marginPercent, config.pointsPerDollar)
        val targetInstalls = if (grossPayoutUsd > 0) (totalBudget / grossPayoutUsd).toInt() else 100
        val campId = "camp_" + UUID.randomUUID().toString().take(8)
        val now = System.currentTimeMillis()

        val campaign = CampaignEntity(
            id = campId,
            appName = appName.trim(),
            packageName = packageName.trim().ifBlank { "com." + appName.lowercase().replace(Regex("[^a-z0-9]"), "") },
            playStoreUrl = playStoreUrl.trim(),
            iconUrl = iconUrl.trim(),
            description = description.trim(),
            grossPayoutUsd = grossPayoutUsd,
            ownerMarginPercent = marginPercent.coerceIn(0, 95),
            rewardPoints = userPts,
            rewardCash = userCash,
            durationDays = durationDays,
            totalBudget = totalBudget,
            spentBudget = 0.0,
            targetInstalls = targetInstalls,
            completedInstalls = 0,
            status = "ACTIVE",
            instructions = instructions.trim(),
            eligibility = eligibility.trim(),
            createdBy = uid,
            createdAt = now
        )

        return try {
            val payload = mapOf(
                "appName" to campaign.appName,
                "packageName" to campaign.packageName,
                "playStoreUrl" to campaign.playStoreUrl,
                "iconUrl" to campaign.iconUrl,
                "description" to campaign.description,
                "grossPayoutUsd" to campaign.grossPayoutUsd,
                "ownerMarginPercent" to campaign.ownerMarginPercent,
                "rewardPoints" to campaign.rewardPoints,
                "rewardCash" to campaign.rewardCash,
                "durationDays" to campaign.durationDays,
                "totalBudget" to campaign.totalBudget,
                "spentBudget" to 0.0,
                "targetInstalls" to campaign.targetInstalls,
                "completedInstalls" to 0,
                "status" to "ACTIVE",
                "instructions" to campaign.instructions,
                "eligibility" to campaign.eligibility,
                "createdBy" to uid,
                "createdAt" to now
            )
            firestore.collection("campaigns").document(campId).set(payload).await()
            database.campaignDao().insertCampaign(campaign)
            Result.success(campaign)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "campaigns/$campId")
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(rawCode: String): Result<Double> {
        val uid = requireUid()
        val code = rawCode.trim().uppercase()
        if (code.isBlank()) return Result.failure(Exception("Please enter a referral code"))

        val user = database.userDao().getUserSync() ?: return Result.failure(Exception("User not found"))
        if (code == user.referralCode.uppercase()) {
            return Result.failure(Exception("You cannot use your own referral code."))
        }
        if (user.referredBy.isNotEmpty()) {
            return Result.failure(Exception("A referral code has already been applied to this account."))
        }

        return try {
            val codeDoc = firestore.collection("referral_codes").document(code).get().await()
            if (!codeDoc.exists()) {
                return Result.failure(Exception("Invalid referral code. No user found with code $code."))
            }
            val referrerUid = codeDoc.getString("userId") ?: ""
            if (referrerUid.isBlank() || referrerUid == uid) {
                return Result.failure(Exception("Invalid referral code."))
            }

            val config = database.appConfigDao().getConfigSync() ?: AppConfigEntity()
            val bonusCash = config.referralBonusUsd.coerceAtLeast(0.0)
            val now = System.currentTimeMillis()

            firestore.collection("users").document(uid).update(
                mapOf(
                    "referredBy" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            firestore.collection("referrals").document(uid).set(
                mapOf(
                    "referrerUserId" to referrerUid,
                    "referrerCode" to code,
                    "referredUserId" to uid,
                    "referredUsername" to user.username,
                    "rewardCash" to bonusCash,
                    "status" to "ACTIVE",
                    "createdAt" to now
                )
            ).await()

            Result.success(bonusCash)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referrals/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(username: String, phoneNumber: String): Result<Unit> {
        val uid = requireUid()
        val user = database.userDao().getUserSync() ?: return Result.failure(Exception("User not found"))
        val cleanName = username.trim().ifBlank { user.username }
        val cleanPhone = phoneNumber.trim()
        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "username" to cleanName,
                    "phoneNumber" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            database.userDao().updateUser(user.copy(username = cleanName, phoneNumber = cleanPhone))
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun markNotificationsRead() {
        val uid = auth.currentUser?.uid ?: return
        database.notificationDao().markAllAsRead()
        try {
            val unread = firestore.collection("notifications")
                .whereEqualTo("userId", uid)
                .whereEqualTo("isRead", false)
                .get().await()
            unread.documents.forEach { doc ->
                doc.reference.update("isRead", true)
            }
        } catch (_: Exception) {}
    }

    suspend fun clearNotifications() {
        val uid = auth.currentUser?.uid ?: return
        database.notificationDao().clearAll()
        try {
            val docs = firestore.collection("notifications")
                .whereEqualTo("userId", uid)
                .get().await()
            docs.documents.forEach { it.reference.delete() }
        } catch (_: Exception) {}
    }

    suspend fun deleteAccountData(): Result<Unit> {
        val uid = requireUid()
        return try {
            try {
                firestore.collection("leaderboard").document(uid).delete().await()
            } catch (_: Exception) {}
            firestore.collection("users").document(uid).delete().await()
            clearLocalTables()
            try {
                auth.currentUser?.delete()?.await()
            } catch (e: Exception) {
                Log.w("Auth", "Auth user deletion requires recent login: ${e.message}")
            }
            auth.signOut()
            stopSession(clearLocalData = true)
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun writeTransactionToFirestore(tx: TransactionEntity) {
        val payload = mapOf(
            "userId" to tx.userId,
            "title" to tx.title,
            "subtitle" to tx.subtitle,
            "category" to tx.category,
            "pointsChange" to tx.pointsChange,
            "cashChange" to tx.cashChange,
            "status" to tx.status,
            "referenceId" to tx.referenceId,
            "timestamp" to tx.timestamp
        )
        firestore.collection("transactions").document(tx.id).set(payload).await()
    }

    private suspend fun writeNotificationToFirestore(notif: NotificationEntity) {
        val payload = mapOf(
            "userId" to notif.userId,
            "title" to notif.title,
            "message" to notif.message,
            "category" to notif.category,
            "timestamp" to notif.timestamp,
            "isRead" to notif.isRead
        )
        firestore.collection("notifications").document(notif.id).set(payload).await()
    }
}
