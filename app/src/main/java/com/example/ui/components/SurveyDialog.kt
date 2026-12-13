package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.OfferwallLaunch
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight

private const val EXTRA_CUSTOM_TABS_SESSION = "android.support.customtabs.extra.SESSION"
private const val EXTRA_CUSTOM_TABS_TOOLBAR_COLOR = "android.support.customtabs.extra.TOOLBAR_COLOR"
private const val EXTRA_CUSTOM_TABS_TITLE_VISIBILITY = "android.support.customtabs.extra.TITLE_VISIBILITY"
private const val EXTRA_CUSTOM_TABS_URLBAR_HIDING = "android.support.customtabs.extra.ENABLE_URLBAR_HIDING"

fun resolvePartnerUrl(
    rawTemplate: String,
    userUid: String,
    userEmail: String = "",
    appId: String = ""
): String {
    val cleaned = rawTemplate.trim()
        .replace("\n", "")
        .replace("\r", "")
    if (cleaned.isBlank()) return ""
    val encodedUid = Uri.encode(userUid)
    val encodedAppId = Uri.encode(appId.trim())
    val encodedEmail = Uri.encode(userEmail.trim())

    val replaced = cleaned
        .replace("{uid}", encodedUid, ignoreCase = true)
        .replace("{user_id}", encodedUid, ignoreCase = true)
        .replace("{userid}", encodedUid, ignoreCase = true)
        .replace("[uid]", encodedUid, ignoreCase = true)
        .replace("[user_id]", encodedUid, ignoreCase = true)
        .replace("{{uid}}", encodedUid, ignoreCase = true)
        .replace("{subid}", encodedUid, ignoreCase = true)
        .replace("{app_id}", encodedAppId, ignoreCase = true)
        .replace("{appid}", encodedAppId, ignoreCase = true)
        .replace("{email}", encodedEmail, ignoreCase = true)

    return when {
        replaced.startsWith("https://", ignoreCase = true) ||
            replaced.startsWith("http://", ignoreCase = true) -> replaced
        replaced.startsWith("//") -> "https:$replaced"
        replaced.contains(".") -> "https://$replaced"
        else -> replaced
    }
}

fun launchOfferwallInCustomTabOrBrowser(context: Context, url: String): Boolean {
    if (url.isBlank()) return false
    val uri = Uri.parse(url)
    val customTabIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        val sessionExtras = Bundle().apply {
            putBinder(EXTRA_CUSTOM_TABS_SESSION, null)
        }
        putExtras(sessionExtras)
        putExtra(EXTRA_CUSTOM_TABS_TOOLBAR_COLOR, 0xFF4338CA.toInt())
        putExtra(EXTRA_CUSTOM_TABS_TITLE_VISIBILITY, 1)
        putExtra(EXTRA_CUSTOM_TABS_URLBAR_HIDING, true)
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return try {
        context.startActivity(customTabIntent)
        true
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
fun OfferWallWebDialog(
    launch: OfferwallLaunch,
    userUid: String,
    userEmail: String,
    isOwner: Boolean,
    onOpenOwnerSetup: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resolvedUrl = remember(launch, userUid, userEmail) {
        resolvePartnerUrl(
            rawTemplate = launch.urlTemplate,
            userUid = userUid,
            userEmail = userEmail,
            appId = launch.appId
        )
    }
    val hasValidUrl = remember(resolvedUrl) {
        resolvedUrl.startsWith("https://", ignoreCase = true) ||
            resolvedUrl.startsWith("http://", ignoreCase = true)
    }

    if (hasValidUrl) {
        LaunchedEffect(resolvedUrl) {
            val opened = launchOfferwallInCustomTabOrBrowser(context, resolvedUrl)
            if (!opened) {
                Toast.makeText(context, "Unable to open link. Please check URL format.", Toast.LENGTH_SHORT).show()
            }
            onDismiss()
        }
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .testTag("offerwall_web_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyanAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Poll,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = launch.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "UID: $userUid",
                                fontSize = 11.sp,
                                color = PrimaryBlueLight
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (launch.isSurvey) "Survey Partner Not Active Yet" else "Offerwall Partner Not Active Yet",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (launch.isSurvey) {
                        "Owner Setup: Paste a Survey URL (like RapidoReach, CPX Research, or TimeWall) and turn ON the Survey Switch inside Owner Tools -> Survey & Offerwall."
                    } else {
                        "Owner Setup: Paste your Offerwall URL (like RewardTym, Notik, or Lootably) and turn ON the Offerwall Switch inside Owner Tools -> Survey & Offerwall."
                    },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(18.dp))
                if (isOwner) {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenOwnerSetup()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Owner Setup Now", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}
