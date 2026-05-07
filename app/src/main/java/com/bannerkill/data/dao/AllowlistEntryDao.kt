package com.bannerkill.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.bannerkill.data.entity.AllowlistEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface AllowlistEntryDao {

    @Insert
    suspend fun insert(entry: AllowlistEntry)

    @Delete
    suspend fun delete(entry: AllowlistEntry)

    @Query("SELECT * FROM allowlist_entry ORDER BY domain ASC")
    fun getAll(): Flow<List<AllowlistEntry>>

    @Query("SELECT COUNT(*) > 0 FROM allowlist_entry WHERE domain = :domain")
    suspend fun isDomainAllowlisted(domain: String): Boolean
}
