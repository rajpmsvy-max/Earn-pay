package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AppConfigEntity
import com.example.data.models.UserEntity
import com.example.data.models.WithdrawalEntity
import com.example.ui.EarnPayViewModel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PrimaryBlueLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawalSheet(
    viewModel: EarnPayViewModel,
    user: UserEntity?,
    config: AppConfigEntity,
    withdrawals: List<WithdrawalEntity>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val minLimit = config.minimumWithdrawalUsd.coerceAtLeast(1.0)
    var selectedMethod by remember { mutableStateOf("UPI") }
    var amountText by remember(minLimit) { mutableStateOf("%.2f".format(minLimit)) }
    var upiIdText by remember { mutableStateOf("") }
    var accountHolderNameText by remember { mutableStateOf("") }
    var accountNumberText by remember { mutableStateOf("") }
    var ifscText by remember { mutableStateOf("") }

    val userWithdrawals = remember(withdrawals, user) {
        if (user == null) withdrawals
        else withdrawals.filter { it.userId == user.id }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("withdrawal_bottom_sheet")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Withdraw Funds",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Available: $${"%.2f".format(user?.cashBalance ?: 0.0)} (Min: $${"%.2f".format(minLimit)})",
                            fontSize = 12.sp,
                            color = EmeraldGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MethodSelectCard(
                        title = "UPI Payout",
                        subtitle = "UPI VPA",
                        icon = Icons.Default.QrCode,
                        isSelected = selectedMethod == "UPI",
                        onClick = { selectedMethod = "UPI" },
                        modifier = Modifier.weight(1f).testTag("select_method_upi")
                    )
                    MethodSelectCard(
                        title = "Bank Transfer",
                        subtitle = "IMPS / NEFT",
                        icon = Icons.Default.AccountBalance,
                        isSelected = selectedMethod == "BANK_TRANSFER",
                        onClick = { selectedMethod = "BANK_TRANSFER" },
                        modifier = Modifier.weight(1f).testTag("select_method_bank")
                    )
                }
            }

            item {
                Text(
                    text = "Select Withdrawal Amount",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                val presets = remember(minLimit) {
                    listOf(minLimit, minLimit * 2, minLimit * 5, minLimit * 10)
                        .distinct()
                        .map { "%.2f".format(it) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        val isSelected = amountText == preset
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { amountText = preset }
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = "$$preset",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($ USD)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("withdrawal_amount_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (selectedMethod == "UPI") {
                item {
                    OutlinedTextField(
                        value = upiIdText,
                        onValueChange = { upiIdText = it },
                        label = { Text("Your UPI ID / VPA *") },
                        placeholder = { Text("e.g. yourname@upi") },
                        leadingIcon = { Icon(Icons.Default.QrCode, contentDescription = null, tint = PrimaryBlueLight) },
                        modifier = Modifier.fillMaxWidth().testTag("withdrawal_upi_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = accountHolderNameText,
                            onValueChange = { accountHolderNameText = it },
                            label = { Text("Account Holder Name *") },
                            modifier = Modifier.fillMaxWidth().testTag("bank_holder_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = accountNumberText,
                            onValueChange = { accountNumberText = it },
                            label = { Text("Bank Account Number *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("bank_account_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = ifscText,
                            onValueChange = { ifscText = it.uppercase() },
                            label = { Text("IFSC Code *") },
                            placeholder = { Text("e.g. SBIN0001234") },
                            modifier = Modifier.fillMaxWidth().testTag("bank_ifsc_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Payouts are reviewed by the app owner and settled to your verified UPI or Bank account.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                val enteredAmount = amountText.toDoubleOrNull() ?: 0.0
                val canSubmit = enteredAmount >= minLimit && enteredAmount <= (user?.cashBalance ?: 0.0)

                Button(
                    onClick = {
                        viewModel.submitWithdrawal(
                            method = selectedMethod,
                            amount = enteredAmount,
                            upiId = upiIdText,
                            accountHolderName = accountHolderNameText,
                            accountNumber = accountNumberText,
                            ifscCode = ifscText
                        )
                    },
                    enabled = canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_withdrawal_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if ((user?.cashBalance ?: 0.0) < minLimit) {
                            "Minimum $${"%.2f".format(minLimit)} Required"
                        } else {
                            "Submit Withdrawal of $${"%.2f".format(enteredAmount)}"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            item {
                Text(
                    text = "Your Withdrawal Requests (${userWithdrawals.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (userWithdrawals.isEmpty()) {
                item {
                    Text(
                        text = "No withdrawal requests yet.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(userWithdrawals, key = { it.id }) { wd ->
                    WithdrawalStatusCard(withdrawal = wd)
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun MethodSelectCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) PrimaryBlue.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) PrimaryBlue else Color.Transparent
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) PrimaryBlue else PrimaryBlueLight.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (isSelected) Color.White else PrimaryBlueLight, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WithdrawalStatusCard(withdrawal: WithdrawalEntity) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val formattedDate = remember(withdrawal.requestDate) { dateFormat.format(Date(withdrawal.requestDate)) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${withdrawal.method} • $${"%.2f".format(withdrawal.amount)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = if (withdrawal.method == "UPI") withdrawal.upiId else "A/C *${withdrawal.accountNumber.takeLast(4)}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$formattedDate • ${withdrawal.transactionRef.ifBlank { withdrawal.id.uppercase() }}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when (withdrawal.status) {
                    "COMPLETED" -> EmeraldGreen.copy(alpha = 0.15f)
                    "PENDING" -> AmberGold.copy(alpha = 0.15f)
                    "PROCESSING" -> CyanAccent.copy(alpha = 0.15f)
                    else -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                }
            ) {
                Text(
                    text = withdrawal.status,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = when (withdrawal.status) {
                        "COMPLETED" -> EmeraldGreen
                        "PENDING" -> AmberGold
                        "PROCESSING" -> CyanAccent
                        else -> MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
