package com.bannerkill.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "keyword_entry")
data class KeywordEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyword: String,
    val isActive: Boolean = true,
    val source: String
)
