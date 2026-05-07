package com.bannerkill.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.bannerkill.data.entity.PendingReview
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingReviewDao {

    @Insert
    suspend fun insert(review: PendingReview)

    @Update
    suspend fun update(review: PendingReview)

    @Query("SELECT * FROM pending_review WHERE status = 'pending' ORDER BY timestamp DESC")
    fun getAllPending(): Flow<List<PendingReview>>

    @Query("SELECT * FROM pending_review ORDER BY timestamp DESC")
    fun getAll(): Flow<List<PendingReview>>

    @Query("DELETE FROM pending_review WHERE id = :id")
    suspend fun deleteById(id: Long)
}
