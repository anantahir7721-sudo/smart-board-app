package com.example.ui.canvas

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.example.data.MeasureUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared live geometry state for interactive drafting instruments so strokes drawn near a
 * Ruler, Protractor, Compass, or Set Square magnetically snap straight/circular with exact readouts.
 */
@Stable
class RulerInstrumentState(
    initialX: Float = 120f,
    initialY: Float = 260f,
    initialAngleDeg: Float = 0f,
) {
    var posX by mutableFloatStateOf(initialX)
    var posY by mutableFloatStateOf(initialY)
    var angleDeg by mutableFloatStateOf(initialAngleDeg)
    var widthPx by mutableFloatStateOf(0f)
    var heightPx by mutableFloatStateOf(0f)
}

@Stable
class ProtractorInstrumentState(
    initialX: Float = 160f,
    initialY: Float = 180f,
    initialRayAngleDeg: Float = 45f,
) {
    var posX by mutableFloatStateOf(initialX)
    var posY by mutableFloatStateOf(initialY)
    var rayAngleDeg by mutableFloatStateOf(initialRayAngleDeg)
    var widthPx by mutableFloatStateOf(0f)
    var heightPx by mutableFloatStateOf(0f)
    var bottomPaddingPx by mutableFloatStateOf(0f)
}

@Stable
class CompassInstrumentState(
    initialCenterX: Float = 380f,
    initialCenterY: Float = 420f,
    initialRadiusPx: Float = 150f,
) {
    var centerX by mutableFloatStateOf(initialCenterX)
    var centerY by mutableFloatStateOf(initialCenterY)
    var radiusPx by mutableFloatStateOf(initialRadiusPx)
}

@Stable
class SetSquareInstrumentState(
    initialX: Float = 190f,
    initialY: Float = 240f,
    initialAngleDeg: Float = 0f,
) {
    var posX by mutableFloatStateOf(initialX)
    var posY by mutableFloatStateOf(initialY)
    var angleDeg by mutableFloatStateOf(initialAngleDeg)
    var sizePx by mutableFloatStateOf(0f)
}

enum class SnapKind { RULER, PROTRACTOR_ARC, PROTRACTOR_BASE, PROTRACTOR_RAY, COMPASS, SET_SQUARE }

data class SnapResult(
    val kind: SnapKind,
    val start: Offset,
    val end: Offset,
    val label: String,
    val arcCenter: Offset = Offset.Zero,
    val arcRadius: Float = 0f,
    val arcStartRad: Float = 0f,
    val arcEndRad: Float = 0f,
)

/**
 * Pure-Kotlin magnetic snapping calculations in **screen coordinates** (before converting to world space).
 */
object InstrumentSnapping {
    private const val SNAP_TOLERANCE_PX = 46f
    private const val ZERO_MAGNET_PX = 58f

    fun rulerZeroPoint(ruler: RulerInstrumentState, topEdge: Boolean = true): Offset {
        val w = ruler.widthPx.coerceAtLeast(100f)
        val h = ruler.heightPx.coerceAtLeast(40f)
        val cx = ruler.posX + w / 2f
        val cy = ruler.posY + h / 2f
        val localX = -w / 2f
        val localY = if (topEdge) -h / 2f else h / 2f
        return rotateAround(cx, cy, localX, localY, ruler.angleDeg)
    }

    fun trySnapToRuler(
        rawStartScreen: Offset,
        rawEndScreen: Offset,
        ruler: RulerInstrumentState,
        unit: MeasureUnit,
        rulerTotalCm: Double = 15.0,
    ): SnapResult? {
        val w = ruler.widthPx
        val h = ruler.heightPx
        if (w < 50f || h < 20f) return null
        val cx = ruler.posX + w / 2f
        val cy = ruler.posY + h / 2f
        val localStart = toLocal(rawStartScreen, cx, cy, ruler.angleDeg)
        val localEnd = toLocal(rawEndScreen, cx, cy, ruler.angleDeg)

        val distTop = abs(localStart.y - (-h / 2f))
        val distBot = abs(localStart.y - (h / 2f))
        val withinX = localStart.x in (-w / 2f - 42f)..(w / 2f + 42f)
        if (!withinX) return null

        val snapTop = distTop <= distBot && distTop <= SNAP_TOLERANCE_PX
        val snapBot = distBot < distTop && distBot <= SNAP_TOLERANCE_PX
        if (!snapTop && !snapBot) return null

        val edgeY = if (snapTop) -h / 2f else h / 2f
        // Lock cleanly to exact 0 mark when user begins near the left end of the ruler!
        val startX = if (abs(localStart.x - (-w / 2f)) <= ZERO_MAGNET_PX) -w / 2f else localStart.x
        val endX = localEnd.x.coerceIn(-w / 2f, w / 2f + 220f)

        val snappedStart = rotateAround(cx, cy, startX, edgeY, ruler.angleDeg)
        val snappedEnd = rotateAround(cx, cy, endX, edgeY, ruler.angleDeg)

        val pxLen = abs(endX - startX)
        val cmLen = (pxLen / w) * rulerTotalCm
        val displayLen = convertCmToUnit(cmLen, unit)
        val startNote = if (startX == -w / 2f) "0 → " else ""
        return SnapResult(
            kind = SnapKind.RULER,
            start = snappedStart,
            end = snappedEnd,
            label = "$startNote${formatNum(displayLen)} ${unit.symbol}",
        )
    }

