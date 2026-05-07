package com.bannerkill.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dismissal_log")
data class DismissalLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val domain: String,
    val keyword: String,
    val confidence: Float,
    val browserPackage: String
)
