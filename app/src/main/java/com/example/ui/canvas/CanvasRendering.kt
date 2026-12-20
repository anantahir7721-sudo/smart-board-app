package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.example.data.BoardBackground
import com.example.data.DrawingTool
import com.example.data.GridPattern
import com.example.data.LaserPoint
import com.example.data.ShapeElement
import com.example.data.ShapeKind
import com.example.data.StampElement
import com.example.data.StrokeElement
import com.example.math.Geometry3DCalculator
import com.example.math.MathEngine
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

fun DrawScope.drawBoardBackground(
    bg: BoardBackground,
    pattern: GridPattern,
    panOffset: Offset,
    zoom: Float,
) {
    drawRect(Color(bg.colorLong))
    if (pattern == GridPattern.PLAIN) return

    val lineColor = Color(bg.lineColorLong).copy(alpha = if (bg.isDark) 0.55f else 0.65f)
    val baseSpacing = 44f * zoom.coerceIn(0.45f, 3.5f)
    val w = size.width
    val h = size.height
    val offX = ((panOffset.x % baseSpacing) + baseSpacing) % baseSpacing
    val offY = ((panOffset.y % baseSpacing) + baseSpacing) % baseSpacing

    when (pattern) {
        GridPattern.PLAIN -> Unit
        GridPattern.RULED -> {
            var y = offY
            while (y < h) {
                drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
                y += baseSpacing
            }
            // Subtle margin rule
            val marginX = (panOffset.x + 90f * zoom)
            if (marginX in 0f..w) {
                drawLine(
                    Color(0xFFEF4444).copy(alpha = 0.28f),
                    Offset(marginX, 0f),
                    Offset(marginX, h),
                    strokeWidth = 1.5f,
                )
            }
        }
        GridPattern.GRID -> {
            var x = offX
            while (x < w) {
                drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += baseSpacing
            }
            var y = offY
            while (y < h) {
                drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += baseSpacing
            }
        }
        GridPattern.DOTS -> {
            val r = (2.1f * zoom).coerceIn(1.2f, 3.8f)
            var x = offX
            while (x < w) {
                var y = offY
                while (y < h) {
                    drawCircle(lineColor, radius = r, center = Offset(x, y))
                    y += baseSpacing
                }
                x += baseSpacing
            }
        }
        GridPattern.ISOMETRIC -> {
            val step = baseSpacing * 1.15f
            val dx = step
            val dy = step * 0.57735f // tan(30 deg)
            // Vertical lines
            var x = ((panOffset.x % dx) + dx) % dx
            while (x < w) {
                drawLine(lineColor.copy(alpha = 0.45f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += dx
            }
            // +30 deg diagonals
            val span = h + w
            var startY = -w * 0.58f + ((panOffset.y + panOffset.x * 0.577f) % (dy * 2f))
            while (startY < span) {
                drawLine(
                    lineColor.copy(alpha = 0.45f),
                    Offset(0f, startY),
                    Offset(w, startY + w * 0.57735f),
                    strokeWidth = 1f,
                )
                drawLine(
                    lineColor.copy(alpha = 0.45f),
                    Offset(0f, startY),
                    Offset(w, startY - w * 0.57735f),
                    strokeWidth = 1f,
                )
                startY += dy * 2f
            }
        }
        GridPattern.MUSIC -> {
            val lineGap = 14f * zoom.coerceIn(0.6f, 2.5f)
            val staffHeight = lineGap * 4f
            val groupStep = staffHeight + lineGap * 5.2f
            var groupY = ((panOffset.y % groupStep) + groupStep) % groupStep
            while (groupY < h) {
                for (i in 0..4) {
                    val y = groupY + i * lineGap
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
                }
                groupY += groupStep
            }
        }
    }
}

private fun smoothStrokePoints(pts: List<com.example.data.StrokePoint>): List<Offset> {
    if (pts.size <= 2) return pts.map { Offset(it.x, it.y) }
    val out = ArrayList<Offset>(pts.size)
    out.add(Offset(pts.first().x, pts.first().y))
    for (i in 1 until pts.size - 1) {
        val prev = pts[i - 1]
        val cur = pts[i]
        val next = pts[i + 1]
        // Lightweight 3-tap smoothing filter removes raw digitizer jitter without lag
        out.add(
            Offset(
                x = prev.x * 0.2f + cur.x * 0.6f + next.x * 0.2f,
                y = prev.y * 0.2f + cur.y * 0.6f + next.y * 0.2f,
            )
        )
    }
    out.add(Offset(pts.last().x, pts.last().y))
    return out
}

private fun buildSmoothPath(pts: List<Offset>, dx: Float = 0f, dy: Float = 0f): Path {
    return Path().apply {
        moveTo(pts[0].x + dx, pts[0].y + dy)
        if (pts.size == 2) {
            lineTo(pts[1].x + dx, pts[1].y + dy)
        } else {
            for (i in 1 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = (p0.x + p1.x) / 2f + dx
                val midY = (p0.y + p1.y) / 2f + dy
                quadraticTo(p0.x + dx, p0.y + dy, midX, midY)
            }
            lineTo(pts.last().x + dx, pts.last().y + dy)
        }
    }
}

private fun chalkHash(seed: Int): Float {
    var x = seed
    x = x xor (x shl 13)
    x = x xor (x shr 17)
    x = x xor (x shl 5)
    return ((x and 0xFFFF).toFloat() / 65535f) * 2f - 1f // -1f..1f
}

fun DrawScope.drawVectorStroke(
    stroke: StrokeElement,
    ecoMode: Boolean = false,
) {
    val rawPts = stroke.points
    if (rawPts.isEmpty()) return

    val baseColor = Color(stroke.color).copy(
        alpha = when (stroke.tool) {
            DrawingTool.HIGHLIGHTER -> 0.34f
            DrawingTool.CHALK -> 0.86f
            else -> stroke.alpha
        }
    )

    if (rawPts.size == 1) {
        val c = Offset(rawPts[0].x, rawPts[0].y)
        val dotW = (stroke.strokeWidth * rawPts[0].p.coerceIn(0.32f, 1.55f)).coerceIn(1.4f, 48f)
        if (stroke.tool == DrawingTool.CHALK && !ecoMode) {
            drawCircle(baseColor.copy(alpha = 0.22f), dotW * 0.92f, c)
            drawCircle(baseColor.copy(alpha = 0.72f), dotW * 0.54f, c)
            val s = stroke.id.hashCode()
            for (k in 0..8) {
                val ox = chalkHash(s + k * 31) * dotW * 0.8f
                val oy = chalkHash(s + k * 57) * dotW * 0.8f
                val r = (0.9f + kotlin.math.abs(chalkHash(s + k * 91)) * 1.4f)
                drawCircle(baseColor.copy(alpha = 0.35f), r, c + Offset(ox, oy))
            }
        } else {
            drawCircle(baseColor, dotW / 2f, c)
        }
        return
    }

    val smoothPts = smoothStrokePoints(rawPts)
    val path = buildSmoothPath(smoothPts)
    val hasPressure = !ecoMode && StylusInputHelper.hasPressureVariation(rawPts)

    when (stroke.tool) {
        DrawingTool.HIGHLIGHTER -> {
            drawPath(
                path = path,
                color = baseColor,
                style = Stroke(
                    width = stroke.strokeWidth * 3.2f,
                    cap = StrokeCap.Square,
                    join = StrokeJoin.Round,
                ),
            )
        }
        DrawingTool.CHALK -> {
            val avgP = if (hasPressure) rawPts.map { it.p }.average().toFloat().coerceIn(0.45f, 1.45f) else 1f
            val w = stroke.strokeWidth * avgP
            // Layer 1: Soft powdery chalk dust halo
            drawPath(
                path = path,
                color = baseColor.copy(alpha = if (ecoMode) 0.28f else 0.18f),
                style = Stroke(
                    width = w * 1.55f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            // Layer 2: Textured primary chalk core with organic surface breakup
            drawPath(
                path = path,
                color = baseColor.copy(alpha = 0.68f),
                style = Stroke(
                    width = w * 1.08f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = if (ecoMode) null else PathEffect.dashPathEffect(floatArrayOf(w * 0.9f + 2f, 1.4f, w * 0.45f + 1.5f, 1.8f)),
                ),
            )
            if (!ecoMode) {
                // Layer 3: Offset dry-chalk parallel grain streak (chalk hits board bumps unevenly)
                val offsetCore = buildSmoothPath(smoothPts, dx = 1.1f, dy = -0.9f)
                drawPath(
                    path = offsetCore,
                    color = baseColor.copy(alpha = 0.42f),
                    style = Stroke(
                        width = (w * 0.58f).coerceAtLeast(1.6f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.2f, 2.4f, 1.4f, 3.0f)),
                    ),
                )
                // Layer 4: Deterministic powdery chalk dust stipple along the curve (zero flicker!)
                val seedBase = stroke.id.hashCode()
                val stride = (smoothPts.size / 110).coerceAtLeast(1)
                val spread = w * 0.68f
                val maxDotR = (w * 0.16f).coerceIn(1.0f, 2.8f)
                var i = 0
                while (i < smoothPts.size) {
                    val p = smoothPts[i]
                    val next = smoothPts[min(i + 1, smoothPts.lastIndex)]
                    val tx = next.x - p.x
                    val ty = next.y - p.y
                    val len = sqrt(tx * tx + ty * ty).coerceAtLeast(0.001f)
                    val nx = -ty / len
                    val ny = tx / len

                    val h1 = chalkHash(seedBase + i * 37 + 11)
                    val h2 = chalkHash(seedBase + i * 73 + 29)
                    val h3 = chalkHash(seedBase + i * 101 + 53)
                    val h4 = chalkHash(seedBase + i * 149 + 7)
                    // Dense inner chalk grain speck
                    drawCircle(
                        color = baseColor.copy(alpha = 0.28f + kotlin.math.abs(h2) * 0.36f),
                        radius = (0.7f + kotlin.math.abs(h3) * maxDotR),
                        center = Offset(p.x + nx * h1 * spread * 0.6f, p.y + ny * h1 * spread * 0.6f),
                    )
                    // Outer powdery dust flake
                    if (kotlin.math.abs(h4) > 0.35f) {
                        drawCircle(
                            color = baseColor.copy(alpha = 0.16f + kotlin.math.abs(h4) * 0.20f),
                            radius = (0.6f + kotlin.math.abs(h1) * maxDotR * 0.8f),
                            center = Offset(p.x + nx * h4 * spread * 1.25f, p.y + ny * h4 * spread * 1.25f),
                        )
                    }
                    // Tiny micro-hole texture dot (chalk skips microscopic slate grain)
                    if (i % 3 == 0) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.16f),
                            radius = (0.55f + kotlin.math.abs(h2) * maxDotR * 0.5f),
                            center = Offset(p.x + nx * h3 * spread * 0.38f, p.y + ny * h3 * spread * 0.38f),
                        )
                    }
                    i += stride
                }
            }
        }
        DrawingTool.CALLIGRAPHY -> {
            if (hasPressure) {
                var smoothW = stroke.strokeWidth * rawPts.first().p.coerceIn(0.32f, 1.55f) * 1.2f
                for (i in 1 until smoothPts.size) {
                    val p0 = smoothPts[i - 1]
                    val p1 = smoothPts[i]
                    val targetW = StylusInputHelper.computeSegmentWidth(
                        baseWidth = stroke.strokeWidth * 1.25f,
                        p0 = rawPts[i - 1].p,
                        p1 = rawPts[i].p,
                        hasRealPressure = true,
                    )
                    smoothW = smoothW * 0.55f + targetW * 0.45f
                    drawLine(
                        color = baseColor,
                        start = p0,
                        end = p1,
                        strokeWidth = smoothW,
                        cap = StrokeCap.Square,
                    )
                }
            } else {
                // Smooth chisel nib with layered angled ribbon + ink density shading
                drawPath(
                    path = path,
                    color = baseColor,
                    style = Stroke(
                        width = stroke.strokeWidth * 1.25f,
                        cap = StrokeCap.Square,
                        join = StrokeJoin.Round,
                    ),
                )
            }
            if (!ecoMode) {
                drawPath(
                    path = buildSmoothPath(smoothPts, dx = stroke.strokeWidth * 0.28f, dy = -stroke.strokeWidth * 0.28f),
                    color = baseColor.copy(alpha = 0.52f),
                    style = Stroke(
                        width = stroke.strokeWidth * 0.62f,
                        cap = StrokeCap.Butt,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
        DrawingTool.FOUNTAIN -> {
            // Pressure- & velocity-smoothed fountain pen with silk-damped width transitions & tapered tail
            var smoothW = stroke.strokeWidth * (if (hasPressure) rawPts.first().p.coerceIn(0.32f, 1.55f) else 1f)
            for (i in 1 until smoothPts.size) {
                val p0 = smoothPts[i - 1]
                val p1 = smoothPts[i]
                val dx = p1.x - p0.x
                val dy = p1.y - p0.y
                val dist = sqrt(dx * dx + dy * dy)
                val endTaper = if (smoothPts.size > 6 && i > smoothPts.size - 4) {
                    ((smoothPts.size - i) / 4f).coerceIn(0.42f, 1f)
                } else 1f
                val targetW = StylusInputHelper.computeSegmentWidth(
                    baseWidth = stroke.strokeWidth,
                    p0 = rawPts[i - 1].p,
                    p1 = rawPts[i].p,
                    hasRealPressure = hasPressure,
                    dist = dist,
                ) * endTaper
                smoothW = smoothW * (if (hasPressure) 0.52f else 0.72f) + targetW * (if (hasPressure) 0.48f else 0.28f)
                val mid = if (i < smoothPts.lastIndex) {
                    val p2 = smoothPts[i + 1]
                    Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
                } else p1
                val segStart = if (i == 1) p0 else Offset((smoothPts[i - 2].x + p0.x) * 0.5f, (smoothPts[i - 2].y + p0.y) * 0.5f)
                val seg = Path().apply {
                    moveTo(segStart.x, segStart.y)
                    quadraticTo(p0.x, p0.y, mid.x, mid.y)
                }
                drawPath(
                    path = seg,
                    color = baseColor,
                    style = Stroke(width = smoothW.coerceIn(1.2f, 52f), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
        DrawingTool.NEON -> {
            if (!ecoMode) {
                drawPath(
                    path = path,
                    color = baseColor.copy(alpha = 0.22f),
                    style = Stroke(
                        width = stroke.strokeWidth * 3.1f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
            drawPath(
                path = path,
                color = baseColor.copy(alpha = 0.65f),
                style = Stroke(
                    width = stroke.strokeWidth * 1.72f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.94f),
                style = Stroke(
                    width = (stroke.strokeWidth * 0.58f).coerceAtLeast(1.8f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
        DrawingTool.RAINBOW -> {
            for (i in 1 until smoothPts.size) {
                val p0 = smoothPts[i - 1]
                val p1 = smoothPts[i]
                val hue = ((i * 5.5f) % 360f)
                val col = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.88f, 0.96f)))
                drawLine(
                    color = col,
                    start = p0,
                    end = p1,
                    strokeWidth = stroke.strokeWidth * 1.15f,
                    cap = StrokeCap.Round,
                )
            }
        }
        DrawingTool.DASHED -> {
            drawPath(
                path = path,
                color = baseColor,
                style = Stroke(
                    width = stroke.strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke.strokeWidth * 3.2f, stroke.strokeWidth * 2.2f)),
                ),
            )
        }
        DrawingTool.ARROW_PEN -> {
            drawPath(
                path = path,
                color = baseColor,
                style = Stroke(
                    width = stroke.strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            if (smoothPts.size >= 2) {
                val prev = smoothPts[(smoothPts.size - 4).coerceAtLeast(0)]
                val tip = smoothPts.last()
                val angle = atan2((tip.y - prev.y).toDouble(), (tip.x - prev.x).toDouble())
                val headLen = (stroke.strokeWidth * 3.6f).coerceIn(14f, 36f)
                drawLine(
                    baseColor,
                    tip,
                    Offset(tip.x - (headLen * cos(angle - 0.5)).toFloat(), tip.y - (headLen * sin(angle - 0.5)).toFloat()),
                    stroke.strokeWidth,
                    StrokeCap.Round,
                )
                drawLine(
                    baseColor,
                    tip,
                    Offset(tip.x - (headLen * cos(angle + 0.5)).toFloat(), tip.y - (headLen * sin(angle + 0.5)).toFloat()),
                    stroke.strokeWidth,
                    StrokeCap.Round,
                )
            }
        }
        else -> {
            if (hasPressure && stroke.tool == DrawingTool.PEN) {
                var smoothW = stroke.strokeWidth * rawPts.first().p.coerceIn(0.32f, 1.55f)
                for (i in 1 until smoothPts.size) {
                    val p0 = smoothPts[i - 1]
                    val p1 = smoothPts[i]
                    val targetW = StylusInputHelper.computeSegmentWidth(
                        baseWidth = stroke.strokeWidth,
                        p0 = rawPts[i - 1].p,
                        p1 = rawPts[i].p,
                        hasRealPressure = true,
                    )
                    smoothW = smoothW * 0.52f + targetW * 0.48f
                    drawLine(
                        color = baseColor,
                        start = p0,
                        end = p1,
                        strokeWidth = smoothW,
                        cap = StrokeCap.Round,
                    )
                }
            } else {
                drawPath(
                    path = path,
                    color = baseColor,
                    style = Stroke(
                        width = stroke.strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

fun DrawScope.drawVectorShape(shape: ShapeElement, isDarkBg: Boolean = false) {
    val color = Color(shape.color)
    val style = Stroke(
        width = shape.strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )
    val left = min(shape.startX, shape.endX)
    val top = min(shape.startY, shape.endY)
    val right = max(shape.startX, shape.endX)
    val bottom = max(shape.startY, shape.endY)
    val w = (right - left).coerceAtLeast(1f)
    val h = (bottom - top).coerceAtLeast(1f)
    val cx = left + w / 2f
    val cy = top + h / 2f

    when (shape.kind) {
        ShapeKind.LINE -> drawLine(color, Offset(shape.startX, shape.startY), Offset(shape.endX, shape.endY), shape.strokeWidth, StrokeCap.Round)
        ShapeKind.DASHED_LINE -> drawLine(
            color,
            Offset(shape.startX, shape.startY),
            Offset(shape.endX, shape.endY),
            shape.strokeWidth,
            StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)),
        )
        ShapeKind.ARROW -> drawArrow(Offset(shape.startX, shape.startY), Offset(shape.endX, shape.endY), color, shape.strokeWidth, both = false)
        ShapeKind.DOUBLE_ARROW -> drawArrow(Offset(shape.startX, shape.startY), Offset(shape.endX, shape.endY), color, shape.strokeWidth, both = true)
        ShapeKind.RECT -> {
            if (shape.filled) drawRect(color.copy(alpha = 0.16f), Offset(left, top), Size(w, h))
            drawRect(color, Offset(left, top), Size(w, h), style = style)
        }
        ShapeKind.ROUNDED_RECT -> {
            val cr = CornerRadius(min(w, h) * 0.16f)
            if (shape.filled) drawRoundRect(color.copy(alpha = 0.16f), Offset(left, top), Size(w, h), cr)
            drawRoundRect(color, Offset(left, top), Size(w, h), cr, style = style)
        }
        ShapeKind.CIRCLE -> {
            if (shape.filled) drawOval(color.copy(alpha = 0.16f), Offset(left, top), Size(w, h))
            drawOval(color, Offset(left, top), Size(w, h), style = style)
        }
        ShapeKind.TRIANGLE -> {
            val p = Path().apply {
                moveTo(cx, top)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
            if (shape.filled) drawPath(p, color.copy(alpha = 0.16f))
            drawPath(p, color, style = style)
        }
        ShapeKind.RIGHT_TRIANGLE -> {
            val p = Path().apply {
                moveTo(left, top)
                lineTo(left, bottom)
                lineTo(right, bottom)
                close()
            }
            if (shape.filled) drawPath(p, color.copy(alpha = 0.16f))
            drawPath(p, color, style = style)
            // Right angle marker square
            val m = min(w, h) * 0.14f
            drawRect(color, Offset(left, bottom - m), Size(m, m), style = Stroke(width = (shape.strokeWidth * 0.7f).coerceAtLeast(2f)))
        }
        ShapeKind.DIAMOND -> {
            val p = Path().apply {
                moveTo(cx, top)
                lineTo(right, cy)
                lineTo(cx, bottom)
                lineTo(left, cy)
                close()
            }
            if (shape.filled) drawPath(p, color.copy(alpha = 0.16f))
            drawPath(p, color, style = style)
        }
        ShapeKind.STAR -> {
            val outerRx = w / 2f
            val outerRy = h / 2f
            val innerRx = outerRx * 0.42f
            val innerRy = outerRy * 0.42f
            val p = Path().apply {
                for (i in 0 until 10) {
                    val angle = -PI / 2.0 + i * PI / 5.0
                    val rx = if (i % 2 == 0) outerRx else innerRx
                    val ry = if (i % 2 == 0) outerRy else innerRy
                    val px = cx + (cos(angle) * rx).toFloat()
                    val py = cy + (sin(angle) * ry).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            if (shape.filled) drawPath(p, color.copy(alpha = 0.16f))
            drawPath(p, color, style = style)
        }
        ShapeKind.AXES -> {
            drawArrow(Offset(left, bottom), Offset(right, bottom), color, shape.strokeWidth, both = false)
            drawArrow(Offset(left, bottom), Offset(left, top), color, shape.strokeWidth, both = false)
            // Tick marks
            val ticks = 5
            for (i in 1 until ticks) {
                val tx = left + (w / ticks) * i
                drawLine(color.copy(alpha = 0.6f), Offset(tx, bottom - 6f), Offset(tx, bottom + 6f), 2f)
                val ty = bottom - (h / ticks) * i
                drawLine(color.copy(alpha = 0.6f), Offset(left - 6f, ty), Offset(left + 6f, ty), 2f)
            }
        }
        ShapeKind.CONE -> drawCone3D(left, top, w, h, color, shape.strokeWidth, shape.filled)
        ShapeKind.CYLINDER -> drawCylinder3D(left, top, w, h, color, shape.strokeWidth, shape.filled)
        ShapeKind.SPHERE -> drawSphere3D(left, top, w, h, color, shape.strokeWidth, shape.filled)
        ShapeKind.HEMISPHERE -> drawHemisphere3D(left, top, w, h, color, shape.strokeWidth, shape.filled)
        ShapeKind.CUBE -> drawCube3D(left, top, w, h, color, shape.strokeWidth, shape.filled)
        ShapeKind.CUBOID -> drawCuboid3D(left, top, w, h, color, shape.strokeWidth, shape.filled, shape.depthRatio)
        ShapeKind.PYRAMID -> drawPyramid3D(left, top, w, h, color, shape.strokeWidth, shape.filled)
        ShapeKind.PRISM -> drawPrism3D(left, top, w, h, color, shape.strokeWidth, shape.filled, shape.depthRatio)
    }

    // Auto-calculated live dimensions + Volume / Area / Surface Area pill!
    if ((shape.showDimensions || shape.kind.is3D) && w > 28f && h > 16f) {
        val m = Geometry3DCalculator.calculateShapeMetrics(shape)
        val badgeBg = if (isDarkBg) Color(0xD80F172A) else Color(0xECFFFFFF)
        val badgeBorder = color.copy(alpha = 0.65f)
        val primaryText = if (isDarkBg) Color(0xFFF8FAFC) else Color(0xFF0F172A)
        val accentText = if (isDarkBg) Color(0xFF7DD3FC) else color

        val lines = buildList {
            if (shape.kind.is3D) add("${m.title} • ${m.formulaHint}")
            add(m.primaryDimensions)
            if (m.volumeOrArea.isNotBlank()) {
                val combo = listOf(m.volumeOrArea, m.surfaceOrPerimeter).filter { it.isNotBlank() }.joinToString("  |  ")
                add(combo)
            }
        }
        val boxW = (lines.maxOf { it.length } * 9.8f + 26f).coerceIn(150f, 440f)
        val boxH = lines.size * 22f + 16f
        val bx = cx - boxW / 2f
        val by = bottom + 12f

        drawRoundRect(badgeBg, Offset(bx, by), Size(boxW, boxH), CornerRadius(10f))
        drawRoundRect(badgeBorder, Offset(bx, by), Size(boxW, boxH), CornerRadius(10f), style = Stroke(1.8f))
        lines.forEachIndexed { idx, line ->
            val ty = by + 22f + idx * 21f
            drawStampText(
                text = line,
                x = cx,
                y = ty,
                color = if (idx == 0 && shape.kind.is3D) accentText else primaryText,
                sizePx = if (idx == lines.lastIndex) 16.5f else 15.5f,
                bold = idx == 0 || idx == lines.lastIndex,
                center = true,
            )
        }
    }
}

private fun DrawScope.drawCone3D(l: Float, t: Float, w: Float, h: Float, color: Color, sw: Float, filled: Boolean) {
    if (w < 2f || h < 2f) return
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    val rx = w / 2f
    val maxRy = h * 0.24f
    val ry = (w * 0.16f).coerceAtMost(maxRy).coerceAtLeast(min(10f, maxRy))
    val baseCy = t + h - ry
    val apex = Offset(l + rx, t)
    val body = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(l, baseCy)
        lineTo(l + w, baseCy)
        close()
    }
    if (filled) drawPath(body, color.copy(alpha = 0.14f))
    drawOval(color.copy(alpha = 0.16f), Offset(l, baseCy - ry), Size(w, ry * 2f))
    // Back arc dashed
    drawArc(color.copy(alpha = 0.6f), 180f, 180f, false, Offset(l, baseCy - ry), Size(w, ry * 2f), style = Stroke(sw * 0.7f, pathEffect = dash))
    // Front arc solid
    drawArc(color, 0f, 180f, false, Offset(l, baseCy - ry), Size(w, ry * 2f), style = Stroke(sw, cap = StrokeCap.Round))
    drawLine(color, apex, Offset(l, baseCy), sw, StrokeCap.Round)
    drawLine(color, apex, Offset(l + w, baseCy), sw, StrokeCap.Round)
    // Height (h) & Radius (r) internal guide lines
    drawLine(color.copy(alpha = 0.75f), apex, Offset(apex.x, baseCy), 2f, pathEffect = dash)
    drawLine(color.copy(alpha = 0.75f), Offset(apex.x, baseCy), Offset(l + w, baseCy), 2f, pathEffect = dash)
    drawStampText("h", apex.x + 8f, (apex.y + baseCy) / 2f, color, 17f, bold = true)
    drawStampText("r", apex.x + rx * 0.48f, baseCy - 8f, color, 17f, bold = true)
}

private fun DrawScope.drawCylinder3D(l: Float, t: Float, w: Float, h: Float, color: Color, sw: Float, filled: Boolean) {
    if (w < 2f || h < 2f) return
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    val maxRy = h * 0.22f
    val ry = (w * 0.15f).coerceAtMost(maxRy).coerceAtLeast(min(10f, maxRy))
    val topCy = t + ry
    val botCy = t + h - ry
    if (filled) drawRect(color.copy(alpha = 0.14f), Offset(l, topCy), Size(w, botCy - topCy))
    drawOval(color.copy(alpha = 0.22f), Offset(l, topCy - ry), Size(w, ry * 2f))
    drawOval(color, Offset(l, topCy - ry), Size(w, ry * 2f), style = Stroke(sw))
    drawLine(color, Offset(l, topCy), Offset(l, botCy), sw, StrokeCap.Round)
    drawLine(color, Offset(l + w, topCy), Offset(l + w, botCy), sw, StrokeCap.Round)
    drawArc(color.copy(alpha = 0.6f), 180f, 180f, false, Offset(l, botCy - ry), Size(w, ry * 2f), style = Stroke(sw * 0.7f, pathEffect = dash))
    drawArc(color, 0f, 180f, false, Offset(l, botCy - ry), Size(w, ry * 2f), style = Stroke(sw))
    drawLine(color.copy(alpha = 0.75f), Offset(l + w / 2f, topCy), Offset(l + w, topCy), 2f, pathEffect = dash)
    drawStampText("r", l + w * 0.72f, topCy - 6f, color, 16f, bold = true)
    drawStampText("h", l + w + 8f, (topCy + botCy) / 2f, color, 16f, bold = true)
}

private fun DrawScope.drawSphere3D(l: Float, t: Float, w: Float, h: Float, color: Color, sw: Float, filled: Boolean) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    val d = min(w, h)
    val cx = l + w / 2f
    val cy = t + h / 2f
    val r = d / 2f
    if (filled) drawCircle(color.copy(alpha = 0.14f), r, Offset(cx, cy))
    // Specular highlight dot
    drawCircle(Color.White.copy(alpha = 0.28f), r * 0.26f, Offset(cx - r * 0.34f, cy - r * 0.34f))
    drawCircle(color, r, Offset(cx, cy), style = Stroke(sw))
    // Equator ellipse
    val eqRy = r * 0.32f
    drawArc(color.copy(alpha = 0.55f), 180f, 180f, false, Offset(cx - r, cy - eqRy), Size(d, eqRy * 2f), style = Stroke(sw * 0.65f, pathEffect = dash))
    drawArc(color, 0f, 180f, false, Offset(cx - r, cy - eqRy), Size(d, eqRy * 2f), style = Stroke(sw * 0.75f))
    drawLine(color.copy(alpha = 0.75f), Offset(cx, cy), Offset(cx + r, cy), 2f, pathEffect = dash)
    drawCircle(color, 4f, Offset(cx, cy))
    drawStampText("r", cx + r * 0.45f, cy - 8f, color, 16f, bold = true)
}

private fun DrawScope.drawHemisphere3D(l: Float, t: Float, w: Float, h: Float, color: Color, sw: Float, filled: Boolean) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    val rx = w / 2f
    val r = min(rx, h)
    val cx = l + w / 2f
    val cy = t + h - r * 0.22f
    val ry = r * 0.28f
    if (filled) drawArc(color.copy(alpha = 0.15f), 180f, 180f, true, Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
    drawArc(color, 180f, 180f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(sw, cap = StrokeCap.Round))
    drawArc(color.copy(alpha = 0.6f), 180f, 180f, false, Offset(cx - r, cy - ry), Size(r * 2f, ry * 2f), style = Stroke(sw * 0.7f, pathEffect = dash))
    drawArc(color, 0f, 180f, false, Offset(cx - r, cy - ry), Size(r * 2f, ry * 2f), style = Stroke(sw))
    drawLine(color.copy(alpha = 0.75f), Offset(cx, cy), Offset(cx + r, cy), 2f, pathEffect = dash)
    drawStampText("r", cx + r * 0.45f, cy - 8f, color, 16f, bold = true)
}

private fun DrawScope.drawCube3D(l: Float, t: Float, w: Float, h: Float, color: Color, sw: Float, filled: Boolean) {
    val side = min(w, h) * 0.72f
    val off = side * 0.34f
    val fl = l + (w - side - off) / 2f
    val ft = t + (h - side - off) / 2f + off
    drawBox3DInternal(fl, ft, side, side, off, -off, color, sw, filled, labelSide = "a")
}

private fun DrawScope.drawCuboid3D(l: Float, t: Float, w: Float, h: Float, color: Color, sw: Float, filled: Boolean, depthRatio: Float) {
    val offX = w * 0.24f * depthRatio.coerceIn(0.6f, 1.3f)
    val offY = -min(w, h) * 0.22f
    val fw = w - offX
    val fh = h + offY
    drawBox3DInternal(l, t - offY, fw, fh, offX, offY, color, sw, filled, labelSide = "l")
}

private fun DrawScope.drawBox3DInternal(
    fl: Float, ft: Float, fw: Float, fh: Float, dx: Float, dy: Float,
    color: Color, sw: Float, filled: Boolean, labelSide: String,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    val fTL = Offset(fl, ft)
    val fTR = Offset(fl + fw, ft)
    val fBR = Offset(fl + fw, ft + fh)
    val fBL = Offset(fl, ft + fh)
    val bTL = Offset(fl + dx, ft + dy)
    val bTR = Offset(fl + fw + dx, ft + dy)
    val bBR = Offset(fl + fw + dx, ft + fh + dy)
    val bBL = Offset(fl + dx, ft + fh + dy)

    if (filled) {
        drawRect(color.copy(alpha = 0.14f), fTL, Size(fw, fh))
        val topFace = Path().apply { moveTo(fTL.x, fTL.y); lineTo(bTL.x, bTL.y); lineTo(bTR.x, bTR.y); lineTo(fTR.x, fTR.y); close() }
        drawPath(topFace, color.copy(alpha = 0.22f))
        val sideFace = Path().apply { moveTo(fTR.x, fTR.y); lineTo(bTR.x, bTR.y); lineTo(bBR.x, bBR.y); lineTo(fBR.x, fBR.y); close() }
        drawPath(sideFace, color.copy(alpha = 0.1f))
    }
    // Hidden back edges dashed
    drawLine(color.copy(alpha = 0.5f), fBL, bBL, sw * 0.65f, pathEffect = dash)
    drawLine(color.copy(alpha = 0.5f), bBL, bTL, sw * 0.65f, pathEffect = dash)
    drawLine(color.copy(alpha = 0.5f), bBL, bBR, sw * 0.65f, pathEffect = dash)
    // Visible front + top + right edges
    drawRect(color, fTL, Size(fw, fh), style = Stroke(sw, join = StrokeJoin.Round))
    drawLine(color, fTL, bTL, sw, StrokeCap.Round)
    drawLine(color, fTR, bTR, sw, StrokeCap.Round)
    drawLine(color, fBR, bBR, sw, StrokeCap.Round)
    drawLine(color, bTL, bTR, sw, StrokeCap.Round)
    drawLine(color, bTR, bBR, sw, StrokeCap.Round)
    drawStampText(labelSide, fl + fw / 2f, ft + fh - 8f, color, 16f, bold = true, center = true)
}

private fun DrawScope.drawPyramid3D(l: Float, t: Float, w: Float, h: Float, color: Color, sw: Float, filled: Boolean) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    val apex = Offset(l + w / 2f, t)
    val fBL = Offset(l + w * 0.08f, t + h * 0.92f)
    val fBR = Offset(l + w * 0.78f, t + h * 0.92f)
    val bBR = Offset(l + w * 0.96f, t + h * 0.72f)
    val bBL = Offset(l + w * 0.26f, t + h * 0.72f)
    val centerBase = Offset((fBL.x + bBR.x) / 2f, (fBL.y + bBR.y) / 2f)
    if (filled) {
        val leftFace = Path().apply { moveTo(apex.x, apex.y); lineTo(fBL.x, fBL.y); lineTo(fBR.x, fBR.y); close() }
        drawPath(leftFace, color.copy(alpha = 0.16f))
        val rightFace = Path().apply { moveTo(apex.x, apex.y); lineTo(fBR.x, fBR.y); lineTo(bBR.x, bBR.y); close() }
        drawPath(rightFace, color.copy(alpha = 0.09f))
    }
    // Hidden back edges
    drawLine(color.copy(alpha = 0.5f), fBL, bBL, sw * 0.65f, pathEffect = dash)
    drawLine(color.copy(alpha = 0.5f), bBL, bBR, sw * 0.65f, pathEffect = dash)
    drawLine(color.copy(alpha = 0.5f), apex, bBL, sw * 0.65f, pathEffect = dash)
    drawLine(color.copy(alpha = 0.75f), apex, centerBase, 2f, pathEffect = dash)
    // Visible edges
    drawLine(color, fBL, fBR, sw, StrokeCap.Round)
    drawLine(color, fBR, bBR, sw, StrokeCap.Round)
    drawLine(color, apex, fBL, sw, StrokeCap.Round)
    drawLine(color, apex, fBR, sw, StrokeCap.Round)
    drawLine(color, apex, bBR, sw, StrokeCap.Round)
    drawStampText("h", apex.x + 6f, (apex.y + centerBase.y) / 2f, color, 16f, bold = true)
}

private fun DrawScope.drawPrism3D(l: Float, t: Float, w: Float, h: Float, color: Color, sw: Float, filled: Boolean, depthRatio: Float) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    val dx = w * 0.28f * depthRatio.coerceIn(0.6f, 1.3f)
    val dy = -h * 0.22f
    val fTop = Offset(l + (w - dx) * 0.5f, t - dy)
    val fBL = Offset(l, t + h)
    val fBR = Offset(l + (w - dx), t + h)
    val bTop = Offset(fTop.x + dx, fTop.y + dy)
    val bBL = Offset(fBL.x + dx, fBL.y + dy)
    val bBR = Offset(fBR.x + dx, fBR.y + dy)

    if (filled) {
        val frontTri = Path().apply { moveTo(fTop.x, fTop.y); lineTo(fBL.x, fBL.y); lineTo(fBR.x, fBR.y); close() }
        drawPath(frontTri, color.copy(alpha = 0.16f))
    }
    drawLine(color.copy(alpha = 0.5f), fBL, bBL, sw * 0.65f, pathEffect = dash)
    drawLine(color.copy(alpha = 0.5f), bBL, bTop, sw * 0.65f, pathEffect = dash)
    drawLine(color.copy(alpha = 0.5f), bBL, bBR, sw * 0.65f, pathEffect = dash)
    drawLine(color, fTop, fBL, sw, StrokeCap.Round)
    drawLine(color, fBL, fBR, sw, StrokeCap.Round)
    drawLine(color, fBR, fTop, sw, StrokeCap.Round)
    drawLine(color, fTop, bTop, sw, StrokeCap.Round)
    drawLine(color, fBR, bBR, sw, StrokeCap.Round)
    drawLine(color, bTop, bBR, sw, StrokeCap.Round)
}

private fun DrawScope.drawArrow(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float,
    both: Boolean,
) {
    drawLine(color, start, end, strokeWidth, StrokeCap.Round)
    val headLen = (strokeWidth * 3.8f).coerceIn(14f, 34f)
    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())

    fun drawHead(tip: Offset, dirAngle: Double) {
        val p1 = Offset(
            tip.x - (headLen * cos(dirAngle - 0.48)).toFloat(),
            tip.y - (headLen * sin(dirAngle - 0.48)).toFloat(),
        )
        val p2 = Offset(
            tip.x - (headLen * cos(dirAngle + 0.48)).toFloat(),
            tip.y - (headLen * sin(dirAngle + 0.48)).toFloat(),
        )
        drawLine(color, tip, p1, strokeWidth, StrokeCap.Round)
        drawLine(color, tip, p2, strokeWidth, StrokeCap.Round)
    }
    drawHead(end, angle)
    if (both) drawHead(start, angle + PI)
}

fun DrawScope.drawLaserTrail(points: List<LaserPoint>, nowMs: Long) {
    if (points.isEmpty()) return
    val maxAgeMs = 1100f
    for (i in points.indices) {
        val pt = points[i]
        val age = (nowMs - pt.createdAtMs).coerceAtLeast(0L).toFloat()
        if (age >= maxAgeMs) continue
        val alpha = (1f - age / maxAgeMs).coerceIn(0f, 1f)
        val color = Color(pt.color)
        if (i > 0) {
            val prev = points[i - 1]
            if (pt.createdAtMs - prev.createdAtMs < 140L) {
                drawLine(
                    color = color.copy(alpha = alpha * 0.4f),
                    start = Offset(prev.x, prev.y),
                    end = Offset(pt.x, pt.y),
                    strokeWidth = 14f * alpha + 4f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = alpha * 0.9f),
                    start = Offset(prev.x, prev.y),
                    end = Offset(pt.x, pt.y),
                    strokeWidth = 4.5f * alpha + 1.5f,
                    cap = StrokeCap.Round,
                )
            }
        }
        if (i == points.lastIndex) {
            drawCircle(color.copy(alpha = alpha * 0.45f), radius = 16f, center = Offset(pt.x, pt.y))
            drawCircle(color.copy(alpha = alpha), radius = 7f, center = Offset(pt.x, pt.y))
            drawCircle(Color.White.copy(alpha = alpha), radius = 3.2f, center = Offset(pt.x, pt.y))
        }
    }
}

fun DrawScope.drawDiagramStamp(
    stamp: StampElement,
    isDarkBg: Boolean,
) {
    val color = Color(stamp.color)
    val inkColor = if (isDarkBg) Color(0xFFE8EEF5) else Color(0xFF1E293B)
    val cardBg = if (isDarkBg) Color(0xFF1E293B).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.88f)
    val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val rect = Rect(stamp.x, stamp.y, stamp.x + stamp.width, stamp.y + stamp.height)
    val cx = rect.center.x
    val cy = rect.center.y
    val w = stamp.width
    val h = stamp.height

    // Soft framing card
    drawRoundRect(cardBg, Offset(stamp.x, stamp.y), Size(w, h), CornerRadius(14f))
    drawRoundRect(color.copy(alpha = 0.45f), Offset(stamp.x, stamp.y), Size(w, h), CornerRadius(14f), style = Stroke(2f))

    when (stamp.stampKey) {
        "graph_plot" -> {
            val expr = stamp.extraData.ifBlank { "sin(x)" }
            val pad = 28f
            val gx0 = stamp.x + pad
            val gy0 = stamp.y + pad + 12f
            val gw = (w - pad * 2f).coerceAtLeast(40f)
            val gh = (h - pad * 2f - 18f).coerceAtLeast(40f)
            val ox = gx0 + gw / 2f
            val oy = gy0 + gh / 2f
            // Grid lines
            for (i in 0..4) {
                val tx = gx0 + gw * i / 4f
                val ty = gy0 + gh * i / 4f
                drawLine(inkColor.copy(alpha = 0.14f), Offset(tx, gy0), Offset(tx, gy0 + gh), 1f)
                drawLine(inkColor.copy(alpha = 0.14f), Offset(gx0, ty), Offset(gx0 + gw, ty), 1f)
            }
            // Axes
            drawLine(inkColor.copy(alpha = 0.65f), Offset(gx0, oy), Offset(gx0 + gw, oy), 2f)
            drawLine(inkColor.copy(alpha = 0.65f), Offset(ox, gy0), Offset(ox, gy0 + gh), 2f)
            // Curve
            val xRange = 5.0
            val yRange = 5.0
            val pts = MathEngine.sampleFunction(expr, -xRange, xRange, steps = 120)
            val path = Path()
            var started = false
            for ((xv, yv) in pts) {
                if (yv.isNaN() || yv.isInfinite() || kotlin.math.abs(yv) > 12.0) {
                    started = false
                    continue
                }
                val sx = ox + ((xv / xRange) * (gw / 2f)).toFloat()
                val sy = oy - ((yv / yRange) * (gh / 2f)).toFloat()
                if (!started) {
                    path.moveTo(sx, sy)
                    started = true
                } else {
                    path.lineTo(sx, sy)
                }
            }
            drawPath(path, color, style = Stroke(3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawStampText("y = $expr", stamp.x + 14f, stamp.y + 24f, color, 20f)
        }
        "element_card" -> {
            // extraData: "number|symbol|name|mass|categoryHex"
            val parts = stamp.extraData.split("|")
            val num = parts.getOrNull(0) ?: "1"
            val sym = parts.getOrNull(1) ?: "H"
            val name = parts.getOrNull(2) ?: "Hydrogen"
            val mass = parts.getOrNull(3) ?: "1.008"
            drawRoundRect(color.copy(alpha = 0.14f), Offset(stamp.x + 6f, stamp.y + 6f), Size(w - 12f, h - 12f), CornerRadius(10f))
            drawStampText(num, stamp.x + 18f, stamp.y + 34f, color, 26f, bold = true)
            drawStampText(sym, cx, cy + 16f, inkColor, 62f, bold = true, center = true)
            drawStampText(name, cx, stamp.y + h - 42f, inkColor, 22f, center = true)
            drawStampText(mass, cx, stamp.y + h - 16f, inkColor.copy(alpha = 0.7f), 17f, center = true)
        }
        "formula_card" -> {
            drawStampText(stamp.label, stamp.x + 16f, stamp.y + 28f, color, 18f, bold = true)
            drawStampText(stamp.extraData, cx, cy + 18f, inkColor, 24f, bold = true, center = true)
        }
        "axes_xy" -> {
            val pad = 28f
            val ox = stamp.x + pad
            val oy = stamp.y + h - pad
            drawArrow(Offset(ox, oy), Offset(stamp.x + w - pad, oy), color, 3f, false)
            drawArrow(Offset(ox, oy), Offset(ox, stamp.y + pad), color, 3f, false)
            drawStampText("x", stamp.x + w - pad + 4f, oy + 6f, inkColor, 18f, bold = true)
            drawStampText("y", ox - 18f, stamp.y + pad + 4f, inkColor, 18f, bold = true)
        }
        "unit_circle" -> {
            val r = min(w, h) * 0.34f
            drawLine(inkColor.copy(alpha = 0.45f), Offset(cx - r * 1.25f, cy), Offset(cx + r * 1.25f, cy), 1.8f)
            drawLine(inkColor.copy(alpha = 0.45f), Offset(cx, cy - r * 1.25f), Offset(cx, cy + r * 1.25f), 1.8f)
            drawCircle(color, radius = r, center = Offset(cx, cy), style = stroke)
            val a = -PI / 4.0
            val px = cx + (r * cos(a)).toFloat()
            val py = cy + (r * sin(a)).toFloat()
            drawLine(color, Offset(cx, cy), Offset(px, py), 3f)
            drawLine(Color(0xFFDC2626), Offset(px, py), Offset(px, cy), 2.5f)
            drawCircle(Color(0xFFDC2626), 5f, Offset(px, py))
            drawStampText("θ", cx + 22f, cy - 8f, inkColor, 18f)
        }
        "pythagoras" -> {
            val x1 = stamp.x + 42f
            val y1 = stamp.y + 30f
            val x2 = stamp.x + w - 42f
            val y2 = stamp.y + h - 38f
            val p = Path().apply {
                moveTo(x1, y1); lineTo(x1, y2); lineTo(x2, y2); close()
            }
            drawPath(p, color.copy(alpha = 0.1f))
            drawPath(p, color, style = stroke)
            drawRect(color, Offset(x1, y2 - 18f), Size(18f, 18f), style = Stroke(2f))
            drawStampText("a", x1 - 20f, (y1 + y2) / 2f, inkColor, 20f, bold = true)
            drawStampText("b", (x1 + x2) / 2f, y2 + 24f, inkColor, 20f, bold = true, center = true)
            drawStampText("c", (x1 + x2) / 2f + 16f, (y1 + y2) / 2f - 8f, color, 20f, bold = true)
        }
        "venn_2" -> {
            val r = min(w * 0.28f, h * 0.36f)
            drawCircle(color.copy(alpha = 0.2f), r, Offset(cx - r * 0.55f, cy))
            drawCircle(Color(0xFFD97706).copy(alpha = 0.2f), r, Offset(cx + r * 0.55f, cy))
            drawCircle(color, r, Offset(cx - r * 0.55f, cy), style = stroke)
            drawCircle(Color(0xFFD97706), r, Offset(cx + r * 0.55f, cy), style = stroke)
            drawStampText("A", cx - r * 0.9f, cy + 6f, inkColor, 22f, bold = true, center = true)
            drawStampText("B", cx + r * 0.9f, cy + 6f, inkColor, 22f, bold = true, center = true)
        }
        "venn_3" -> {
            val r = min(w, h) * 0.26f
            val c1 = Offset(cx, cy - r * 0.52f)
            val c2 = Offset(cx - r * 0.52f, cy + r * 0.38f)
            val c3 = Offset(cx + r * 0.52f, cy + r * 0.38f)
            drawCircle(color.copy(alpha = 0.16f), r, c1)
            drawCircle(Color(0xFF0F766E).copy(alpha = 0.16f), r, c2)
            drawCircle(Color(0xFFD97706).copy(alpha = 0.16f), r, c3)
            drawCircle(color, r, c1, style = stroke)
            drawCircle(Color(0xFF0F766E), r, c2, style = stroke)
            drawCircle(Color(0xFFD97706), r, c3, style = stroke)
        }
        "number_line" -> {
            val x0 = stamp.x + 24f
            val x1 = stamp.x + w - 24f
            drawArrow(Offset(x0, cy), Offset(x1, cy), color, 3f, both = true)
            for (i in -4..4) {
                val tx = x0 + 20f + (x1 - x0 - 40f) * ((i + 4) / 8f)
                drawLine(inkColor, Offset(tx, cy - 8f), Offset(tx, cy + 8f), 2f)
                drawStampText(i.toString(), tx, cy + 28f, inkColor, 15f, center = true)
            }
        }
        "fraction_bar" -> {
            val pad = 20f
            val bw = w - pad * 2f
            val bh = 28f
            val partsList = listOf(1, 2, 3, 4)
            partsList.forEachIndexed { row, divs ->
                val ry = stamp.y + 18f + row * (bh + 8f)
                for (d in 0 until divs) {
                    val segW = bw / divs
                    drawRect(
                        if (d == 0) color.copy(alpha = 0.25f) else Color.Transparent,
                        Offset(stamp.x + pad + d * segW, ry),
                        Size(segW, bh),
                    )
                    drawRect(color, Offset(stamp.x + pad + d * segW, ry), Size(segW, bh), style = Stroke(2f))
                    drawStampText("1/$divs", stamp.x + pad + d * segW + segW / 2f, ry + 19f, inkColor, 13f, center = true)
                }
            }
        }
        "resistor" -> {
            val y = cy
            val x0 = stamp.x + 18f
            val x1 = stamp.x + w - 18f
            val zx0 = cx - 44f
            val zx1 = cx + 44f
            drawLine(color, Offset(x0, y), Offset(zx0, y), 3.5f)
            val p = Path().apply {
                moveTo(zx0, y)
                val step = (zx1 - zx0) / 6f
                for (i in 1..5) {
                    lineTo(zx0 + step * i, y + if (i % 2 == 1) -18f else 18f)
                }
                lineTo(zx1, y)
            }
            drawPath(p, color, style = stroke)
            drawLine(color, Offset(zx1, y), Offset(x1, y), 3.5f)
            drawStampText("R", cx, y - 26f, inkColor, 19f, bold = true, center = true)
        }
        "capacitor" -> {
            drawLine(color, Offset(stamp.x + 20f, cy), Offset(cx - 10f, cy), 3.5f)
            drawLine(color, Offset(cx - 10f, cy - 30f), Offset(cx - 10f, cy + 30f), 4f)
            drawLine(color, Offset(cx + 10f, cy - 30f), Offset(cx + 10f, cy + 30f), 4f)
            drawLine(color, Offset(cx + 10f, cy), Offset(stamp.x + w - 20f, cy), 3.5f)
            drawStampText("C", cx, cy + 48f, inkColor, 18f, bold = true, center = true)
        }
        "battery" -> {
            drawLine(color, Offset(stamp.x + 20f, cy), Offset(cx - 10f, cy), 3.5f)
            drawLine(color, Offset(cx - 10f, cy - 32f), Offset(cx - 10f, cy + 32f), 4f)
            drawLine(color, Offset(cx + 10f, cy - 16f), Offset(cx + 10f, cy + 16f), 6f)
            drawLine(color, Offset(cx + 10f, cy), Offset(stamp.x + w - 20f, cy), 3.5f)
            drawStampText("+", cx - 22f, cy - 20f, inkColor, 20f, bold = true)
            drawStampText("−", cx + 18f, cy - 20f, inkColor, 20f, bold = true)
        }
        "bulb" -> {
            drawLine(color, Offset(stamp.x + 18f, cy), Offset(cx - 28f, cy), 3.5f)
            drawLine(color, Offset(cx + 28f, cy), Offset(stamp.x + w - 18f, cy), 3.5f)
            drawCircle(color, 28f, Offset(cx, cy), style = stroke)
            drawLine(color, Offset(cx - 18f, cy - 18f), Offset(cx + 18f, cy + 18f), 3f)
            drawLine(color, Offset(cx + 18f, cy - 18f), Offset(cx - 18f, cy + 18f), 3f)
        }
        "inclined_plane" -> {
            val bl = Offset(stamp.x + 28f, stamp.y + h - 32f)
            val br = Offset(stamp.x + w - 28f, stamp.y + h - 32f)
            val tr = Offset(stamp.x + w - 28f, stamp.y + 38f)
            val p = Path().apply { moveTo(bl.x, bl.y); lineTo(br.x, br.y); lineTo(tr.x, tr.y); close() }
            drawPath(p, color.copy(alpha = 0.1f))
            drawPath(p, color, style = stroke)
            // Block on ramp
            val bx = cx + 8f
            val by = cy - 6f
            drawRect(Color(0xFFD97706).copy(alpha = 0.45f), Offset(bx - 18f, by - 18f), Size(36f, 28f))
            drawArrow(Offset(bx, by), Offset(bx, by + 48f), Color(0xFFDC2626), 2.8f, false)
            drawStampText("θ", bl.x + 38f, bl.y - 10f, inkColor, 18f, bold = true)
            drawStampText("mg", bx + 8f, by + 48f, Color(0xFFDC2626), 16f, bold = true)
        }
        "convex_lens" -> {
            drawLine(inkColor.copy(alpha = 0.45f), Offset(stamp.x + 18f, cy), Offset(stamp.x + w - 18f, cy), 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            val p = Path().apply {
                moveTo(cx, stamp.y + 22f)
                quadraticTo(cx + 34f, cy, cx, stamp.y + h - 22f)
                quadraticTo(cx - 34f, cy, cx, stamp.y + 22f)
                close()
            }
            drawPath(p, color.copy(alpha = 0.18f))
            drawPath(p, color, style = stroke)
            drawCircle(Color(0xFFDC2626), 4f, Offset(cx - 64f, cy))
            drawCircle(Color(0xFFDC2626), 4f, Offset(cx + 64f, cy))
            drawStampText("F", cx - 64f, cy + 22f, inkColor, 16f, center = true)
            drawStampText("F", cx + 64f, cy + 22f, inkColor, 16f, center = true)
        }
        "sine_wave" -> {
            val x0 = stamp.x + 20f
            val x1 = stamp.x + w - 20f
            drawLine(inkColor.copy(alpha = 0.45f), Offset(x0, cy), Offset(x1, cy), 1.6f)
            val p = Path()
            val amp = h * 0.3f
            val steps = 72
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val px = x0 + t * (x1 - x0)
                val py = cy - sin(t * 4.0 * PI).toFloat() * amp
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            drawPath(p, color, style = stroke)
            drawStampText("λ", x0 + (x1 - x0) * 0.25f, stamp.y + 26f, inkColor, 18f, bold = true, center = true)
        }
        "free_body" -> {
            drawRect(color.copy(alpha = 0.22f), Offset(cx - 26f, cy - 26f), Size(52f, 52f))
            drawRect(color, Offset(cx - 26f, cy - 26f), Size(52f, 52f), style = stroke)
            drawArrow(Offset(cx, cy - 26f), Offset(cx, cy - 82f), Color(0xFF0F766E), 3f, false)
            drawArrow(Offset(cx, cy + 26f), Offset(cx, cy + 82f), Color(0xFFDC2626), 3f, false)
            drawArrow(Offset(cx + 26f, cy), Offset(cx + 82f, cy), Color(0xFF2563EB), 3f, false)
            drawArrow(Offset(cx - 26f, cy), Offset(cx - 82f, cy), Color(0xFFD97706), 3f, false)
            drawStampText("N", cx + 10f, cy - 70f, inkColor, 16f, bold = true)
            drawStampText("mg", cx + 10f, cy + 80f, inkColor, 16f, bold = true)
            drawStampText("F", cx + 74f, cy - 10f, inkColor, 16f, bold = true)
            drawStampText("f", cx - 78f, cy - 10f, inkColor, 16f, bold = true)
        }
        "benzene" -> {
            val r = min(w, h) * 0.34f
            val p = Path()
            for (i in 0 until 6) {
                val a = PI / 6.0 + i * PI / 3.0
                val px = cx + (r * cos(a)).toFloat()
                val py = cy + (r * sin(a)).toFloat()
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            p.close()
            drawPath(p, color, style = stroke)
            drawCircle(color, r * 0.56f, Offset(cx, cy), style = Stroke(2.6f))
            drawStampText("C₆H₆", cx, stamp.y + h - 14f, inkColor, 16f, bold = true, center = true)
        }
        "bohr_atom" -> {
            drawCircle(color, 12f, Offset(cx, cy))
            val r1 = min(w, h) * 0.2f
            val r2 = min(w, h) * 0.35f
            drawCircle(inkColor.copy(alpha = 0.5f), r1, Offset(cx, cy), style = Stroke(2f))
            drawCircle(inkColor.copy(alpha = 0.5f), r2, Offset(cx, cy), style = Stroke(2f))
            for (i in listOf(0.0, PI)) {
                drawCircle(Color(0xFF06B6D4), 5.5f, Offset(cx + (r1 * cos(i)).toFloat(), cy + (r1 * sin(i)).toFloat()))
            }
            for (i in listOf(0.5, 2.0, 3.6, 5.1)) {
                drawCircle(Color(0xFF06B6D4), 5.5f, Offset(cx + (r2 * cos(i)).toFloat(), cy + (r2 * sin(i)).toFloat()))
            }
        }
        "beaker" -> {
            val left = cx - 44f
            val right = cx + 44f
            val top = stamp.y + 30f
            val bottom = stamp.y + h - 28f
            val p = Path().apply { moveTo(left - 8f, top); lineTo(left, top + 12f); lineTo(left, bottom); lineTo(right, bottom); lineTo(right, top + 12f); lineTo(right + 8f, top) }
            drawRect(color.copy(alpha = 0.22f), Offset(left, cy), Size(right - left, bottom - cy))
            drawPath(p, inkColor, style = stroke)
            for (i in 1..3) {
                val ty = bottom - (bottom - top - 24f) * (i / 4f)
                drawLine(inkColor.copy(alpha = 0.5f), Offset(left + 6f, ty), Offset(left + 22f, ty), 2f)
            }
        }
        "flask" -> {
            val top = stamp.y + 28f
            val bottom = stamp.y + h - 26f
            val neckW = 16f
            val baseW = 56f
            val p = Path().apply {
                moveTo(cx - neckW, top); lineTo(cx - neckW, top + 46f)
                lineTo(cx - baseW, bottom); lineTo(cx + baseW, bottom)
                lineTo(cx + neckW, top + 46f); lineTo(cx + neckW, top)
            }
            val liq = Path().apply {
                moveTo(cx - 34f, cy + 16f); lineTo(cx - baseW + 2f, bottom - 2f)
                lineTo(cx + baseW - 2f, bottom - 2f); lineTo(cx + 34f, cy + 16f); close()
            }
            drawPath(liq, color.copy(alpha = 0.28f))
            drawPath(p, inkColor, style = stroke)
        }
        "test_tube" -> {
            val left = cx - 18f
            val top = stamp.y + 28f
            val tubeH = h - 56f
            drawRoundRect(color.copy(alpha = 0.28f), Offset(left, cy + 12f), Size(36f, top + tubeH - (cy + 12f)), CornerRadius(18f))
            drawRoundRect(inkColor, Offset(left, top), Size(36f, tubeH), CornerRadius(18f), style = stroke)
            drawLine(inkColor, Offset(left - 6f, top), Offset(left + 42f, top), 3.5f)
        }
        "dna_helix" -> {
            val top = stamp.y + 22f
            val bot = stamp.y + h - 22f
            val p1 = Path()
            val p2 = Path()
            val amp = w * 0.24f
            for (i in 0..48) {
                val t = i / 48f
                val y = top + t * (bot - top)
                val x1 = cx + (sin(t * 2.5 * PI) * amp).toFloat()
                val x2 = cx - (sin(t * 2.5 * PI) * amp).toFloat()
                if (i == 0) { p1.moveTo(x1, y); p2.moveTo(x2, y) } else { p1.lineTo(x1, y); p2.lineTo(x2, y) }
                if (i % 6 == 0) drawLine(inkColor.copy(alpha = 0.45f), Offset(x1, y), Offset(x2, y), 2f)
            }
            drawPath(p1, color, style = stroke)
            drawPath(p2, Color(0xFFD97706), style = stroke)
        }
        "animal_cell" -> {
            drawOval(color.copy(alpha = 0.14f), Offset(stamp.x + 20f, stamp.y + 24f), Size(w - 40f, h - 48f))
            drawOval(color, Offset(stamp.x + 20f, stamp.y + 24f), Size(w - 40f, h - 48f), style = stroke)
            drawCircle(Color(0xFF7C3AED).copy(alpha = 0.35f), 28f, Offset(cx - 12f, cy))
            drawCircle(Color(0xFF7C3AED), 28f, Offset(cx - 12f, cy), style = stroke)
            drawCircle(Color(0xFF7C3AED), 9f, Offset(cx - 12f, cy))
            drawOval(Color(0xFFD97706), Offset(cx + 32f, cy - 26f), Size(32f, 16f), style = Stroke(2.2f))
            drawOval(Color(0xFF0F766E), Offset(cx - 56f, cy + 28f), Size(28f, 14f), style = Stroke(2.2f))
            drawStampText("Nucleus", cx - 12f, cy + 44f, inkColor, 13f, center = true)
        }
        else -> {
            drawStampText(stamp.label, cx, cy, inkColor, 20f, bold = true, center = true)
        }
    }
}

fun DrawScope.drawStampText(
    text: String,
    x: Float,
    y: Float,
    color: Color,
    sizePx: Float,
    bold: Boolean = false,
    center: Boolean = false,
) {
    drawIntoCanvas { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.argb(
                (color.alpha * 255).toInt(),
                (color.red * 255).toInt(),
                (color.green * 255).toInt(),
                (color.blue * 255).toInt(),
            )
            textSize = sizePx
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.MONOSPACE
            textAlign = if (center) Paint.Align.CENTER else Paint.Align.LEFT
        }
        canvas.nativeCanvas.drawText(text, x, y, paint)
    }
}
