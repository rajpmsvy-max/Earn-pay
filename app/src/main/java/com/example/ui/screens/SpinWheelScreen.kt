package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AppConfigEntity
import com.example.data.models.UserEntity
import com.example.data.repository.EarnPayRepository
import com.example.ui.EarnPayViewModel
import com.example.ui.Screen
import com.example.ui.components.AdMobBannerView
import com.example.ui.components.AdMobController
import com.example.ui.components.findActivity
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CoralRed
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueDark
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.PurpleAccent
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SpinWheelScreen(
    viewModel: EarnPayViewModel,
    user: UserEntity?,
    config: AppConfigEntity,
    isConfigReady: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()

    BackHandler {
        viewModel.navigateTo(Screen.Home)
    }

    val slices = remember(config.spinSliceRewardsCsv) {
        val parsed = config.spinSliceRewardsCsv
            .split(",")
            .mapNotNull { it.trim().toLongOrNull()?.coerceIn(1L, 50L) }
        val fallback = listOf(1L, 2L, 3L, 5L, 8L, 10L, 12L, 20L)
        if (parsed.size >= 8) {
            parsed.take(8)
        } else if (parsed.isNotEmpty()) {
            List(8) { idx -> parsed[idx % parsed.size] }
        } else {
            fallback
        }
    }

    val todayKey = remember { EarnPayRepository.todayDayKey() }
    val spinsUsedToday = if (user?.lastSpinDayKey == todayKey) (user.spinsUsedToday) else 0
    val dailyLimit = config.dailySpinLimit.coerceIn(1, 50)
    val spinsLeft = (dailyLimit - spinsUsedToday).coerceAtLeast(0)
    val pointsPerDollar = config.pointsPerDollar.coerceAtLeast(100)

    val rotationAnim = remember { Animatable(0f) }
    var isPreparingSpin by remember { mutableStateOf(false) }
    var isSpinning by remember { mutableStateOf(false) }
    var wonCoinsPendingClaim by remember { mutableStateOf<Long?>(null) }
    var isClaimingReward by remember { mutableStateOf(false) }

    val sliceColors = remember {
        listOf(
            Color(0xFF4338CA), // Royal Indigo
            Color(0xFFEC4899), // Vibrant Pink
            Color(0xFF059669), // Emerald
            Color(0xFFF59E0B), // Bright Gold
            Color(0xFF7C3AED), // Violet
            Color(0xFF0284C7), // Sky Cyan
            Color(0xFFE11D48), // Rose Coral
            Color(0xFF0D9488)  // Teal
        )
    }

    fun pickWeightedSliceIndex(rewards: List<Long>): Int {
        // Favor profitable lower/medium coin slices so Owner keeps strong ad margin
        val sortedByValue = rewards.withIndex().sortedBy { it.value }
        val rankWeights = listOf(28, 24, 18, 12, 8, 5, 3, 2)
        val totalWeight = rankWeights.sum()
        var roll = Random.nextInt(totalWeight)
        for ((rankIdx, indexedVal) in sortedByValue.withIndex()) {
            val w = rankWeights.getOrElse(rankIdx) { 1 }
            if (roll < w) return indexedVal.index
            roll -= w
        }
        return sortedByValue.first().index
    }

    fun startWheelAnimation(targetSliceIndex: Int, prizeCoins: Long) {
        scope.launch {
            isSpinning = true
            isPreparingSpin = false
            val sliceSweep = 360f / slices.size
            val sliceCenter = targetSliceIndex * sliceSweep + sliceSweep / 2f
            val jitter = Random.nextFloat() * 18f - 9f
            val desiredMod = ((270f - sliceCenter + jitter) % 360f + 360f) % 360f
            val currentMod = ((rotationAnim.value % 360f) + 360f) % 360f
            val deltaMod = ((desiredMod - currentMod) + 360f) % 360f
            val targetRotation = rotationAnim.value + (5 * 360f) + deltaMod
            rotationAnim.animateTo(
                targetValue = targetRotation,
                animationSpec = tween(durationMillis = 3600, easing = FastOutSlowInEasing)
            )
            isSpinning = false
            wonCoinsPendingClaim = prizeCoins
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("spin_wheel_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Colorful Header Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(PrimaryBlue, PurpleAccent, PinkAccent)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Casino,
                                        contentDescription = "Spin Wheel",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Lucky Spin & Win",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "$pointsPerDollar Coins = $1.00 USD",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "$spinsLeft/$dailyLimit Left",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black.copy(alpha = 0.18f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Stars, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Your Wallet: ${user?.totalPoints ?: 0} Coins",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "$${"%.2f".format((user?.totalPoints ?: 0L).toDouble() / pointsPerDollar)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFA7F3D0)
                            )
                        }
                    }
                }
            }
        }

        // Wheel Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(296.dp)
                            .testTag("spin_wheel_canvas_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerRadius = min(size.width, size.height) / 2f - 14.dp.toPx()
                            val wheelRadius = outerRadius - 8.dp.toPx()
                            val topLeft = Offset(center.x - wheelRadius, center.y - wheelRadius)
                            val arcSize = Size(wheelRadius * 2f, wheelRadius * 2f)
                            val sweep = 360f / slices.size
                            val rotation = rotationAnim.value

                            // Outer golden metallic rim
                            drawCircle(
                                brush = Brush.linearGradient(listOf(BrightGold, AmberGold, PinkAccent)),
                                radius = outerRadius,
                                center = center
                            )

                            // Wheel slices
                            slices.forEachIndexed { idx, coinVal ->
                                val startAngle = rotation + idx * sweep
                                val sliceColor = sliceColors[idx % sliceColors.size]
                                drawArc(
                                    color = sliceColor,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = arcSize
                                )
                                drawArc(
                                    color = Color.White.copy(alpha = 0.7f),
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = 2.dp.toPx())
                                )

                                // Coin value text along slice radius
                                val midAngleDeg = startAngle + sweep / 2f
                                val midAngleRad = Math.toRadians(midAngleDeg.toDouble())
                                val textRadius = wheelRadius * 0.64f
                                val tx = center.x + (textRadius * cos(midAngleRad)).toFloat()
                                val ty = center.y + (textRadius * sin(midAngleRad)).toFloat()

                                val paint = Paint().apply {
                                    color = android.graphics.Color.WHITE
                                    textSize = 18.sp.toPx()
                                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                    textAlign = Paint.Align.CENTER
                                    isAntiAlias = true
                                    setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(140, 0, 0, 0))
                                }
                                drawContext.canvas.nativeCanvas.save()
                                drawContext.canvas.nativeCanvas.translate(tx, ty)
                                drawContext.canvas.nativeCanvas.rotate(midAngleDeg + 90f)
                                drawContext.canvas.nativeCanvas.drawText("+$coinVal", 0f, 6.dp.toPx(), paint)
                                drawContext.canvas.nativeCanvas.restore()
                            }

                            // Rim decorative pegs
                            for (pegIdx in 0 until 16) {
                                val angleRad = Math.toRadians((rotation + pegIdx * 22.5f).toDouble())
                                val pegR = (outerRadius + wheelRadius) / 2f
                                val px = center.x + (pegR * cos(angleRad)).toFloat()
                                val py = center.y + (pegR * sin(angleRad)).toFloat()
                                drawCircle(
                                    color = if (pegIdx % 2 == 0) Color.White else Color(0xFFFEF08A),
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(px, py)
                                )
                            }

                            // Center hub
                            drawCircle(
                                color = Color.White,
                                radius = 28.dp.toPx(),
                                center = center
                            )
                            drawCircle(
                                brush = Brush.linearGradient(listOf(PrimaryBlue, PurpleAccent)),
                                radius = 23.dp.toPx(),
                                center = center
                            )

                            // Top pointer arrow (pointing down to 12 o'clock)
                            val pointerTipY = center.y - wheelRadius + 10.dp.toPx()
                            val pointerTopY = center.y - outerRadius - 10.dp.toPx()
                            val pointerPath = Path().apply {
                                moveTo(center.x, pointerTipY)
                                lineTo(center.x - 14.dp.toPx(), pointerTopY)
                                lineTo(center.x + 14.dp.toPx(), pointerTopY)
                                close()
                            }
                            drawPath(pointerPath, color = Color(0xFFDC2626))
                            drawPath(pointerPath, color = Color.White, style = Stroke(width = 2.dp.toPx()))
                        }

                        // Center SPIN label
                        Text(
                            text = "WIN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Prize Claim Box when wheel stops!
                    val pendingPrize = wonCoinsPendingClaim
                    AnimatedVisibility(
                        visible = pendingPrize != null,
                        enter = fadeIn() + scaleIn()
                    ) {
                        if (pendingPrize != null) {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = EmeraldGreen.copy(alpha = 0.12f)),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, EmeraldGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .testTag("spin_prize_claim_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = "Prize Won",
                                        tint = AmberGold,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "You Won +$pendingPrize Coins!",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldGreen
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val needsClaimAd = config.requireAdToClaimSpin && config.adsEnabled
                                    Text(
                                        text = if (needsClaimAd) {
                                            "Watch 1 short Rewarded Video Ad to unlock and add +$pendingPrize Coins to your wallet!"
                                        } else {
                                            "Tap below to add +$pendingPrize Coins directly to your wallet."
                                        },
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            if (isClaimingReward) return@Button
                                            isClaimingReward = true
                                            if (needsClaimAd) {
                                                AdMobController.showRewardedAd(
                                                    activity = activity,
                                                    config = config,
                                                    onStatusMessage = { msg ->
                                                        viewModel.showToast(msg)
                                                        if (msg.contains("No ", ignoreCase = true) ||
                                                            msg.contains("failed", ignoreCase = true) ||
                                                            msg.contains("skipped", ignoreCase = true) ||
                                                            msg.contains("closed before", ignoreCase = true) ||
                                                            msg.contains("missing", ignoreCase = true) ||
                                                            msg.contains("unavailable", ignoreCase = true)
                                                        ) {
                                                            isClaimingReward = false
                                                        }
                                                    },
                                                    onRewardEarned = {
                                                        viewModel.claimSpinRewardCoins(pendingPrize) {
                                                            wonCoinsPendingClaim = null
                                                            isClaimingReward = false
                                                        }
                                                    }
                                                )
                                            } else {
                                                viewModel.claimSpinRewardCoins(pendingPrize) {
                                                    wonCoinsPendingClaim = null
                                                    isClaimingReward = false
                                                }
                                            }
                                        },
                                        enabled = !isClaimingReward,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldGreen,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag(
                                                if (needsClaimAd) "claim_spin_watch_ad_button"
                                                else "claim_spin_direct_button"
                                            )
                                    ) {
                                        if (isClaimingReward) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Loading Ad / Crediting...", fontWeight = FontWeight.Bold)
                                        } else {
                                            Icon(
                                                imageVector = if (needsClaimAd) Icons.Default.OndemandVideo else Icons.Default.Stars,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (needsClaimAd) "Watch Ad & Claim +$pendingPrize Coins" else "Claim +$pendingPrize Coins",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            wonCoinsPendingClaim = null
                                            isClaimingReward = false
                                        },
                                        modifier = Modifier.testTag("discard_spin_prize_button")
                                    ) {
                                        Text("Skip & Spin Later", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    // Primary START SPIN Button
                    Button(
                        onClick = {
                            if (isSpinning || isPreparingSpin || wonCoinsPendingClaim != null) return@Button
                            isPreparingSpin = true
                            viewModel.recordSpinUsed(
                                onAllowed = {
                                    val chosenIdx = pickWeightedSliceIndex(slices)
                                    val prize = slices[chosenIdx]
                                    if (config.requireAdBeforeSpin && config.adsEnabled) {
                                        AdMobController.showInterstitialAd(
                                            activity = activity,
                                            config = config,
                                            onStatusMessage = { msg -> viewModel.showToast(msg) },
                                            onClosed = {
                                                startWheelAnimation(chosenIdx, prize)
                                            }
                                        )
                                    } else {
                                        startWheelAnimation(chosenIdx, prize)
                                    }
                                },
                                onDenied = {
                                    isPreparingSpin = false
                                }
                            )
                        },
                        enabled = config.spinWheelEnabled && spinsLeft > 0 && !isSpinning && !isPreparingSpin && wonCoinsPendingClaim == null,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("start_spin_button")
                    ) {
                        if (isPreparingSpin || isSpinning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isSpinning) "Spinning Wheel..." else "Starting Spin...",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    !config.spinWheelEnabled -> "Spin Wheel Paused by Owner"
                                    spinsLeft <= 0 -> "Daily Limit Reached ($dailyLimit/$dailyLimit)"
                                    wonCoinsPendingClaim != null -> "Claim Your Prize Above First"
                                    else -> "START SPIN ($spinsLeft Left)"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }

        // Info & Rules Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PrimaryBlue.copy(alpha = 0.08f),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "How Spin & Win Works",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• Spin up to $dailyLimit times every day to win +${slices.min()} to +${slices.max()} Coins.\n" +
                                (if (config.requireAdToClaimSpin) "• Tap 'Watch Ad & Claim' after the wheel stops to add your won coins.\n" else "") +
                                "• Complete 1 Spin + 1 Video Ad daily to unlock the +${config.dailyMissionBonusCoins} Coin Mission Bonus on Home!\n" +
                                "• Convert every $pointsPerDollar Coins into $1.00 Cash in your Wallet.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        item {
            AdMobBannerView(
                config = config,
                isOwner = user?.isOwner == true,
                isConfigReady = isConfigReady
            )
        }
    }
}
