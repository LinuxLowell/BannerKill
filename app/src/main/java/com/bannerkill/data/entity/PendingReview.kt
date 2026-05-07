package com.bannerkill.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_review")
data class PendingReview(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val domain: String,
    val nodeDescription: String,
    val confidence: Float,
    val status: String = "pending"
)
