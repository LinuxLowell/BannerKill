package com.bannerkill.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.HandlerThread
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.bannerkill.data.AppDatabase
import com.bannerkill.data.SettingsRepository
import com.bannerkill.data.entity.DismissalLog
import com.bannerkill.data.entity.PendingReview
import com.bannerkill.debug.DebugLogBuffer
import com.bannerkill.debug.DebugOverlayManager
import com.bannerkill.detection.ChromeDisambiguationHandler
import com.bannerkill.detection.CookieDetectionEngine
import com.bannerkill.detection.DetectionEngine
import com.bannerkill.detection.NodeScorer
import com.bannerkill.detection.UndoMonitor
import com.bannerkill.detection.YouTubeHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class BannerKillService : AccessibilityService() {

    // ── Threading ──────────────────────────────────────────────────────────────
    private lateinit var handlerThread: HandlerThread
    private lateinit var handler: Handler

    // Accessed only on the main thread (accessibility events are delivered there).
    private var pendingScanRunnable: Runnable? = null

    // ── Dependencies ───────────────────────────────────────────────────────────
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var scorer: NodeScorer
    private lateinit var undoMonitor: UndoMonitor
    private lateinit var debugOverlayManager: DebugOverlayManager
    private lateinit var cookieEngine: CookieDetectionEngine

    // Cancelled in onDestroy; re-created in onServiceConnected to handle restarts.
    private lateinit var serviceScope: CoroutineScope

    // Accessed only on handlerThread inside runBlocking — no synchronisation needed.
    private val cooldownMap = HashMap<String, Long>()

    // Timestamp of the last successful click action. Used to suppress re-scans
    // triggered by the flood of CONTENT_CHANGED events that follow a dismissal.
    // Accessed only on handlerThread — no synchronisation needed.
    private var lastActionTimestamp = 0L
    private val POST_ACTION_COOLDOWN_MS = 2_000L

    // Captured in onServiceConnected; immutable after that.
    private var screenWidth: Int = 0
    private var screenHeight: Int = 0

    // ── Lifecycle ──────────────────────────────────────────────────────────────

    override fun onServiceConnected() {
        handlerThread = HandlerThread("BannerKillScanner").also { it.start() }
        handler = Handler(handlerThread.looper)

        db = AppDatabase.getDatabase(this)
        settings = SettingsRepository(this)

        screenWidth = resources.displayMetrics.widthPixels
        screenHeight = resources.displayMetrics.heightPixels

        scorer = NodeScorer(
            keywordDao = db.keywordEntryDao(),
            learnedSignalDao = db.learnedSignalDao(),
            screenHeight = screenHeight
        )

        serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        undoMonitor = UndoMonitor(db.learnedSignalDao(), serviceScope)
        debugOverlayManager = DebugOverlayManager(this)

        cookieEngine = CookieDetectionEngine(
            keywordDao = db.keywordEntryDao(),
            screenHeight = screenHeight
        )
        serviceScope.launch { cookieEngine.seedCookieKeywordsIfEmpty() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onInterrupt() {
        // no-op — required by AccessibilityService contract
    }

    override fun onDestroy() {
        super.onDestroy()
        debugOverlayManager.hide()
        serviceScope.cancel()
        handlerThread.quitSafely()
    }

    // ── Event handling ─────────────────────────────────────────────────────────

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!settings.serviceEnabled) return
        val packageName = event.packageName?.toString() ?: return

        // Package gate — android:packageNames was removed from the XML config so that
        // events from YouTube (not a browser) can reach the service. All package
        // routing is handled here in code rather than in the static XML filter.
        val isBrowser = packageName in BROWSER_PACKAGES
        val isYouTube = packageName == YouTubeHandler.YOUTUBE_PACKAGE
        if (!isBrowser && !isYouTube) return

        // Undo monitor: a click on a node we previously dismissed means it may have
        // been a false positive. Handled immediately, not debounced.
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED) {
            val source = event.source
            if (source != null) {
                val nodeId = source.viewIdResourceName ?: source.text?.toString()
                if (nodeId != null) undoMonitor.onNodeReengaged(nodeId)
                source.recycle()
            }
        }

        // Debounce: cancel the previously queued scan and schedule a fresh one.
        pendingScanRunnable?.let { handler.removeCallbacks(it) }
        val runnable = Runnable {
            // All detection work runs on handlerThread, never the main thread.
            runBlocking {
                processEvent(domain = packageName, browserPackage = packageName)
            }
        }
        pendingScanRunnable = runnable
        handler.postDelayed(runnable, 200L)
    }

    // ── Detection and action ───────────────────────────────────────────────────

    private suspend fun processEvent(domain: String, browserPackage: String) {
        // Housekeeping: remove expired undo-monitor entries before doing any work.
        undoMonitor.purgeExpired()

        // Suppress scans that arrive in the wake of a recent dismissal. The burst of
        // CONTENT_CHANGED events that browsers fire while a modal is closing would
        // otherwise cause the detection pass to run on transiently-visible page nodes.
        val now = System.currentTimeMillis()
        if (now - lastActionTimestamp < POST_ACTION_COOLDOWN_MS) return

        if (db.allowlistEntryDao().isDomainAllowlisted(domain)) return

        // getRootInActiveWindow() may return null if no window is available.
        val root = rootInActiveWindow ?: return

        // ── Chrome / browser "See [App] In…" disambiguation sheet ────────────
        // Runs before the general detection pass. On a successful click we update
        // the action timestamp and return — running the full detection pass on a
        // page that is mid-transition causes the engine to click exposed page links,
        // which is the DuckDuckGo-specific bug this early-return fixes.
        if (browserPackage in BROWSER_PACKAGES) {
            val disambiguationClicked = ChromeDisambiguationHandler.handle(root) { node ->
                node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            if (disambiguationClicked) {
                lastActionTimestamp = now
                root.recycle()
                if (settings.loggingEnabled) {
                    db.dismissalLogDao().insert(
                        DismissalLog(
                            timestamp = now,
                            domain = domain,
                            keyword = "disambiguation:continue",
                            confidence = 1.0f,
                            browserPackage = browserPackage
                        )
                    )
                }
                return
            }
        }

        val threshold = settings.confidenceThreshold
        val engine = DetectionEngine(scorer = scorer, threshold = threshold)

        try {
            val result = engine.analyze(root, domain)

            // ── Debug overlay & log ──────────────────────────────────────────
            // Bounds are captured here while nodes are still valid; overlay
            // rendering is posted to the main thread by DebugOverlayManager.
            val allScored = result.toAutoDismiss + result.toReview
            if (settings.debugModeEnabled) {
                debugOverlayManager.show(allScored, threshold, screenWidth, screenHeight)
                for (node in allScored) {
                    DebugLogBuffer.log(
                        "[$browserPackage] domain=${node.domain} " +
                            "kw=${node.matchedKeyword ?: "?"} " +
                            "conf=${(node.confidence * 100).toInt()}%"
                    )
                }
            } else {
                debugOverlayManager.hide()
            }

            val now = System.currentTimeMillis()

            // ── Auto-dismiss ─────────────────────────────────────────────────
            for (scoredNode in result.toAutoDismiss) {
                val key = scoredNode.node.viewIdResourceName
                    ?: scoredNode.node.text?.toString()

                if (key == null) {
                    recycleIfNotRoot(scoredNode.node, root)
                    continue
                }

                val cooldownExpiry = cooldownMap[key]
                if (cooldownExpiry != null && cooldownExpiry > now) {
                    recycleIfNotRoot(scoredNode.node, root)
                    continue
                }

                val clicked = scoredNode.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                if (clicked) {
                    lastActionTimestamp = now
                    undoMonitor.trackDismissal(
                        domain = domain,
                        keyword = scoredNode.matchedKeyword ?: "",
                        nodeId = key
                    )
                } else {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }

                cooldownMap[key] = now + 3_000L

                if (settings.loggingEnabled) {
                    db.dismissalLogDao().insert(
                        DismissalLog(
                            timestamp = now,
                            domain = domain,
                            keyword = scoredNode.matchedKeyword ?: "",
                            confidence = scoredNode.confidence,
                            browserPackage = browserPackage
                        )
                    )
                }

                recycleIfNotRoot(scoredNode.node, root)
            }

            // ── Queue for review ─────────────────────────────────────────────
            for (scoredNode in result.toReview) {
                db.pendingReviewDao().insert(
                    PendingReview(
                        timestamp = now,
                        domain = domain,
                        nodeDescription = scoredNode.node.text?.toString()
                            ?: scoredNode.node.contentDescription?.toString()
                            ?: scoredNode.node.className?.toString()
                            ?: "unknown",
                        confidence = scoredNode.confidence
                    )
                )
                recycleIfNotRoot(scoredNode.node, root)
            }

            // ── Cookie/GDPR banner pass ───────────────────────────────────────
            // Fully isolated from the main detection pass — separate keyword set,
            // separate score computation, shared cooldown map.
            if (settings.cookieBannerEnabled) {
                val cookieNodes = cookieEngine.analyze(root, domain)
                for (scored in cookieNodes) {
                    val key = scored.node.viewIdResourceName
                        ?: scored.node.text?.toString()

                    if (key == null) {
                        recycleIfNotRoot(scored.node, root)
                        continue
                    }

                    val cooldownExpiry = cooldownMap[key]
                    if (cooldownExpiry != null && cooldownExpiry > now) {
                        recycleIfNotRoot(scored.node, root)
                        continue
                    }

                    val clicked = scored.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    if (clicked) {
                        lastActionTimestamp = now
                        undoMonitor.trackDismissal(
                            domain = domain,
                            keyword = scored.matchedKeyword ?: "",
                            nodeId = key
                        )
                    } else {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                    }

                    cooldownMap[key] = now + 3_000L

                    if (settings.loggingEnabled) {
                        db.dismissalLogDao().insert(
                            DismissalLog(
                                timestamp = now,
                                domain = domain,
                                keyword = scored.matchedKeyword ?: "",
                                confidence = scored.confidence,
                                browserPackage = browserPackage
                            )
                        )
                    }

                    recycleIfNotRoot(scored.node, root)
                }
            }

            // ── YouTube special-case ─────────────────────────────────────────
            // Runs after generic detection to catch YouTube-specific overlay patterns
            // that may not carry CTA keyword text the scorer would recognise.
            if (settings.youtubeHandlerEnabled && browserPackage == YouTubeHandler.YOUTUBE_PACKAGE) {
                YouTubeHandler.handle(root) { node ->
                    node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
            }
        } finally {
            root.recycle()
        }
    }

    private fun recycleIfNotRoot(node: AccessibilityNodeInfo, root: AccessibilityNodeInfo) {
        if (node !== root) node.recycle()
    }

    companion object {
        private val BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "org.mozilla.fennec_fdroid",
            "com.duckduckgo.mobile.android"
        )
    }
}
