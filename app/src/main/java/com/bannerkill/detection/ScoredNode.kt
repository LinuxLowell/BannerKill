package com.bannerkill.detection

import android.view.accessibility.AccessibilityNodeInfo

data class ScoredNode(
    val node: AccessibilityNodeInfo,
    val confidence: Float,
    val matchedKeyword: String?,
    val domain: String
)
