package com.bannerkill.detection

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.bannerkill.data.dao.KeywordEntryDao
import com.bannerkill.data.entity.KeywordEntry
import kotlinx.coroutines.flow.first

/**
 * Isolated detection pass for cookie/GDPR consent banners.
 * Operates on a separate keyword set (source="cookie") and does not share
 * any state with DetectionEngine or NodeScorer.
 */
class CookieDetectionEngine(
    private val keywordDao: KeywordEntryDao,
    private val screenHeight: Int
) {

    /**
     * Inserts the default cookie keyword seed if no source="cookie" entries exist yet.
     * Safe to call multiple times — only seeds on the first run.
     */
    suspend fun seedCookieKeywordsIfEmpty() {
        val existing = keywordDao.getAll().first()
        if (existing.none { it.source == "cookie" }) {
            SEED_KEYWORDS.forEach { kw ->
                keywordDao.insert(KeywordEntry(keyword = kw, isActive = true, source = "cookie"))
            }
        }
    }

    /**
     * Walks [root]'s subtree and returns scored nodes whose text or
     * contentDescription matches an active cookie keyword.
     *
     * Scoring: +0.60 for a keyword match, +0.20 if the node sits in the
     * top 20% or bottom 20% of the screen (typical banner placement).
     *
     * Result nodes are NOT recycled — callers must recycle them when done.
     * Non-matching non-root child nodes are recycled during traversal.
     */
    suspend fun analyze(root: AccessibilityNodeInfo, domain: String): List<ScoredNode> {
        val activeKeywords = keywordDao.getAll().first()
            .filter { it.source == "cookie" && it.isActive }
            .map { it.keyword }

        if (activeKeywords.isEmpty()) return emptyList()

        val results = mutableListOf<ScoredNode>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.addLast(root)
        val rect = Rect()

        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            val isRoot = node === root

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { stack.addLast(it) }
            }

            if (isRoot) continue

            val text = node.text?.toString() ?: node.contentDescription?.toString()
            val matched = text?.let { t ->
                activeKeywords.firstOrNull { kw -> t.contains(kw, ignoreCase = true) }
            }

            if (matched != null) {
                node.getBoundsInScreen(rect)
                var confidence = 0.60f
                if (rect.top < screenHeight * 0.20f || rect.bottom > screenHeight * 0.80f) {
                    confidence += 0.20f
                }
                results.add(
                    ScoredNode(
                        node = node,
                        confidence = confidence,
                        matchedKeyword = matched,
                        domain = domain
                    )
                )
            } else {
                node.recycle()
            }
        }

        return results.sortedByDescending { it.confidence }
    }

    companion object {
        private val SEED_KEYWORDS = listOf(
            "Accept All",
            "Accept Cookies",
            "Accept all cookies",
            "I Agree",
            "Got It",
            "OK",
            "Agree & Continue",
            "Allow all",
            "Allow cookies"
        )
    }
}
