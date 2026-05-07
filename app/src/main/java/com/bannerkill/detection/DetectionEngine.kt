package com.bannerkill.detection

import android.view.accessibility.AccessibilityNodeInfo

class DetectionEngine(
    private val scorer: NodeScorer,
    private val threshold: Float = 0.70f
) {
    data class DetectionResult(
        val toAutoDismiss: List<ScoredNode>,
        val toReview: List<ScoredNode>
    )

    suspend fun analyze(root: AccessibilityNodeInfo, domain: String): DetectionResult {
        val scored = scorer.score(root, domain)
        return DetectionResult(
            toAutoDismiss = scored.filter { it.confidence >= threshold },
            toReview = scored.filter { it.confidence < threshold }
        )
    }
}
