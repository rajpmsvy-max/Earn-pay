package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.data.models.AppConfigEntity
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions

object UnityAdsController {

    private const val TAG = "UnityAdsController"
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var isInitializing = false

    @Volatile
    private var initializedGameId: String? = null

    @Volatile
    private var initializedTestMode: Boolean? = null

    @Volatile
    private var lastInterstitialTimestampMs: Long = 0L

    private val pendingCallbacks = mutableListOf<(Boolean, String?) -> Unit>()

    fun ensureInitialized(
        context: Context,
        gameId: String,
        testMode: Boolean,
        onReady: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val cleanGameId = gameId.trim()
        if (cleanGameId.isBlank()) {
            mainHandler.post { onReady(false, "Unity Game ID is not configured in Owner Tools.") }
            return
        }

        if (UnityAds.isInitialized && initializedGameId == cleanGameId) {
            if (initializedTestMode != null && initializedTestMode != testMode) {
                Log.w(TAG, "Unity Ads was already initialized with testMode=$initializedTestMode; restart app for testMode=$testMode")
            }
            mainHandler.post { onReady(true, null) }
            return
        }

        synchronized(pendingCallbacks) {
            pendingCallbacks.add(onReady)
            if (isInitializing) return
            isInitializing = true
        }

        try {
            UnityAds.initialize(
                context.applicationContext,
                cleanGameId,
                testMode,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        initializedGameId = cleanGameId
                        initializedTestMode = testMode
                        val callbacks = synchronized(pendingCallbacks) {
                            isInitializing = false
                            pendingCallbacks.toList().also { pendingCallbacks.clear() }
                        }
                        mainHandler.post {
                            callbacks.forEach { it(true, null) }
                        }
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError?,
                        message: String?
                    ) {
                        val errMsg = message ?: error?.name ?: "Unity Ads initialization failed."
                        Log.e(TAG, "Unity Ads init failed: $errMsg")
                        val callbacks = synchronized(pendingCallbacks) {
                            isInitializing = false
                            pendingCallbacks.toList().also { pendingCallbacks.clear() }
                        }
                        mainHandler.post {
                            callbacks.forEach { it(false, errMsg) }
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unity Ads init threw exception", e)
            val callbacks = synchronized(pendingCallbacks) {
                isInitializing = false
                pendingCallbacks.toList().also { pendingCallbacks.clear() }
            }
            val errMsg = e.localizedMessage ?: "Unity Ads SDK unavailable."
            mainHandler.post {
                callbacks.forEach { it(false, errMsg) }
            }
        }
    }

    fun showRewardedAd(
        activity: Activity?,
        config: AppConfigEntity,
        onStatusMessage: (String) -> Unit,
        onRewardEarned: (Long) -> Unit,
        onFallbackToAdMob: (() -> Unit)? = null
    ) {
        if (activity == null) {
            onStatusMessage("Unable to open ad window.")
            return
        }
        if (!config.adsEnabled) {
            onStatusMessage("Ads are currently disabled by the app owner.")
            return
        }

        val gameId = config.unityGameId.trim()
        val placementId = config.unityRewardedPlacementId.trim()
        if (gameId.isBlank() || placementId.isBlank()) {
            if (onFallbackToAdMob != null) {
                onFallbackToAdMob()
            } else {
                onStatusMessage("Unity Game ID or Rewarded Placement ID missing in Owner Panel.")
            }
            return
        }

        onStatusMessage("Loading Unity Ads Rewarded Video...")
        ensureInitialized(activity, gameId, config.useTestAds) { ok, err ->
            if (!ok) {
                if (onFallbackToAdMob != null) {
                    onFallbackToAdMob()
                } else {
                    onStatusMessage(err ?: "Unity Ads could not initialize.")
                }
                return@ensureInitialized
            }
            if (activity.isFinishing || activity.isDestroyed) return@ensureInitialized

            UnityAds.load(placementId, object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(loadedId: String?) {
                    mainHandler.post {
                        if (activity.isFinishing || activity.isDestroyed) return@post
                        UnityAds.show(
                            activity,
                            placementId,
                            UnityAdsShowOptions(),
                            object : IUnityAdsShowListener {
                                override fun onUnityAdsShowFailure(
                                    id: String?,
                                    error: UnityAds.UnityAdsShowError?,
                                    message: String?
                                ) {
                                    mainHandler.post {
                                        if (onFallbackToAdMob != null) {
                                            onFallbackToAdMob()
                                        } else {
                                            onStatusMessage("Unity ad failed to display: ${message ?: error?.name ?: "Error"}")
                                        }
                                    }
                                }

                                override fun onUnityAdsShowStart(id: String?) {}
                                override fun onUnityAdsShowClick(id: String?) {}

                                override fun onUnityAdsShowComplete(
                                    id: String?,
                                    state: UnityAds.UnityAdsShowCompletionState?
                                ) {
                                    mainHandler.post {
                                        if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                                            onRewardEarned(config.rewardedAdPromoTokens.coerceAtLeast(1L))
                                        } else {
                                            onStatusMessage("Ad skipped before completion. No tokens awarded.")
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

                override fun onUnityAdsFailedToLoad(
                    failedId: String?,
                    error: UnityAds.UnityAdsLoadError?,
                    message: String?
                ) {
                    mainHandler.post {
                        if (onFallbackToAdMob != null) {
                            onFallbackToAdMob()
                        } else {
                            onStatusMessage("No Unity ad available right now (${message ?: error?.name ?: "NO_FILL"}). Try again shortly.")
                        }
                    }
                }
            })
        }
    }

    fun showInterstitialWithCooldown(
        activity: Activity?,
        config: AppConfigEntity,
        cooldownMs: Long = 180_000L,
        onStatusMessage: (String) -> Unit = {},
        onClosed: () -> Unit = {},
        onFallbackToAdMob: (() -> Unit)? = null
    ) {
        val now = System.currentTimeMillis()
        if (now - lastInterstitialTimestampMs < cooldownMs) {
            onClosed()
            return
        }
        showInterstitialAd(
            activity = activity,
            config = config,
            onStatusMessage = onStatusMessage,
            onClosed = onClosed,
            onFallbackToAdMob = onFallbackToAdMob
        )
    }

    fun showInterstitialAd(
        activity: Activity?,
        config: AppConfigEntity,
        onStatusMessage: (String) -> Unit,
        onClosed: () -> Unit = {},
        onFallbackToAdMob: (() -> Unit)? = null
    ) {
        if (activity == null || !config.adsEnabled) {
            onClosed()
            return
        }
        val gameId = config.unityGameId.trim()
        val placementId = config.unityInterstitialPlacementId.trim()
        if (gameId.isBlank() || placementId.isBlank()) {
            if (onFallbackToAdMob != null) {
                onFallbackToAdMob()
            } else {
                onStatusMessage("Unity Interstitial Placement ID not configured.")
                onClosed()
            }
            return
        }

        ensureInitialized(activity, gameId, config.useTestAds) { ok, err ->
            if (!ok) {
                if (onFallbackToAdMob != null) {
                    onFallbackToAdMob()
                } else {
                    onStatusMessage(err ?: "Unity Ads init failed.")
                    onClosed()
                }
                return@ensureInitialized
            }
            if (activity.isFinishing || activity.isDestroyed) {
                onClosed()
                return@ensureInitialized
            }

            UnityAds.load(placementId, object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(loadedId: String?) {
                    mainHandler.post {
                        if (activity.isFinishing || activity.isDestroyed) {
                            onClosed()
                            return@post
                        }
                        lastInterstitialTimestampMs = System.currentTimeMillis()
                        UnityAds.show(
                            activity,
                            placementId,
                            UnityAdsShowOptions(),
                            object : IUnityAdsShowListener {
                                override fun onUnityAdsShowFailure(
                                    id: String?,
                                    error: UnityAds.UnityAdsShowError?,
                                    message: String?
                                ) {
                                    mainHandler.post { onClosed() }
                                }

                                override fun onUnityAdsShowStart(id: String?) {
                                    lastInterstitialTimestampMs = System.currentTimeMillis()
                                }
                                override fun onUnityAdsShowClick(id: String?) {}

                                override fun onUnityAdsShowComplete(
                                    id: String?,
                                    state: UnityAds.UnityAdsShowCompletionState?
                                ) {
                                    mainHandler.post { onClosed() }
                                }
                            }
                        )
                    }
                }

                override fun onUnityAdsFailedToLoad(
                    failedId: String?,
                    error: UnityAds.UnityAdsLoadError?,
                    message: String?
                ) {
                    mainHandler.post {
                        if (onFallbackToAdMob != null) {
                            onFallbackToAdMob()
                        } else {
                            onStatusMessage("Unity interstitial unavailable: ${message ?: error?.name ?: "NO_FILL"}")
                            onClosed()
                        }
                    }
                }
            })
        }
    }
}
