package com.bannerkill.ui.settings

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import com.bannerkill.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SettingsRepository(application)

    val serviceEnabled = MutableStateFlow(repo.serviceEnabled)
    val confidenceThreshold = MutableStateFlow(repo.confidenceThreshold)
    val loggingEnabled = MutableStateFlow(repo.loggingEnabled)
    val logRetentionDays = MutableStateFlow(repo.logRetentionDays)
    val cookieBannerEnabled = MutableStateFlow(repo.cookieBannerEnabled)
    val youtubeHandlerEnabled = MutableStateFlow(repo.youtubeHandlerEnabled)
    val remoteKeywordUrl = MutableStateFlow(repo.remoteKeywordUrl)
    val lastSyncedTimestamp = MutableStateFlow(repo.lastSyncedTimestamp)
    val debugModeEnabled = MutableStateFlow(repo.debugModeEnabled)

    fun updateServiceEnabled(value: Boolean) {
        serviceEnabled.value = value
        repo.serviceEnabled = value
    }

    fun updateConfidenceThreshold(value: Float) {
        confidenceThreshold.value = value
        repo.confidenceThreshold = value
    }

    fun updateLoggingEnabled(value: Boolean) {
        loggingEnabled.value = value
        repo.loggingEnabled = value
    }

    fun updateLogRetentionDays(value: Int) {
        logRetentionDays.value = value
        repo.logRetentionDays = value
    }

    fun updateCookieBannerEnabled(value: Boolean) {
        cookieBannerEnabled.value = value
        repo.cookieBannerEnabled = value
    }

    fun updateYoutubeHandlerEnabled(value: Boolean) {
        youtubeHandlerEnabled.value = value
        repo.youtubeHandlerEnabled = value
    }

    fun updateRemoteKeywordUrl(value: String) {
        remoteKeywordUrl.value = value
        repo.remoteKeywordUrl = value
    }

    fun updateLastSyncedTimestamp(value: Long) {
        lastSyncedTimestamp.value = value
        repo.lastSyncedTimestamp = value
    }

    fun updateDebugModeEnabled(value: Boolean) {
        debugModeEnabled.value = value
        repo.debugModeEnabled = value
    }

    fun triggerSyncNow() {
        Log.d("SettingsViewModel", "Sync triggered")
    }
}
