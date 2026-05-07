package com.bannerkill.data

import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.content.SharedPreferences

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("bannerkill_prefs", MODE_PRIVATE)

    var serviceEnabled: Boolean
        get() = prefs.getBoolean("service_enabled", false)
        set(value) = prefs.edit().putBoolean("service_enabled", value).apply()

    var confidenceThreshold: Float
        get() = prefs.getFloat("confidence_threshold", 0.70f)
        set(value) = prefs.edit().putFloat("confidence_threshold", value).apply()

    var loggingEnabled: Boolean
        get() = prefs.getBoolean("logging_enabled", false)
        set(value) = prefs.edit().putBoolean("logging_enabled", value).apply()

    var logRetentionDays: Int
        get() = prefs.getInt("log_retention_days", 10)
        set(value) = prefs.edit().putInt("log_retention_days", value).apply()

    var cookieBannerEnabled: Boolean
        get() = prefs.getBoolean("cookie_banner_enabled", false)
        set(value) = prefs.edit().putBoolean("cookie_banner_enabled", value).apply()

    var youtubeHandlerEnabled: Boolean
        get() = prefs.getBoolean("youtube_handler_enabled", true)
        set(value) = prefs.edit().putBoolean("youtube_handler_enabled", value).apply()

    var remoteKeywordUrl: String
        get() = prefs.getString("remote_keyword_url", "") ?: ""
        set(value) = prefs.edit().putString("remote_keyword_url", value).apply()

    var lastSyncedTimestamp: Long
        get() = prefs.getLong("last_synced_timestamp", 0L)
        set(value) = prefs.edit().putLong("last_synced_timestamp", value).apply()

    var debugModeEnabled: Boolean
        get() = prefs.getBoolean("debug_mode_enabled", false)
        set(value) = prefs.edit().putBoolean("debug_mode_enabled", value).apply()
}
