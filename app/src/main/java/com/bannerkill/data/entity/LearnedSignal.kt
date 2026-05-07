package com.bannerkill.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "learned_signal")
data class LearnedSignal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val pattern: String,
    val weightAdjustment: Float
)
