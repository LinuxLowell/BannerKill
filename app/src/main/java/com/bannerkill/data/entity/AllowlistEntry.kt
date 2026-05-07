package com.bannerkill.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "allowlist_entry")
data class AllowlistEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String
)
