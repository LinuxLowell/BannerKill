package com.bannerkill.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.bannerkill.data.entity.KeywordEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface KeywordEntryDao {

    @Insert
    suspend fun insert(entry: KeywordEntry)

    @Update
    suspend fun update(entry: KeywordEntry)

    @Delete
    suspend fun delete(entry: KeywordEntry)

    @Query("SELECT * FROM keyword_entry ORDER BY keyword ASC")
    fun getAll(): Flow<List<KeywordEntry>>

    @Query("SELECT * FROM keyword_entry WHERE isActive = 1")
    suspend fun getActiveKeywords(): List<KeywordEntry>
}
