package com.bannerkill.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bannerkill.data.entity.LearnedSignal

@Dao
interface LearnedSignalDao {

    @Insert
    suspend fun insert(signal: LearnedSignal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(signal: LearnedSignal)

    @Query("SELECT * FROM learned_signal WHERE domain = :domain")
    suspend fun getByDomain(domain: String): List<LearnedSignal>

    @Query("DELETE FROM learned_signal WHERE domain = :domain AND pattern = :pattern")
    suspend fun deleteByDomainAndPattern(domain: String, pattern: String)
}
