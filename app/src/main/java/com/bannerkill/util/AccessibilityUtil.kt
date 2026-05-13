package com.bannerkill.util

import android.content.Context
import android.provider.Settings
import com.bannerkill.service.BannerKillService

fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val flat = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val target = "${context.packageName}/${BannerKillService::class.java.name}"
    return flat.split(':').any { it.equals(target, ignoreCase = true) }
}
