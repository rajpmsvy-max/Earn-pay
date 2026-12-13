package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.EarnPayViewModel
import com.example.ui.components.findActivity
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    viewModel: EarnPayViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val isSigningIn by viewModel.isSigningIn.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfigState.collectAsStateWithLifecycle()

    var emailOrPhone by remember { mutableStateOf("") }
    var showNewUserExtras by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    val resolvedWebClientId = remember(appConfig.googleWebClientId) {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        val fromRes = if (resId != 0) context.getString(resId) else ""
        fromRes.ifBlank { appConfig.googleWebClientId.trim() }
    }

    LaunchedEffect(Unit) {
        viewModel.checkPendingGoogleOAuth()
    }

    fun applyOptionalOnboarding(phoneHint: String = "") {
        viewModel.pendingNewUserName = fullName.trim()
        viewModel.pendingNewUserPhone = phoneHint.trim()
        viewModel.pendingNewUserReferral = referralCode.trim()
    }

    fun launchGoogleOneTap(phoneHint: String = "") {
        if (activity == null) {
            viewModel.showToast("Unable to launch Google Sign-In prompt.")
            return
        }
        applyOptionalOnboarding(phoneHint)
        if (resolvedWebClientId.isBlank()) {
            viewModel.signInWithGoogleWebOAuth(activity)
            return
        }
        scope.launch {
            viewModel.isSigningIn.value = true
            try {
                val credentialManager = CredentialManager.create(activity)
                val option = GetSignInWithGoogleOption.Builder(resolvedWebClientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build()
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    viewModel.signInWithGoogleIdToken(googleCred.idToken)
                } else {
                    viewModel.signInWithGoogleWebOAuth(activity)
                }
            } catch (e: GetCredentialCancellationException) {
                android.util.Log.w("Auth", "Google Credential Manager cancelled by user: ${e.message}", e)
                viewModel.isSigningIn.value = false
            } catch (e: Exception) {
                android.util.Log.w("Auth", "Credential Manager failed, falling back to Google Browser OAuth: ${e.message}", e)
                viewModel.isSigningIn.value = false
                viewModel.signInWithGoogleWebOAuth(activity)
            }
        }
    }

    fun handleContinueClick() {
        val input = emailOrPhone.trim()
        if (input.isBlank()) return
        if (activity == null) {
            viewModel.showToast("Unable to launch sign-in flow.")
            return
        }
        if (input.contains("@")) {
            if (!input.contains(".") || input.length < 5) {
                viewModel.showToast("Please enter a valid email address.")
                return
            }
            applyOptionalOnboarding()
            viewModel.signInWithGoogleWebOAuth(activity, loginHint = input)
        } else {
            val digits = input.filter { it.isDigit() }
            if (digits.length < 7) {
                viewModel.showToast("Enter a valid email or 10-digit mobile number.")
                return
            }
            launchGoogleOneTap(phoneHint = input)
        }
    }

    val isContinueEnabled = emailOrPhone.trim().isNotEmpty() && !isSigningIn

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 18.dp)
            .testTag("full_auth_screen"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
        ) {
            // Top Minimal Header with App Logo & Coin Rate Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.earn_pay_app_logo),
                    contentDescription = "Earn & Pay Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EmeraldGreen.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "${appConfig.pointsPerDollar} Coins = $1.00",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            // Clean Bold Title matching reference screenshot
            Text(
                text = "Login/Signup to\nEarn & Pay",
                fontSize = 28.sp,
                lineHeight = 35.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF111827)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Clean Email / Phone Number input
            OutlinedTextField(
                value = emailOrPhone,
                onValueChange = { emailOrPhone = it },
                placeholder = {
                    Text(
                        text = "Email/Phone Number",
                        color = Color(0xFF6B7280),
                        fontSize = 15.sp
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryBlue,
                    unfocusedBorderColor = Color(0xFFCBD5E1),
                    focusedTextColor = Color(0xFF111827),
                    unfocusedTextColor = Color(0xFF111827),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_email_phone_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Optional New User Name + Referral Code toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showNewUserExtras = !showNewUserExtras }
                    .padding(vertical = 4.dp)
                    .testTag("auth_new_user_extras_toggle")
            ) {
                Text(
                    text = "New user? Add Name / Referral Code",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryBlue
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (showNewUserExtras) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedVisibility(visible = showNewUserExtras) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        placeholder = { Text("Your Display Name (Optional)", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = PurpleAccent) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_user_name_input")
                    )
                    OutlinedTextField(
                        value = referralCode,
                        onValueChange = { referralCode = it.uppercase() },
                        placeholder = { Text("Referral / Invite Code (Optional)", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = PinkAccent) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_user_referral_input")
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // "or" Divider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFFE5E7EB)
                )
                Text(
                    text = "or",
                    fontSize = 13.sp,
                    color = Color(0xFF9CA3AF),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFFE5E7EB)
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Clean White Outlined "Continue Via Google" Button matching reference screenshot
            OutlinedButton(
                onClick = { launchGoogleOneTap() },
                enabled = !isSigningIn,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, Color(0xFF1F2937)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF111827)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("auth_screen_google_btn")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PrimaryBlue,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Signing in...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF111827)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF3F4F6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Continue Via Google",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF111827)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Type your Email to sign in via Google Email/Password browser, or enter Mobile No. and tap Continue.",
                fontSize = 11.sp,
                color = Color(0xFF6B7280),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Bottom Pinned "Continue" Button matching reference screenshot
        Button(
            onClick = { handleContinueClick() },
            enabled = isContinueEnabled,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryBlue,
                contentColor = Color.White,
                disabledContainerColor = Color(0xFFBDC7C5),
                disabledContentColor = Color(0xFF6B7280)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(52.dp)
                .testTag("auth_continue_button")
        ) {
            Text(
                text = if (isSigningIn) "Please wait..." else "Continue",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
