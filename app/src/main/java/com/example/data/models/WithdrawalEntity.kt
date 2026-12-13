package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "withdrawals")
data class WithdrawalEntity(
    @PrimaryKey val id: String,
    val userId: String = "primary_user",
    val method: String, // "UPI", "BANK_TRANSFER", "PAYPAL"
    val amount: Double,
    val upiId: String = "",
    val accountHolderName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val status: String = "PENDING", // "PENDING", "APPROVED", "PROCESSING", "COMPLETED", "REJECTED"
    val requestDate: Long = System.currentTimeMillis(),
    val processedDate: Long = 0L,
    val transactionRef: String = "",
    val remarks: String = "Withdrawal request submitted"
)
