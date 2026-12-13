package com.example.ui.components

import android.util.Log
import android.view.Gravity
import android.widget.FrameLayout
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.models.AppConfigEntity
import com.example.ui.theme.DarkSurfaceBorder
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

object AdMobTestIds {
    const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
}

@Composable
fun AdMobBannerView(
    config: AppConfigEntity,
    isOwner: Boolean = false,
    isConfigReady: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!config.adsEnabled || !isConfigReady) return

    val isAdMobOnly = config.adNetworkProvider.equals("ADMOB", ignoreCase = true)
    val isDualBoth = config.adNetworkProvider.equals("BOTH", ignoreCase = true)
    if (!isAdMobOnly) {
        UnityBannerSlot(
            config = config,
            isOwner = isOwner,
            fallbackAdMob = isDualBoth,
            modifier = modifier
        )
        return
    }

    AdMobBannerSlot(config = config, isOwner = isOwner, modifier = modifier)
}

@Composable
private fun AdMobBannerSlot(
    config: AppConfigEntity,
    isOwner: Boolean,
    modifier: Modifier = Modifier
) {
    val unitId = remember(config.useTestAds, config.admobBannerUnitId) {
        if (config.useTestAds) {
            AdMobTestIds.TEST_BANNER_ID
        } else {
            config.admobBannerUnitId.trim()
        }
    }

    if (unitId.isBlank()) {
        if (isOwner) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(12.dp))
                    .testTag("admob_banner_unconfigured"),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "AdMob Banner: Add your Live Banner Ad Unit ID in Owner Tools (or enable Test Ads).",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        return
    }

    val isPreview = LocalInspectionMode.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(12.dp))
            .testTag("admob_banner_view"),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        if (isPreview) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Google AdMob Banner ($unitId)", fontSize = 11.sp)
            }
        } else {
            androidx.compose.runtime.key(unitId) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth(),
                    factory = { ctx ->
                        AdView(ctx).apply {
                            setAdSize(AdSize.BANNER)
                            adUnitId = unitId
                            loadAd(AdRequest.Builder().build())
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun UnityBannerSlot(
    config: AppConfigEntity,
    isOwner: Boolean,
    fallbackAdMob: Boolean = false,
    modifier: Modifier = Modifier
) {
    val gameId = config.unityGameId.trim()
    val placementId = config.unityBannerPlacementId.trim()
    if (gameId.isBlank() || placementId.isBlank()) {
        if (fallbackAdMob) {
            AdMobBannerSlot(config = config, isOwner = isOwner, modifier = modifier)
            return
        }
        if (isOwner) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(12.dp))
                    .testTag("unity_banner_unconfigured"),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "Unity Banner: Add your Unity Game ID & Banner Placement ID in Owner Tools.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        return
    }

    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var bannerLoaded by remember(gameId, placementId, config.useTestAds) { mutableStateOf(false) }
    var bannerError by remember(gameId, placementId, config.useTestAds) { mutableStateOf<String?>(null) }
    var retryAttempt by remember(gameId, placementId, config.useTestAds) { mutableIntStateOf(0) }

    LaunchedEffect(bannerError, bannerLoaded, fallbackAdMob) {
        if (bannerError != null && !bannerLoaded && !fallbackAdMob && retryAttempt < 3) {
            delay(30_000L)
            bannerError = null
            retryAttempt += 1
        }
    }

    if (!isPreview && activity != null && bannerError != null && !bannerLoaded) {
        if (fallbackAdMob) {
            AdMobBannerSlot(config = config, isOwner = isOwner, modifier = modifier)
            return
        }
        if (!isOwner && retryAttempt >= 3) return
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (bannerLoaded || isPreview || isOwner) Modifier.heightIn(min = 52.dp)
                else Modifier.heightIn(min = 1.dp)
            )
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (bannerLoaded || isPreview || isOwner) Modifier.border(1.dp, DarkSurfaceBorder, RoundedCornerShape(12.dp))
                else Modifier
            )
            .testTag("unity_banner_view"),
        color = if (bannerLoaded || isPreview || isOwner) MaterialTheme.colorScheme.surfaceVariant else androidx.compose.ui.graphics.Color.Transparent
    ) {
        if (isPreview || activity == null) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Unity Ads Banner ($placementId)", fontSize = 11.sp)
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                androidx.compose.runtime.key(gameId, placementId, config.useTestAds, retryAttempt) {
                    val bannerHolder = remember { arrayOfNulls<BannerView>(1) }
                    DisposableEffect(activity, gameId, placementId, config.useTestAds) {
                        onDispose {
                            bannerHolder[0]?.destroy()
                            bannerHolder[0] = null
                        }
                    }
                    AndroidView(
                        modifier = Modifier.fillMaxWidth(),
                        factory = { ctx ->
                            val container = FrameLayout(ctx)
                            UnityAdsController.ensureInitialized(ctx, gameId, config.useTestAds) { ok, err ->
                                if (!ok) {
                                    bannerError = err ?: "Unity Ads init failed"
                                    return@ensureInitialized
                                }
                                if (activity.isFinishing || activity.isDestroyed) return@ensureInitialized
                                bannerHolder[0]?.destroy()
                                val banner = BannerView(activity, placementId, UnityBannerSize(320, 50)).apply {
                                    listener = object : BannerView.IListener {
                                        override fun onBannerLoaded(bannerAdView: BannerView?) {
                                            if (bannerAdView == null) return
                                            bannerLoaded = true
                                            bannerError = null
                                            container.post {
                                                container.removeAllViews()
                                                val lp = FrameLayout.LayoutParams(
                                                    FrameLayout.LayoutParams.WRAP_CONTENT,
                                                    FrameLayout.LayoutParams.WRAP_CONTENT
                                                ).apply { gravity = Gravity.CENTER }
                                                container.addView(bannerAdView, lp)
                                            }
                                        }

                                        override fun onBannerShown(bannerAdView: BannerView?) {}

                                        override fun onBannerClick(bannerAdView: BannerView?) {}

                                        override fun onBannerFailedToLoad(
                                            bannerAdView: BannerView?,
                                            errorInfo: BannerErrorInfo?
                                        ) {
                                            val msg = errorInfo?.errorMessage ?: "NO_FILL"
                                            bannerError = msg
                                            Log.w("UnityBanner", "Banner failed: $msg")
                                        }

                                        override fun onBannerLeftApplication(bannerAdView: BannerView?) {}
                                    }
                                }
                                bannerHolder[0] = banner
                                banner.load()
                            }
                            container
                        }
                    )
                }
                if (!bannerLoaded && bannerError != null && isOwner) {
                    Text(
                        text = "Unity Banner ($placementId): $bannerError",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
