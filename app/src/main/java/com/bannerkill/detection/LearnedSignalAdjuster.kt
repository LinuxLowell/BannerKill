package com.bannerkill.detection

import com.bannerkill.data.dao.LearnedSignalDao

class LearnedSignalAdjuster(private val dao: LearnedSignalDao) {

    suspend fun getAdjustment(domain: String, keyword: String): Float {
        val signals = dao.getByDomain(domain)
        return signals.firstOrNull { it.pattern == keyword }?.weightAdjustment ?: 0f
    }
}
