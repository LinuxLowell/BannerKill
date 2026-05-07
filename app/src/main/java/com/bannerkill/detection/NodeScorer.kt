package com.bannerkill.detection

import android.graphics.Rect
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.bannerkill.data.dao.KeywordEntryDao
import com.bannerkill.data.dao.LearnedSignalDao

class NodeScorer(
    private val keywordDao: KeywordEntryDao,
    private val learnedSignalDao: LearnedSignalDao,
    private val screenHeight: Int
) {
    private val adjuster = LearnedSignalAdjuster(learnedSignalDao)

    suspend fun score(root: AccessibilityNodeInfo, domain: String): List<ScoredNode> {
        val activeKeywords = keywordDao.getActiveKeywords()

        // Derive screen width from root bounds so the caller only needs to supply height.
        val rootBounds = Rect()
        root.getBoundsInScreen(rootBounds)
        val screenWidth = rootBounds.right - rootBounds.left

        val threshold15 = screenHeight * 0.15f
        val threshold85 = screenHeight * 0.85f
        val threshold20h = screenHeight * 0.20f
        val threshold60w = screenWidth * 0.60f

        val results = mutableListOf<ScoredNode>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.addLast(root)

        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            val isRoot = node === root

            if (!node.isVisibleToUser) {
                if (!isRoot) node.recycle()
                continue
            }

            // Enqueue children before scoring the current node so we can recycle the
            // node without invalidating child references (each getChild call returns a
            // separate object).
            val childCount = node.childCount
            for (i in 0 until childCount) {
                node.getChild(i)?.let { stack.addLast(it) }
            }

            // ── Scoring ───────────────────────────────────────────────────────
            var score = 0f
            var matchedKeyword: String? = null

            val nodeText = buildString {
                node.text?.let { append(it) }
                if (isNotEmpty()) append(" ")
                node.contentDescription?.let { append(it) }
            }.trim()

            // CTA keyword match (case-insensitive regex): +0.50
            for (entry in activeKeywords) {
                val matched = try {
                    Regex(entry.keyword, RegexOption.IGNORE_CASE).containsMatchIn(nodeText)
                } catch (e: Exception) {
                    // Fall back to literal match if the stored pattern is not valid regex.
                    nodeText.contains(entry.keyword, ignoreCase = true)
                }
                if (matched) {
                    score += 0.50f
                    matchedKeyword = entry.keyword
                    break
                }
            }

            // Position bonus: top near header or bottom near footer: +0.20
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            if (bounds.top < threshold15 || bounds.bottom > threshold85) {
                score += 0.20f
            }

            // Banner shape: wide and short: +0.15
            val nodeWidth = bounds.right - bounds.left
            val nodeHeight = bounds.bottom - bounds.top
            if (screenWidth > 0 && nodeWidth > threshold60w && nodeHeight < threshold20h) {
                score += 0.15f
            }

            // Learned signal adjustment (only when a keyword was matched to keep it
            // domain+keyword-specific as intended by the data model).
            if (matchedKeyword != null) {
                score += adjuster.getAdjustment(domain, matchedKeyword)
            }

            if (score > 0f) {
                results.add(
                    ScoredNode(
                        node = node,
                        confidence = score,
                        matchedKeyword = matchedKeyword,
                        domain = domain
                    )
                )
                // Node ownership transferred to ScoredNode — caller must recycle it.
            } else {
                if (!isRoot) node.recycle()
            }
        }

        return results.sortedByDescending { it.confidence }
    }

    companion object {
        private const val TAG = "NodeScorer"
    }
}
