package com.bannerkill.ui.review

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bannerkill.data.AppDatabase
import com.bannerkill.data.entity.PendingReview
import com.bannerkill.detection.FalsePositiveRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReviewViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val pendingReviewDao = db.pendingReviewDao()
    private val learnedSignalDao = db.learnedSignalDao()

    val pendingReviews: StateFlow<List<PendingReview>> = pendingReviewDao.getAllPending()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun markFalsePositive(item: PendingReview) {
        viewModelScope.launch(Dispatchers.IO) {
            pendingReviewDao.update(item.copy(status = "false_positive"))
            FalsePositiveRecorder.record(item.domain, item.nodeDescription, learnedSignalDao)
        }
    }

    fun markCorrect(item: PendingReview) {
        viewModelScope.launch(Dispatchers.IO) {
            pendingReviewDao.update(item.copy(status = "confirmed"))
        }
    }

    fun dismiss(item: PendingReview) {
        viewModelScope.launch(Dispatchers.IO) {
            pendingReviewDao.deleteById(item.id)
        }
    }
}
