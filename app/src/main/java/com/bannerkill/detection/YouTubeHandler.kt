package com.bannerkill.detection

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Stateless handler for YouTube-specific "Open in App" overlays and prompts.
 * Operates on the live node tree synchronously — no coroutines, no DB access.
 */
object YouTubeHandler {

    const val YOUTUBE_PACKAGE = "com.google.android.youtube"

    // Substrings matched against viewIdResourceName (partial match is intentional
    // because YouTube prefixes IDs with the full package/module path).
    private val TARGET_VIEW_ID_SUBSTRINGS = setOf(
        "player_overflow_button",
        "exit_fullscreen",
        "app_promo_dismiss",
        "open_app_button"
    )

    // Exact button texts matched case-insensitively after trimming whitespace.
    private val TARGET_TEXTS = setOf(
        "open in app",
        "use the app",
        "not now"
    )

    /**
     * Walks [root]'s subtree and calls [performClick] for every node that matches a
     * known YouTube dismiss target.
     *
     * @return `true` if at least one [performClick] call returned `true`.
     */
    fun handle(
        root: AccessibilityNodeInfo,
        performClick: (AccessibilityNodeInfo) -> Boolean
    ): Boolean {
        var anyClicked = false
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.addLast(root)

        while (stack.isNotEmpty()) {
            val node = stack.removeLast()
            val isRoot = node === root

            // Enqueue children before we might recycle this node.
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { stack.addLast(it) }
            }

            if (matchesTarget(node)) {
                if (performClick(node)) {
                    anyClicked = true
                }
            }

            // Root is owned by the caller; only recycle nodes we obtained via getChild.
            if (!isRoot) node.recycle()
        }

        return anyClicked
    }

    private fun matchesTarget(node: AccessibilityNodeInfo): Boolean {
        val viewId = node.viewIdResourceName
        if (viewId != null && TARGET_VIEW_ID_SUBSTRINGS.any { viewId.contains(it) }) {
            return true
        }

        val text = node.text?.toString()?.trim()?.lowercase()
        if (text != null && text in TARGET_TEXTS) {
            return true
        }

        return false
    }
}
