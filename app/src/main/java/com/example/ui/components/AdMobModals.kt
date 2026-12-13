package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.example.data.models.AppConfigEntity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object AdMobController {

    fun showRewardedAd(
        activity: Activity?,
        config: AppConfigEntity,
        onStatusMessage: (String) -> Unit,
        onRewardEarned: (Long) -> Unit
    ) {
        val isAdMobOnly = config.adNetworkProvider.equals("ADMOB", ignoreCase = true)
        val isDualBoth = config.adNetworkProvider.equals("BOTH", ignoreCase = true)

        if (!isAdMobOnly) {
            UnityAdsController.showRewardedAd(
                activity = activity,
                config = config,
                onStatusMessage = onStatusMessage,
                onRewardEarned = onRewardEarned,
                onFallbackToAdMob = if (isDualBoth) {
                    { showAdMobRewardedInternal(activity, config, onStatusMessage, onRewardEarned) }
                } else null
            )
            return
        }

        showAdMobRewardedInternal(activity, config, onStatusMessage, onRewardEarned)
    }

    private fun showAdMobRewardedInternal(
        activity: Activity?,
        config: AppConfigEntity,
        onStatusMessage: (String) -> Unit,
        onRewardEarned: (Long) -> Unit
    ) {
        if (activity == null) {
            onStatusMessage("Unable to open ad window.")
            return
        }
        if (!config.adsEnabled) {
            onStatusMessage("Ads are currently disabled by the app owner.")
            return
        }

        val unitId = if (config.useTestAds) {
            AdMobTestIds.TEST_REWARDED_ID
        } else {
            config.admobRewardedUnitId.trim()
        }

        if (unitId.isBlank()) {
            onStatusMessage("Rewarded Ad Unit ID is not configured in Owner Tools yet.")
            return
        }

        onStatusMessage("Loading Google AdMob Rewarded Ad...")
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            activity,
            unitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    var earned = false
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            onStatusMessage("Ad failed to display: ${error.message}")
                        }

                        override fun onAdDismissedFullScreenContent() {
                            if (earned) {
                                onRewardEarned(config.rewardedAdPromoTokens.coerceAtLeast(1L))
                            } else {
                                onStatusMessage("Ad closed before completion. No tokens awarded.")
                            }
                        }
                    }
                    ad.show(activity) {
                        earned = true
                    }
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    onStatusMessage("No AdMob ad available right now (${error.message}). Try again shortly.")
                }
            }
        )
    }

    fun showInterstitialWithCooldown(
        activity: Activity?,
        config: AppConfigEntity,
        cooldownMs: Long = 180_000L,
        onStatusMessage: (String) -> Unit = {},
        onClosed: () -> Unit = {}
    ) {
        val isAdMobOnly = config.adNetworkProvider.equals("ADMOB", ignoreCase = true)
        val isDualBoth = config.adNetworkProvider.equals("BOTH", ignoreCase = true)

        if (!isAdMobOnly) {
            UnityAdsController.showInterstitialWithCooldown(
                activity = activity,
                config = config,
                cooldownMs = cooldownMs,
                onStatusMessage = onStatusMessage,
                onClosed = onClosed,
                onFallbackToAdMob = if (isDualBoth) {
                    { showAdMobInterstitialInternal(activity, config, onStatusMessage, onClosed) }
                } else null
            )
            return
        }
        showAdMobInterstitialInternal(activity, config, onStatusMessage, onClosed)
    }

    fun showInterstitialAd(
        activity: Activity?,
        config: AppConfigEntity,
        onStatusMessage: (String) -> Unit,
        onClosed: () -> Unit = {}
    ) {
        val isAdMobOnly = config.adNetworkProvider.equals("ADMOB", ignoreCase = true)
        val isDualBoth = config.adNetworkProvider.equals("BOTH", ignoreCase = true)

        if (!isAdMobOnly) {
            UnityAdsController.showInterstitialAd(
                activity = activity,
                config = config,
                onStatusMessage = onStatusMessage,
                onClosed = onClosed,
                onFallbackToAdMob = if (isDualBoth) {
                    { showAdMobInterstitialInternal(activity, config, onStatusMessage, onClosed) }
                } else null
            )
            return
        }

        showAdMobInterstitialInternal(activity, config, onStatusMessage, onClosed)
    }

    private fun showAdMobInterstitialInternal(
        activity: Activity?,
        config: AppConfigEntity,
        onStatusMessage: (String) -> Unit,
        onClosed: () -> Unit
    ) {
        if (activity == null || !config.adsEnabled) {
            onClosed()
            return
        }

        val unitId = if (config.useTestAds) {
            AdMobTestIds.TEST_INTERSTITIAL_ID
        } else {
            config.admobInterstitialUnitId.trim()
        }

        if (unitId.isBlank()) {
            onStatusMessage("Interstitial Ad Unit ID not configured in Owner Tools.")
            onClosed()
            return
        }

        val request = AdRequest.Builder().build()
        InterstitialAd.load(
            activity,
            unitId,
            request,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            onClosed()
                        }

                        override fun onAdFailedToShowFullScreenContent(error: AdError) {
                            onClosed()
                        }
                    }
                    ad.show(activity)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    onStatusMessage("Interstitial ad unavailable: ${error.message}")
                    onClosed()
                }
            }
        )
    }
}
