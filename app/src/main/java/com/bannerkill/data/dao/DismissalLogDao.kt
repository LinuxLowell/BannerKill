package com.bannerkill.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.bannerkill.data.entity.DismissalLog
import kotlinx.coroutines.flow.Flow

@Dao
interface DismissalLogDao {

    @Insert
    suspend fun insert(log: DismissalLog)

    @Query("SELECT * FROM dismissal_log ORDER BY timestamp DESC")
    fun getAll(): Flow<List<DismissalLog>>

    @Query("SELECT * FROM dismissal_log WHERE domain = :domain ORDER BY timestamp DESC")
    suspend fun getByDomain(domain: String): List<DismissalLog>

    @Query("SELECT COUNT(*) FROM dismissal_log")
    fun count(): Flow<Int>

    @Query("DELETE FROM dismissal_log WHERE timestamp < :cutoffTimestamp")
    suspend fun deleteOlderThan(cutoffTimestamp: Long)
}