    fun trySnapToProtractor(
        rawStartScreen: Offset,
        rawEndScreen: Offset,
        protractor: ProtractorInstrumentState,
        unit: MeasureUnit,
    ): SnapResult? {
        val w = protractor.widthPx
        val h = protractor.heightPx
        if (w < 80f || h < 60f) return null
        val r = w * 0.48f
        val center = Offset(protractor.posX + w / 2f, protractor.posY + h - protractor.bottomPaddingPx)

        val ds = rawStartScreen - center
        val distStart = ds.getDistance()

        // 1. Arc snap along curved 0°-180° rim
        if (abs(distStart - r) <= SNAP_TOLERANCE_PX && rawStartScreen.y <= center.y + 18f) {
            val aStart = atan2(rawStartScreen.y - center.y, rawStartScreen.x - center.x)
            val aEnd = atan2(rawEndScreen.y - center.y, rawEndScreen.x - center.x)
            val deg = abs((aEnd - aStart) * 180.0 / PI)
            val cleanDeg = if (deg > 180.0) 360.0 - deg else deg
            return SnapResult(
                kind = SnapKind.PROTRACTOR_ARC,
                start = Offset(center.x + r * cos(aStart), center.y + r * sin(aStart)),
                end = Offset(center.x + r * cos(aEnd), center.y + r * sin(aEnd)),
                label = "${formatNum(cleanDeg)}° arc",
                arcCenter = center,
                arcRadius = r,
                arcStartRad = aStart,
                arcEndRad = aEnd,
            )
        }

        // 2. Ray snap starting near the protractor center origin
        if (distStart <= ZERO_MAGNET_PX) {
            val de = rawEndScreen - center
            val len = de.getDistance().coerceAtLeast(10f)
            val rawDeg = (-atan2(de.y, de.x) * 180.0 / PI)
            val clampedDeg = rawDeg.coerceIn(0.0, 180.0)
            // Soft snap to exact 5° increments if close
            val snappedDeg = (kotlin.math.round(clampedDeg / 5.0) * 5.0).let {
                if (abs(it - clampedDeg) <= 2.2) it else clampedDeg
            }
            val rad = Math.toRadians(-snappedDeg)
            val end = Offset(center.x + (len * cos(rad)).toFloat(), center.y + (len * sin(rad)).toFloat())
            val cmLen = (len / r) * 6.0
            return SnapResult(
                kind = SnapKind.PROTRACTOR_RAY,
                start = center,
                end = end,
                label = "∠ ${formatNum(snappedDeg)}°  (${formatNum(convertCmToUnit(cmLen, unit))} ${unit.symbol})",
            )
        }

        // 3. Baseline snap along flat bottom edge of protractor
        if (abs(rawStartScreen.y - center.y) <= SNAP_TOLERANCE_PX &&
            rawStartScreen.x in (center.x - r - 24f)..(center.x + r + 24f)
        ) {
            val sx = if (abs(rawStartScreen.x - center.x) <= 32f) center.x else rawStartScreen.x
            val ex = rawEndScreen.x
            val cmLen = (abs(ex - sx) / r) * 6.0
            return SnapResult(
                kind = SnapKind.PROTRACTOR_BASE,
                start = Offset(sx, center.y),
                end = Offset(ex, center.y),
                label = "${formatNum(convertCmToUnit(cmLen, unit))} ${unit.symbol}",
            )
        }

        return null
    }

    fun trySnapToCompass(
        rawStartScreen: Offset,
        rawEndScreen: Offset,
        compass: CompassInstrumentState,
    ): SnapResult? {
        val r = compass.radiusPx
        if (r < 30f) return null
        val c = Offset(compass.centerX, compass.centerY)
        val dist = (rawStartScreen - c).getDistance()
        if (abs(dist - r) > SNAP_TOLERANCE_PX) return null

        val aStart = atan2(rawStartScreen.y - c.y, rawStartScreen.x - c.x)
        val aEnd = atan2(rawEndScreen.y - c.y, rawEndScreen.x - c.x)
        val deg = abs((aEnd - aStart) * 180.0 / PI)
        val cleanDeg = if (deg > 180.0) 360.0 - deg else deg
        return SnapResult(
            kind = SnapKind.COMPASS,
            start = Offset(c.x + r * cos(aStart), c.y + r * sin(aStart)),
            end = Offset(c.x + r * cos(aEnd), c.y + r * sin(aEnd)),
            label = "r=${formatNum(r / 25.0)}cm  ${formatNum(cleanDeg)}°",
            arcCenter = c,
            arcRadius = r,
            arcStartRad = aStart,
            arcEndRad = aEnd,
        )
    }

