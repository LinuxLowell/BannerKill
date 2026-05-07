package com.bannerkill.detection

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.bannerkill.data.dao.KeywordEntryDao
import com.bannerkill.data.dao.LearnedSignalDao
import com.bannerkill.data.entity.KeywordEntry
import com.bannerkill.data.entity.LearnedSignal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

/**
 * Unit tests for NodeScorer.
 *
 * Root bounds are set to the mid-screen zone (y 300–1620 on a 1920px screen) in every
 * test. This prevents root from accumulating a position bonus (top < 15% or
 * bottom > 85%) so it never pollutes the result list and each test exercises only the
 * intended node.
 *
 * Screen geometry used throughout:
 *   screenHeight = 1920
 *   screenWidth  = 1080 (derived by scorer from root bounds)
 *   15% threshold  =  288 px
 *   85% threshold  = 1632 px
 *   60% width      =  648 px
 *   20% height     =  384 px
 */
class NodeScorerTest {

    private lateinit var keywordDao: KeywordEntryDao
    private lateinit var learnedSignalDao: LearnedSignalDao
    private lateinit var root: AccessibilityNodeInfo

    private val screenHeight = 1920
    private val domain = "example.com"

    // Shared keyword used across tests.
    private val ctaKeyword = KeywordEntry(id = 1, keyword = "Open in App", isActive = true, source = "local")

    @Before
    fun setUp() {
        keywordDao = mock()
        learnedSignalDao = mock()

        root = mock()
        whenever(root.isVisibleToUser).thenReturn(true)
        whenever(root.text).thenReturn(null)
        whenever(root.contentDescription).thenReturn(null)
        // Root covers the full width but occupies the mid-screen vertically so it
        // does not accumulate position or banner-shape bonuses itself.
        stubBounds(root, left = 0, top = 300, right = 1080, bottom = 1620)
    }

    // ── Test 1: keyword match + banner position scores above 0.70 ─────────────

    @Test
    fun `node with matching keyword and banner position scores above threshold`() = runTest {
        whenever(keywordDao.getActiveKeywords()).thenReturn(listOf(ctaKeyword))
        whenever(learnedSignalDao.getByDomain(any())).thenReturn(emptyList())

        val child = buildNode(
            text = "Open in App",
            // Full-width banner anchored to the bottom of the screen.
            // width  = 1080 > 60% of 1080 (648)  → banner-shape +0.15
            // height = 220  < 20% of 1920 (384)  → banner-shape +0.15 (combined)
            // bottom = 1920 > 85% of 1920 (1632) → position     +0.20
            // keyword match                       → cta          +0.50
            // Total: 0.85 > 0.70 threshold ✓
            left = 0, top = 1700, right = 1080, bottom = 1920
        )
        stubSingleChild(root, child)

        val scorer = NodeScorer(keywordDao, learnedSignalDao, screenHeight)
        val results = scorer.score(root, domain)

        assertTrue("Expected at least one scored node", results.isNotEmpty())
        val top = results.first()
        assertTrue(
            "Expected confidence > 0.70 but was ${top.confidence}",
            top.confidence > 0.70f
        )
        assertEquals("Open in App", top.matchedKeyword)
    }

    // ── Test 2: no keyword match → score is 0 (node absent from results) ──────

    @Test
    fun `node with no keyword match scores 0`() = runTest {
        whenever(keywordDao.getActiveKeywords()).thenReturn(listOf(ctaKeyword))
        whenever(learnedSignalDao.getByDomain(any())).thenReturn(emptyList())

        val child = buildNode(
            text = "Some regular paragraph text",
            // Narrow, mid-screen rectangle:
            // width  = 400 < 648 → no banner-shape bonus
            // top    = 800 > 288 → no position bonus
            // bottom = 1000 < 1632 → no position bonus
            // No keyword match   → cta = 0
            // Total: 0 → excluded from results ✓
            left = 200, top = 800, right = 600, bottom = 1000
        )
        stubSingleChild(root, child)

        val scorer = NodeScorer(keywordDao, learnedSignalDao, screenHeight)
        val results = scorer.score(root, domain)

        assertTrue("Expected no scored nodes but got ${results.size}", results.isEmpty())
    }

    // ── Test 3: learned negative adjustment reduces score below threshold ──────

    @Test
    fun `learned negative adjustment reduces confidence below threshold`() = runTest {
        whenever(keywordDao.getActiveKeywords()).thenReturn(listOf(ctaKeyword))

        // A -0.40 adjustment on this keyword+domain pair.
        val signal = LearnedSignal(
            id = 1,
            domain = domain,
            pattern = "Open in App",
            weightAdjustment = -0.40f
        )
        whenever(learnedSignalDao.getByDomain(domain)).thenReturn(listOf(signal))

        val child = buildNode(
            text = "Open in App",
            // Narrow mid-screen node: keyword match (+0.50) is the only contribution.
            // After adjustment: 0.50 - 0.40 = 0.10 > 0 (still in results)
            //                   0.10 < 0.70 threshold ✓
            left = 200, top = 800, right = 600, bottom = 1000
        )
        stubSingleChild(root, child)

        val scorer = NodeScorer(keywordDao, learnedSignalDao, screenHeight)
        val results = scorer.score(root, domain)

        assertTrue("Expected the node to still appear in results (score > 0)", results.isNotEmpty())
        val confidence = results.first().confidence
        assertTrue(
            "Expected confidence < 0.70 after adjustment but was $confidence",
            confidence < 0.70f
        )
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    /** Creates a visible leaf mock node with the given text and screen bounds. */
    private fun buildNode(
        text: CharSequence?,
        left: Int, top: Int, right: Int, bottom: Int
    ): AccessibilityNodeInfo {
        val node = mock<AccessibilityNodeInfo>()
        whenever(node.isVisibleToUser).thenReturn(true)
        whenever(node.text).thenReturn(text)
        whenever(node.contentDescription).thenReturn(null)
        whenever(node.childCount).thenReturn(0)
        stubBounds(node, left, top, right, bottom)
        return node
    }

    /** Stubs root so it reports exactly one child. */
    private fun stubSingleChild(
        root: AccessibilityNodeInfo,
        child: AccessibilityNodeInfo
    ) {
        whenever(root.childCount).thenReturn(1)
        whenever(root.getChild(0)).thenReturn(child)
    }

    /**
     * Stubs [AccessibilityNodeInfo.getBoundsInScreen] by setting the four public int
     * fields on the supplied [Rect] directly. This avoids calling [Rect.set] which
     * is a stub method under Android unit-test JARs.
     */
    private fun stubBounds(
        node: AccessibilityNodeInfo,
        left: Int, top: Int, right: Int, bottom: Int
    ) {
        doAnswer { invocation ->
            val rect = invocation.getArgument<Rect>(0)
            rect.left = left
            rect.top = top
            rect.right = right
            rect.bottom = bottom
            null
        }.whenever(node).getBoundsInScreen(any())
    }
}
