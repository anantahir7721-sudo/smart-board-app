package com.example.math

import androidx.compose.ui.geometry.Offset
import com.example.data.ShapeElement
import com.example.data.ShapeKind
import com.example.data.StrokePoint
import com.example.data.distanceToSegment
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Lightweight geometric sketch recognizer for the Magic Shape Pen.
 * Automatically snaps rough freehand drawings into crisp Lines, Circles, Rectangles, Diamonds, or Triangles.
 */
object ShapeRecognizer {
    fun recognize(points: List<StrokePoint>, color: Long, strokeWidth: Float): ShapeElement? {
        if (points.size < 4) return null

        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var pathLen = 0f

        for (i in points.indices) {
            val p = points[i]
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
            if (i > 0) {
                val prev = points[i - 1]
                pathLen += hypot(p.x - prev.x, p.y - prev.y)
            }
        }

        val w = maxX - minX
        val h = maxY - minY
        val diag = hypot(w, h)
        if (diag < 28f || pathLen < 24f) return null

        val first = points.first()
        val last = points.last()
        val endDist = hypot(last.x - first.x, last.y - first.y)

        // 1. Straight line check
        if (endDist > diag * 0.78f && pathLen < endDist * 1.18f) {
            val startOff = Offset(first.x, first.y)
            val endOff = Offset(last.x, last.y)
            val maxDev = points.maxOf { distanceToSegment(Offset(it.x, it.y), startOff, endOff) }
            if (maxDev < diag * 0.085f) {
                return ShapeElement(
                    kind = ShapeKind.LINE,
                    startX = first.x,
                    startY = first.y,
                    endX = last.x,
                    endY = last.y,
                    color = color,
                    strokeWidth = strokeWidth,
                )
            }
        }

        // Only closed shapes below
        val isClosed = endDist < max(diag * 0.34f, 45f)
        if (!isClosed) return null

        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        val rx = max(w / 2f, 1f)
        val ry = max(h / 2f, 1f)

        // 2. Circle / Ellipse check: normalized radial variance
        val normRadii = points.map { p ->
            val nx = (p.x - cx) / rx
            val ny = (p.y - cy) / ry
            hypot(nx, ny)
        }
        val avgR = normRadii.average().toFloat()
        val stdR = sqrt(normRadii.map { (it - avgR) * (it - avgR) }.average()).toFloat()
        if (stdR < 0.145f && avgR in 0.80f..1.18f) {
            return ShapeElement(
                kind = ShapeKind.CIRCLE,
                startX = minX,
                startY = minY,
                endX = maxX,
                endY = maxY,
                color = color,
                strokeWidth = strokeWidth,
            )
        }

        // 3. Rectangle check: perimeter ratio and edge proximity
        val rectPerimeter = 2f * (w + h)
        val onRectEdgeCount = points.count { p ->
            val dLeft = abs(p.x - minX)
            val dRight = abs(p.x - maxX)
            val dTop = abs(p.y - minY)
            val dBottom = abs(p.y - maxY)
            val nearest = min(min(dLeft, dRight), min(dTop, dBottom))
            nearest < diag * 0.12f
        }
        val rectFitRatio = onRectEdgeCount.toFloat() / points.size.toFloat()
        if (rectFitRatio > 0.78f && pathLen in (rectPerimeter * 0.72f)..(rectPerimeter * 1.38f)) {
            return ShapeElement(
                kind = ShapeKind.RECT,
                startX = minX,
                startY = minY,
                endX = maxX,
                endY = maxY,
                color = color,
                strokeWidth = strokeWidth,
            )
        }

        // 4. Triangle check: compare against bounding box triangle (top-mid, bottom-left, bottom-right)
        val top = Offset(cx, minY)
        val bl = Offset(minX, maxY)
        val br = Offset(maxX, maxY)
        val triFit = points.count { p ->
            val po = Offset(p.x, p.y)
            val d = min(
                distanceToSegment(po, top, bl),
                min(distanceToSegment(po, bl, br), distanceToSegment(po, br, top))
            )
            d < diag * 0.13f
        }.toFloat() / points.size.toFloat()
        if (triFit > 0.74f) {
            return ShapeElement(
                kind = ShapeKind.TRIANGLE,
                startX = minX,
                startY = minY,
                endX = maxX,
                endY = maxY,
                color = color,
                strokeWidth = strokeWidth,
            )
        }

        return null
    }

    private fun hypot(x: Float, y: Float): Float = sqrt(x * x + y * y)
}
