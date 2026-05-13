package com.bannerkill.detection

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Handles Chrome's "See [App] In…" disambiguation bottom sheet.
 *
 * The sheet always presents two clickable buttons side-by-side:
 *   • "Open app"  – launches the native app
 *   • "Continue"  – stays in Chrome (our target)
 *
 * The co-presence of both buttons is used as the detection signal so we never
 * accidentally click a "Continue" button that belongs to page content.
 */
object ChromeDisambiguationHandler {

    // All matching is case-insensitive so locale variants are handled gracefully.
    private val OPEN_APP_TEXTS = setOf("open app", "open in app", "use app")
    private val CONTINUE_TEXTS = setOf("continue", "stay in chrome", "use browser")

    /**
     * Searches [root] for Chrome's disambiguation sheet and clicks the "Continue"
     * button if found.
     *
     * @return `true` if the button was found and clicked.
     */
    fun handle(
        root: AccessibilityNodeInfo,
        performClick: (AccessibilityNodeInfo) -> Boolean
    ): Boolean {
        val clickable = mutableListOf<AccessibilityNodeInfo>()
        collectClickable(root, clickable)

        val hasOpenApp = clickable.any { node ->
            node.text?.toString()?.trim()?.lowercase() in OPEN_APP_TEXTS
        }

        if (!hasOpenApp) {
            clickable.forEach { if (it !== root) it.recycle() }
            return false
        }

        val continueNode = clickable.firstOrNull { node ->
            node.text?.toString()?.trim()?.lowercase() in CONTINUE_TEXTS
        }

        val clicked = if (continueNode != null) performClick(continueNode) else false

        clickable.forEach { if (it !== root) it.recycle() }
        return clicked
    }

    private fun collectClickable(
        root: AccessibilityNodeInfo,
        out: MutableList<AccessibilityNodeInfo>
    ) {
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.addLast(root)
        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            val isRoot = node === root
            for (i in 0 until node.childCount) node.getChild(i)?.let { stack.addLast(it) }
            if (node.isClickable && node.isVisibleToUser) {
                out.add(node)
            } else if (!isRoot) {
                node.recycle()
            }
        }
    }
}
