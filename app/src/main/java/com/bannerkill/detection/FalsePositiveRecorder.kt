package com.bannerkill.detection

import com.bannerkill.data.dao.LearnedSignalDao
import com.bannerkill.data.entity.LearnedSignal

/**
 * Standalone utility for recording a false-positive dismissal.
 * Used by UndoMonitor (Chunk 8) and the Manual Review UI (Chunk 9).
 * Callers are responsible for dispatching to an appropriate coroutine context.
 */
object FalsePositiveRecorder {

    suspend fun record(domain: String, keyword: String, dao: LearnedSignalDao) {
        dao.upsert(
            LearnedSignal(
                domain = domain,
                pattern = keyword,
                weightAdjustment = -0.40f
            )
        )
    }
}
