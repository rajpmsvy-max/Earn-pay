package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.models.CampaignEntity
import com.example.data.models.TaskEntity
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent

@Composable
fun SponsoredOfferDialog(
    task: TaskEntity,
    userUid: String,
    onDismiss: () -> Unit,
    onSubmitProof: (TaskEntity, String) -> Unit
) {
    val context = LocalContext.current
    var hasClickedStore by remember { mutableStateOf(false) }
    var proofNote by remember { mutableStateOf("") }
    var openError by remember { mutableStateOf("") }

    val resolvedUrl = remember(task.actionUrl, userUid) {
        resolvePartnerUrl(rawTemplate = task.actionUrl, userUid = userUid)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("sponsored_offer_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        val isSurveyHeader = task.category.equals("SURVEY", ignoreCase = true)
                        OfferLogoBadge(
                            iconUrl = task.iconUrl,
                            category = task.category,
                            title = task.title,
                            size = 52.dp,
                            cornerRadius = 13.dp,
                            accentColor = if (isSurveyHeader) CyanAccent else PurpleAccent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = task.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${if (isSurveyHeader) "Survey" else "App Offer"} • ${task.partner}",
                                fontSize = 11.sp,
                                color = PrimaryBlue
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldGreen.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Reward Upon Verification",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${task.rewardPoints} Pts ($${"%.2f".format(task.rewardCash)})",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGreen
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = AmberGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(task.timeEstimate, fontSize = 12.sp, color = AmberGold, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Steps & Verification:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                val isSurveyOffer = task.category.equals("SURVEY", ignoreCase = true)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepItem(
                        stepNum = "1",
                        title = if (isSurveyOffer) "Open Survey / Feedback Link" else "Open Official Partner / Play Store Link",
                        description = if (isSurveyOffer) {
                            "Answer all survey questions honestly (Tracking UID: $userUid)."
                        } else {
                            "Install and register with genuine details (Tracking UID: $userUid)."
                        },
                        isDone = hasClickedStore
                    )
                    StepItem(
                        stepNum = "2",
                        title = "Submit Proof for Verification",
                        description = "Rewards credit directly to your wallet after verification.",
                        isDone = false
                    )
                }

                if (openError.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(openError, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Anti-Fraud: VPNs, duplicate devices, and fake proofs are rejected.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (!hasClickedStore) {
                    Button(
                        onClick = {
                            if (resolvedUrl.startsWith("http://") || resolvedUrl.startsWith("https://") || resolvedUrl.startsWith("market://")) {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(resolvedUrl)))
                                    hasClickedStore = true
                                    openError = ""
                                } catch (e: Exception) {
                                    openError = "Could not open tracking link: ${e.localizedMessage}"
                                }
                            } else {
                                openError = "Offer URL is invalid or missing."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sponsored_install_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isSurveyOffer) "1. Start Survey" else "1. Open Offer Link", fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedTextField(
                        value = proofNote,
                        onValueChange = { proofNote = it },
                        label = {
                            Text(
                                if (isSurveyOffer) "Submitted Email / Survey Completion Code *"
                                else "Registered Email / Username in App *"
                            )
                        },
                        placeholder = {
                            Text(
                                if (isSurveyOffer) "e.g. myname@gmail.com or DONE"
                                else "e.g. myname@gmail.com or order ID"
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("offer_proof_input"),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 2
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { onSubmitProof(task, proofNote) },
                        enabled = proofNote.trim().length >= 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sponsored_verify_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("2. Submit Proof for Approval", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CampaignProofDialog(
    campaign: CampaignEntity,
    onDismiss: () -> Unit,
    onSubmitProof: (CampaignEntity, String) -> Unit
) {
    var proofNote by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().padding(8.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Submit Install Proof", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("${campaign.appName} • +$${"%.2f".format(campaign.rewardCash)}", fontSize = 12.sp, color = EmeraldGreen)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Enter the email/username or confirmation ID you registered inside ${campaign.appName}. Owner will review and credit your wallet.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = proofNote,
                    onValueChange = { proofNote = it },
                    label = { Text("Confirmation Proof *") },
                    placeholder = { Text("e.g. Installed & registered with user@gmail.com") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2
                )
                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { onSubmitProof(campaign, proofNote) },
                    enabled = proofNote.trim().length >= 3,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Text("Submit Proof for Verification", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StepItem(
    stepNum: String,
    title: String,
    description: String,
    isDone: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isDone) EmeraldGreen else PrimaryBlue.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            } else {
                Text(text = stepNum, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(text = description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
