package com.bannerkill.detection

import com.bannerkill.data.dao.LearnedSignalDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Watches for user re-engagement with a node that BannerKill recently dismissed.
 * If re-engagement happens within the 10-second window, the dismissal is classified
 * as a false positive and a negative weight adjustment is written to the DB.
 *
 * Thread-safety: [trackDismissal] and [purgeExpired] are called from the scanner
 * HandlerThread; [onNodeReengaged] is called from the main thread. All map mutations
 * are guarded by [synchronized] on [pendingMap].
 */
class UndoMonitor(
    private val learnedSignalDao: LearnedSignalDao,
    private val scope: CoroutineScope
) {
    // key   = nodeId (viewIdResourceName or node text)
    // value = (domain, keyword, dismissTimestampMs)
    private val pendingMap = HashMap<String, Triple<String, String, Long>>()

    /**
     * Called after a successful ACTION_CLICK on a scored node.
     * Stores the dismissal context so re-engagement within 10 s can be detected.
     */
    fun trackDismissal(domain: String, keyword: String, nodeId: String) {
        synchronized(pendingMap) {
            pendingMap[nodeId] = Triple(domain, keyword, System.currentTimeMillis())
        }
    }

    /**
     * Called when a TYPE_VIEW_CLICKED event fires for [nodeId].
     * If the node was dismissed within the last 10 s, records a false positive.
     */
    fun onNodeReengaged(nodeId: String) {
        synchronized(pendingMap) {
            val entry = pendingMap.remove(nodeId) ?: return
            val (domain, keyword, timestamp) = entry
            if (System.currentTimeMillis() - timestamp < 10_000L) {
                recordFalsePositive(domain, keyword)
            }
        }
    }

    /** Removes all entries whose dismissal timestamp is older than 10 seconds. */
    fun purgeExpired() {
        val now = System.currentTimeMillis()
        synchronized(pendingMap) {
            val iter = pendingMap.entries.iterator()
            while (iter.hasNext()) {
                if (now - iter.next().value.third >= 10_000L) iter.remove()
            }
        }
    }

    private fun recordFalsePositive(domain: String, keyword: String) {
        scope.launch(Dispatchers.IO) {
            FalsePositiveRecorder.record(domain, keyword, learnedSignalDao)
        }
    }
}
