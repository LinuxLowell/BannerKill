package com.bannerkill.debug

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import com.bannerkill.detection.ScoredNode

// SYSTEM_ALERT_WINDOW permission must be granted manually by the user in
// Settings → Apps → Special app access → Display over other apps, or via
// Settings.ACTION_MANAGE_OVERLAY_PERMISSION. Without it, show() throws
// SecurityException on API 23+.
class DebugOverlayManager(private val context: Context) {

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    // Accessed only on the main thread (all mutations are inside mainHandler.post).
    private var overlayView: View? = null

    private data class NodeDrawData(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val confidence: Float,
        val label: String
    )

    fun show(
        scoredNodes: List<ScoredNode>,
        threshold: Float,
        screenWidth: Int,
        screenHeight: Int
    ) {
        // Pre-compute bounds on the calling thread while nodes are still valid.
        val rect = Rect()
        val drawData = scoredNodes.map { sn ->
            sn.node.getBoundsInScreen(rect)
            NodeDrawData(
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
                confidence = sn.confidence,
                label = "${sn.matchedKeyword ?: "?"} ${(sn.confidence * 100).toInt()}%"
            )
        }

        mainHandler.post {
            removeOverlay()

            val view = object : View(context) {
                private val greenPaint = strokePaint("#4CAF50")
                private val yellowPaint = strokePaint("#FFC107")
                private val redPaint = strokePaint("#F44336")
                private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.WHITE
                    textSize = 32f
                    setShadowLayer(3f, 1f, 1f, Color.BLACK)
                }

                override fun onDraw(canvas: Canvas) {
                    for (data in drawData) {
                        val paint = when {
                            data.confidence == 0f -> redPaint
                            data.confidence >= threshold -> greenPaint
                            else -> yellowPaint
                        }
                        canvas.drawRect(
                            data.left.toFloat(),
                            data.top.toFloat(),
                            data.right.toFloat(),
                            data.bottom.toFloat(),
                            paint
                        )
                        canvas.drawText(
                            data.label,
                            data.left.toFloat(),
                            (data.top - 12).toFloat().coerceAtLeast(textPaint.textSize),
                            textPaint
                        )
                    }
                }

                private fun strokePaint(hex: String) =
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 4f
                        color = Color.parseColor(hex)
                    }
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            )

            runCatching { windowManager.addView(view, params) }
                .onSuccess { overlayView = view }
        }
    }

    fun hide() {
        mainHandler.post { removeOverlay() }
    }

    private fun removeOverlay() {
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
            overlayView = null
        }
    }
}
