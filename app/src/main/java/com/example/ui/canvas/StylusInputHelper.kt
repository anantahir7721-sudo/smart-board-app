package com.example.ui.canvas

import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import com.example.data.StrokePoint
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure, testable helpers for Samsung S Pen and active Android stylus input:
 * - Pressure normalization (maps hardware 0..1 pressure onto an expressive ink factor)
 * - Tilt multiplier for calligraphy/chalk shading
 * - Smart palm rejection with hover awareness and post-lift cooldown
 * - Primary side-button & eraser-tip detection
 */
object StylusInputHelper {
    /** How long finger touches remain suppressed after the stylus lifts (ms). */
    const val PALM_REJECTION_COOLDOWN_MS: Long = 500L

    /** Find the active pointer index belonging to a stylus or stylus eraser, if any. */
    fun findStylusPointerIndex(event: MotionEvent): Int {
        for (i in 0 until event.pointerCount) {
            val type = event.getToolType(i)
            if (type == MotionEvent.TOOL_TYPE_STYLUS || type == MotionEvent.TOOL_TYPE_ERASER) {
                return i
            }
        }
        return -1
    }

    /** True when the stylus eraser end or barrel side button is actively pressed. */
    fun isStylusEraserActive(event: MotionEvent, pointerIndex: Int): Boolean {
        val toolIsEraser = pointerIndex in 0 until event.pointerCount &&
            event.getToolType(pointerIndex) == MotionEvent.TOOL_TYPE_ERASER
        val sideButtonPressed = (event.buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY) != 0
        return toolIsEraser || sideButtonPressed
    }

    /** True when hovering with the stylus side button held (shows red eraser hover cursor). */
    fun isHoverEraserActive(event: MotionEvent): Boolean {
        val type = if (event.pointerCount > 0) event.getToolType(0) else MotionEvent.TOOL_TYPE_UNKNOWN
        val sideBtn = (event.buttonState and MotionEvent.BUTTON_STYLUS_PRIMARY) != 0
        return type == MotionEvent.TOOL_TYPE_ERASER || sideBtn
    }

    /**
     * Maps raw Android pressure (typically 0.0..1.0 on Samsung Tab S9's 4,096-level EMR S Pen)
     * plus optional tilt angle (0..PI/2 rad) into a smooth ink width factor in [0.32f, 1.55f].
     */
    fun normalizeStylusPressure(
        rawPressure: Float,
        tiltRad: Float = 0f,
        useTiltBoost: Boolean = false,
    ): Float {
        if (rawPressure.isNaN() || rawPressure <= 0f) return 0.35f
        val clamped = rawPressure.coerceIn(0f, 1f)
        // Mild gamma curve gives fine hairline control at light touch and natural bold downstrokes.
        val curved = 0.32f + kotlin.math.sqrt(clamped) * 1.06f
        val tiltFactor = if (useTiltBoost && tiltRad > 0.25f) {
            1f + (sin(tiltRad.coerceIn(0f, (PI / 2.0).toFloat())).coerceIn(0f, 1f) - 0.24f).coerceAtLeast(0f) * 0.38f
        } else 1f
        return (curved * tiltFactor).coerceIn(0.32f, 1.55f)
    }

    /**
     * Decides whether a finger touch should be rejected to prevent resting-palm marks
     * or accidental palm-erase wipes while writing with the S Pen.
     */
    fun shouldRejectFingerTouch(
        nowMs: Long,
        lastStylusActiveMs: Long,
        isStylusHovering: Boolean,
        isStylusDown: Boolean,
        stylusOnlyMode: Boolean,
        cooldownMs: Long = PALM_REJECTION_COOLDOWN_MS,
    ): Boolean {
        if (stylusOnlyMode) return true
        if (isStylusDown || isStylusHovering) return true
        if (lastStylusActiveMs > 0L && (nowMs - lastStylusActiveMs) in 0L..cooldownMs) return true
        return false
    }

    /** Checks whether a stroke contains real varying pressure samples from a stylus. */
    fun hasPressureVariation(points: List<StrokePoint>): Boolean {
        if (points.size < 2) return false
        var minP = Float.MAX_VALUE
        var maxP = Float.MIN_VALUE
        for (i in points.indices) {
            val p = points[i].p
            if (p < minP) minP = p
            if (p > maxP) maxP = p
            if (maxP - minP > 0.08f) return true
        }
        return false
    }

    /** Computes an effective stroke width for a segment using real stylus pressure when available. */
    fun computeSegmentWidth(
        baseWidth: Float,
        p0: Float,
        p1: Float,
        hasRealPressure: Boolean,
        dist: Float = 0f,
    ): Float {
        if (hasRealPressure) {
            val avgP = ((p0 + p1) * 0.5f).coerceIn(0.32f, 1.55f)
            return (baseWidth * avgP).coerceIn(1.2f, 52f)
        }
        return (baseWidth * (1.32f - (dist / 48f)).coerceIn(0.48f, 1.38f)).coerceIn(1.4f, 44f)
    }

    /** Computes distance between two screen offsets cleanly. */
    fun distance(a: Offset, b: Offset): Float = hypot(a.x - b.x, a.y - b.y)
}

data class StylusHoverState(
    val position: Offset,
    val isEraser: Boolean,
)