    fun trySnapToSetSquare(
        rawStartScreen: Offset,
        rawEndScreen: Offset,
        sq: SetSquareInstrumentState,
        unit: MeasureUnit,
    ): SnapResult? {
        val s = sq.sizePx
        if (s < 60f) return null
        val cx = sq.posX + s / 2f
        val cy = sq.posY + s / 2f
        val pad = 12f
        // Vertices in local space centered at (0,0)
        val vTop = Offset(-s / 2f + pad, -s / 2f + pad)
        val vCorner = Offset(-s / 2f + pad, s / 2f - pad)
        val vRight = Offset(s / 2f - pad, s / 2f - pad)

        val ls = toLocal(rawStartScreen, cx, cy, sq.angleDeg)
        val le = toLocal(rawEndScreen, cx, cy, sq.angleDeg)

        val edges = listOf(
            vTop to vCorner,    // Vertical 90° leg
            vCorner to vRight,  // Horizontal 90° leg
            vTop to vRight,     // 45° hypotenuse
        )

        var bestDist = SNAP_TOLERANCE_PX
        var bestEdge: Pair<Offset, Offset>? = null
        for (edge in edges) {
            val d = pointToSegmentDist(ls, edge.first, edge.second)
            if (d < bestDist) {
                bestDist = d
                bestEdge = edge
            }
        }
        val edge = bestEdge ?: return null
        val pStartLocal = projectOntoSegmentClamped(ls, edge.first, edge.second, extend = 60f)
        val pEndLocal = projectOntoSegmentClamped(le, edge.first, edge.second, extend = 200f)

        val start = rotateAround(cx, cy, pStartLocal.x, pStartLocal.y, sq.angleDeg)
        val end = rotateAround(cx, cy, pEndLocal.x, pEndLocal.y, sq.angleDeg)
        val pxLen = hypot(pEndLocal.x - pStartLocal.x, pEndLocal.y - pStartLocal.y)
        val cmLen = (pxLen / s) * 8.0
        return SnapResult(
            kind = SnapKind.SET_SQUARE,
            start = start,
            end = end,
            label = "${formatNum(convertCmToUnit(cmLen, unit))} ${unit.symbol}",
        )
    }

    /**
     * Generates smooth polyline points along a circular arc from [startRad] to [endRad]
     * taking the shorter direction (or nearly full circle).
     */
    fun buildArcPoints(center: Offset, radius: Float, startRad: Float, endRad: Float, steps: Int = 36): List<Offset> {
        var delta = endRad - startRad
        while (delta > PI) delta -= (2 * PI).toFloat()
        while (delta < -PI) delta += (2 * PI).toFloat()
        val count = steps.coerceAtLeast(8)
        return (0..count).map { i ->
            val a = startRad + (delta * i / count)
            Offset(center.x + radius * cos(a), center.y + radius * sin(a))
        }
    }

    private fun toLocal(p: Offset, cx: Float, cy: Float, angleDeg: Float): Offset {
        val dx = p.x - cx
        val dy = p.y - cy
        val rad = Math.toRadians((-angleDeg).toDouble())
        val rx = dx * cos(rad) - dy * sin(rad)
        val ry = dx * sin(rad) + dy * cos(rad)
        return Offset(rx.toFloat(), ry.toFloat())
    }

    private fun rotateAround(cx: Float, cy: Float, lx: Float, ly: Float, angleDeg: Float): Offset {
        val rad = Math.toRadians(angleDeg.toDouble())
        val wx = cx + (lx * cos(rad) - ly * sin(rad)).toFloat()
        val wy = cy + (lx * sin(rad) + ly * cos(rad)).toFloat()
        return Offset(wx, wy)
    }

    private fun pointToSegmentDist(p: Offset, a: Offset, b: Offset): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq < 0.001f) return (p - a).getDistance()
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
    }

    private fun projectOntoSegmentClamped(p: Offset, a: Offset, b: Offset, extend: Float): Offset {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        val ux = dx / len
        val uy = dy / len
        val proj = (p.x - a.x) * ux + (p.y - a.y) * uy
        // Snap cleanly to exact vertex if near 0
        val clamped = when {
            abs(proj) <= 28f -> 0f
            else -> proj.coerceIn(-extend, len + extend)
        }
        return Offset(a.x + clamped * ux, a.y + clamped * uy)
    }

    private fun convertCmToUnit(cm: Double, unit: MeasureUnit): Double =
        cm * (unit.unitsPer100Px / MeasureUnit.CM.unitsPer100Px)

    private fun formatNum(v: Double): String {
        val rounded = kotlin.math.round(v * 10.0) / 10.0
        return if (rounded == rounded.toLong().toDouble()) "${rounded.toLong()}"
        else String.format(java.util.Locale.US, "%.1f", rounded)
    }
}
