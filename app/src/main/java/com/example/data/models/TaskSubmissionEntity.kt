package com.example.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "task_submissions")
data class TaskSubmissionEntity(
    @PrimaryKey val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val partner: String = "",
    val submissionType: String = "TASK", // "TASK" or "CAMPAIGN"
    val grossPayoutUsd: Double = 0.0,
    val rewardPoints: Long = 0L,
    val rewardCash: Double = 0.0,
    val proofNote: String = "",
    val status: String = "PENDING", // "PENDING", "APPROVED", "REJECTED"
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long = 0L,
    val reviewerNote: String = ""
)
