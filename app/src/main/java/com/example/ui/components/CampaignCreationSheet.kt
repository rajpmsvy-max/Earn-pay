package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.repository.EarnPayRepository
import com.example.ui.EarnPayViewModel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import com.example.ui.theme.PurpleAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampaignCreationSheet(
    viewModel: EarnPayViewModel,
    config: AppConfigEntity,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var appName by remember { mutableStateOf("") }
    var packageName by remember { mutableStateOf("") }
    var playStoreUrl by remember { mutableStateOf("") }
    var iconUrl by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var budgetText by remember { mutableStateOf("100.00") }
    var grossPayoutText by remember { mutableStateOf("1.00") }
    var marginText by remember { mutableStateOf(config.ownerProfitMarginPercent.toString()) }
    var durationDaysText by remember { mutableStateOf("14") }
    var taskInstructions by remember {
        mutableStateOf("1. Install from Play Store / CPA Link\n2. Register & use app genuinely\n3. Submit proof in Earn & Pay")
    }
    var eligibility by remember { mutableStateOf("Android 8.0+ (New users only)") }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeImageUriToDataUrl(context, uri)
                }
                if (encoded != null) {
                    iconUrl = encoded
                    viewModel.showToast("Campaign app logo ready!")
                } else {
                    viewModel.showToast("Could not read selected image.")
                }
            }
        }
    }

    val grossVal = grossPayoutText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val marginVal = marginText.toIntOrNull()?.coerceIn(0, 95) ?: config.ownerProfitMarginPercent
    val (userCash, ownerProfit, userPts) = remember(grossVal, marginVal, config.pointsPerDollar) {
        EarnPayRepository.calculateUserShare(grossVal, marginVal, config.pointsPerDollar)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("create_campaign_sheet")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(PurpleAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = PurpleAccent)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Launch App Promotion Campaign", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Set advertiser payout & your profit margin", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = appName,
                    onValueChange = { appName = it },
                    label = { Text("App Name *") },
                    placeholder = { Text("e.g. MyFitness AI") },
                    modifier = Modifier.fillMaxWidth().testTag("campaign_app_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = packageName,
                    onValueChange = { packageName = it },
                    label = { Text("Package Name (Optional)") },
                    placeholder = { Text("e.g. com.company.app") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = playStoreUrl,
                    onValueChange = { playStoreUrl = it },
                    label = { Text("CPA Tracking / Play Store Link *") },
                    placeholder = { Text("https://... (you can include {uid})") },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth().testTag("campaign_playstore_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OfferLogoBadge(
                        iconUrl = iconUrl,
                        category = "SPONSORED",
                        title = appName.ifBlank { "App" },
                        size = 50.dp,
                        cornerRadius = 12.dp,
                        accentColor = PurpleAccent
                    )
                    if (iconUrl.startsWith("data:image", ignoreCase = true)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PrimaryBlue.copy(alpha = 0.12f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "App logo attached",
                                    fontSize = 12.sp,
                                    color = PrimaryBlueLight,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { iconUrl = "" }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear Logo", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = iconUrl,
                            onValueChange = { iconUrl = it },
                            label = { Text("App Logo URL (Optional)") },
                            placeholder = { Text("https://.../icon.png") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            logoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Pick Logo", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Logo", fontSize = 12.sp)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("App Description / Tagline") },
                    modifier = Modifier.fillMaxWidth().testTag("campaign_desc_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it },
                        label = { Text("Total Budget ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("campaign_budget_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = grossPayoutText,
                        onValueChange = { grossPayoutText = it },
                        label = { Text("CPA Rate ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("campaign_payout_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = marginText,
                        onValueChange = { marginText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Margin %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Live Profit Split Card
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldGreen.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("User Gets ($marginVal% margin)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$${"%.2f".format(userCash)} ($userPts pts)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EmeraldGreen)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Your Net Profit / Install", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("+$${"%.2f".format(ownerProfit)}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AmberGold)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = durationDaysText,
                        onValueChange = { durationDaysText = it },
                        label = { Text("Duration (Days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = eligibility,
                        onValueChange = { eligibility = it },
                        label = { Text("Eligibility") },
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = taskInstructions,
                    onValueChange = { taskInstructions = it },
                    label = { Text("User Task Instructions") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("campaign_instructions_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Button(
                    onClick = {
                        val budget = budgetText.toDoubleOrNull() ?: 50.0
                        val duration = durationDaysText.toIntOrNull() ?: 14
                        viewModel.createCampaign(
                            appName = appName,
                            packageName = packageName,
                            playStoreUrl = playStoreUrl,
                            description = description,
                            grossPayoutUsd = grossVal,
                            marginPercent = marginVal,
                            durationDays = duration,
                            totalBudget = budget,
                            instructions = taskInstructions,
                            eligibility = eligibility,
                            iconUrl = iconUrl
                        )
                    },
                    enabled = appName.isNotBlank() && playStoreUrl.isNotBlank() && grossVal > 0.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("launch_campaign_submit_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Text("Publish Campaign", fontWeight = FontWeight.Bold)
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
