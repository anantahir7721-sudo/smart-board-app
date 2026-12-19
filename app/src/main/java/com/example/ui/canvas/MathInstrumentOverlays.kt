package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RulerOverlay(
    onDrawRuledLine: (start: Offset, end: Offset) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var posX by remember { mutableFloatStateOf(120f) }
    var posY by remember { mutableFloatStateOf(260f) }
    var angleDeg by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .rotate(angleDeg)
            .size(width = 360.dp, height = 74.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xE8F8FAFC))
            .border(1.5.dp, Color(0xFF0B63CE).copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val dx = (dragAmount.x * cos(rad) - dragAmount.y * sin(rad)).toFloat()
                    val dy = (dragAmount.x * sin(rad) + dragAmount.y * cos(rad)).toFloat()
                    posX += dx
                    posY += dy
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val totalCm = 15
            val stepPx = size.width / totalCm
            for (i in 0..(totalCm * 5)) {
                val x = i * (stepPx / 5f)
                val isCm = i % 5 == 0
                val tickH = if (isCm) 22.dp.toPx() else 11.dp.toPx()
                drawLine(
                    color = if (isCm) Color(0xFF0F172A) else Color(0xFF475569),
                    start = Offset(x, 0f),
                    end = Offset(x, tickH),
                    strokeWidth = if (isCm) 2f else 1.1f,
                )
                if (isCm && i > 0 && i < totalCm * 5) {
                    drawStampText("${i / 5}", x, 35.dp.toPx(), Color(0xFF0F172A), 22f, bold = true, center = true)
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${angleDeg.roundToInt()}°",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0B63CE),
                modifier = Modifier.padding(start = 6.dp, end = 4.dp),
            )
            IconButton(
                onClick = { angleDeg = (angleDeg + 15f) % 360f },
            ) {
                Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate ruler", tint = Color(0xFF0B63CE), modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val len = 620f
                    val start = Offset(posX + 40f, posY + 10f)
                    val end = Offset(start.x + (len * cos(rad)).toFloat(), start.y + (len * sin(rad)).toFloat())
                    onDrawRuledLine(start, end)
                },
            ) {
                Icon(Icons.Rounded.Straighten, contentDescription = "Trace line", tint = Color(0xFF0F766E), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close ruler", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun ProtractorOverlay(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var posX by remember { mutableFloatStateOf(160f) }
    var posY by remember { mutableFloatStateOf(180f) }
    var rayAngle by remember { mutableFloatStateOf(45f) }

    Box(
        modifier = modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .size(width = 300.dp, height = 165.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    posX += drag.x
                    posY += drag.y
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.width * 0.48f
            val center = Offset(size.width / 2f, size.height - 16.dp.toPx())
            drawArc(
                color = Color(0xDDFFFFFF),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - r, center.y - r),
                size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
            )
            drawArc(
                color = Color(0xFF0B63CE),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - r, center.y - r),
                size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                style = Stroke(width = 3f),
            )
            for (deg in 0..180 step 5) {
                val rad = Math.toRadians(180.0 + deg)
                val major = deg % 30 == 0
                val mid = deg % 10 == 0
                val inner = r - when {
                    major -> 24.dp.toPx()
                    mid -> 16.dp.toPx()
                    else -> 9.dp.toPx()
                }
                drawLine(
                    color = if (major) Color(0xFF0F172A) else Color(0xFF64748B),
                    start = Offset(center.x + (r * cos(rad)).toFloat(), center.y + (r * sin(rad)).toFloat()),
                    end = Offset(center.x + (inner * cos(rad)).toFloat(), center.y + (inner * sin(rad)).toFloat()),
                    strokeWidth = if (major) 2.2f else 1.2f,
                )
                if (major) {
                    val tr = r - 38.dp.toPx()
                    drawStampText(
                        "$deg°",
                        center.x + (tr * cos(rad)).toFloat(),
                        center.y + (tr * sin(rad)).toFloat() + 6f,
                        Color(0xFF0F172A),
                        20f,
                        bold = true,
                        center = true,
                    )
                }
            }
            // Measurement ray
            val mRad = Math.toRadians(180.0 + rayAngle)
            drawLine(
                color = Color(0xFFD97706),
                start = center,
                end = Offset(center.x + (r * cos(mRad)).toFloat(), center.y + (r * sin(mRad)).toFloat()),
                strokeWidth = 4f,
            )
            drawCircle(Color(0xFFD97706), 7f, center)
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xEE0F172A),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp),
            ) {
                Text(
                    text = "∠ ${rayAngle.roundToInt()}°",
                    fontFamily = JetBrainsMonoFamily,
                    color = Color(0xFFFBBF24),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = { rayAngle = (rayAngle + 15f) % 181f }) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = "Step angle", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close protractor", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun CompassOverlay(
    onStampCircle: (center: Offset, radius: Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var cx by remember { mutableFloatStateOf(300f) }
    var cy by remember { mutableFloatStateOf(320f) }
    var radius by remember { mutableFloatStateOf(120f) }

    Box(
        modifier = modifier
            .offset { IntOffset((cx - radius).roundToInt(), (cy - radius).roundToInt()) }
            .size(((radius * 2f) / 2.2f).coerceIn(140f, 340f).dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    cx += drag.x
                    cy += drag.y
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 4.dp.toPx()
            drawCircle(
                color = Color(0xFF0F766E).copy(alpha = 0.08f),
                radius = r,
                center = center,
            )
            drawCircle(
                color = Color(0xFF0F766E),
                radius = r,
                center = center,
                style = Stroke(width = 3f),
            )
            drawLine(Color(0xFF0F766E), center, Offset(center.x + r, center.y), 2.5f)
            drawCircle(Color(0xFFDC2626), 6.dp.toPx(), center)
            drawStampText("r=${(radius / 25f).toInt()}cm", center.x + r * 0.45f, center.y - 10f, Color(0xFF0F766E), 22f, bold = true, center = true)
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xEE0F172A),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                IconButton(onClick = { radius = (radius - 20f).coerceAtLeast(60f) }) {
                    Text("-", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                IconButton(onClick = { radius = (radius + 20f).coerceAtMost(240f) }) {
                    Text("+", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                IconButton(onClick = { onStampCircle(Offset(cx + 120f, cy + 120f), radius) }) {
                    Text("Draw", color = Color(0xFF4FD1C5), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close compass", tint = Color(0xFFF87171), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun SetSquareOverlay(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var posX by remember { mutableFloatStateOf(190f) }
    var posY by remember { mutableFloatStateOf(240f) }
    var rot by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .rotate(rot)
            .size(210.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    posX += drag.x
                    posY += drag.y
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outer = Path().apply {
                moveTo(8f, 8f)
                lineTo(8f, size.height - 8f)
                lineTo(size.width - 8f, size.height - 8f)
                close()
            }
            val inner = Path().apply {
                moveTo(42f, 86f)
                lineTo(42f, size.height - 42f)
                lineTo(size.width - 86f, size.height - 42f)
                close()
            }
            drawPath(outer, Color(0xDDE0F2FE))
            drawPath(inner, Color(0x00FFFFFF))
            drawPath(outer, Color(0xFF0284C7), style = Stroke(3f))
            drawPath(inner, Color(0xFF0284C7).copy(alpha = 0.65f), style = Stroke(2f))
            drawStampText("90°", 28f, size.height - 18f, Color(0xFF0C4A6E), 18f, bold = true)
            drawStampText("45°", 18f, 44f, Color(0xFF0C4A6E), 18f, bold = true)
            drawStampText("45°", size.width - 68f, size.height - 18f, Color(0xFF0C4A6E), 18f, bold = true)
        }
        Row(modifier = Modifier.align(Alignment.BottomStart).padding(2.dp)) {
            IconButton(onClick = { rot = (rot + 45f) % 360f }) {
                Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate set square", tint = Color(0xFF0284C7), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close set square", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun SpotlightOverlay(
    initialX: Float = 380f,
    initialY: Float = 320f,
    onMove: (Float, Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var spotX by remember(initialX) { mutableFloatStateOf(initialX) }
    var spotY by remember(initialY) { mutableFloatStateOf(initialY) }
    var spotRadius by remember { mutableFloatStateOf(155f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    spotX = (spotX + drag.x).coerceIn(40f, size.width - 40f)
                    spotY = (spotY + drag.y).coerceIn(40f, size.height - 40f)
                    onMove(spotX, spotY)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cutout = Path().apply {
                addOval(Rect(spotX - spotRadius, spotY - spotRadius, spotX + spotRadius, spotY + spotRadius))
            }
            clipPath(cutout, clipOp = ClipOp.Difference) {
                drawRect(Color.Black.copy(alpha = 0.72f))
            }
            drawCircle(Color(0xFFFBBF24), radius = spotRadius, center = Offset(spotX, spotY), style = Stroke(3.5f))
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            tonalElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp)) {
                Text("Spotlight", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 6.dp))
                IconButton(onClick = { spotRadius = (spotRadius - 30f).coerceAtLeast(80f) }) {
                    Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { spotRadius = (spotRadius + 30f).coerceAtMost(320f) }) {
                    Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close spotlight", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/**
 * Classic interactive smart board pull-down Screen Curtain / Reveal Shade.
 * Teachers drag the bottom bar up/down to reveal notes or answers line by line.
 */
@Composable
fun ScreenCurtainOverlay(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxH = with(density) { maxHeight.toPx() }.coerceAtLeast(300f)
        var curtainBottomPx by remember { mutableFloatStateOf((maxH * 0.45f).coerceIn(160f, maxH)) }
        val curtainHeightDp = with(density) { curtainBottomPx.coerceIn(72f, maxH).toDp() }

        // Opaque dark cover shade from top down to curtainBottomPx
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(curtainHeightDp)
                .background(Color(0xF5111827)),
        ) {
            Surface(
                shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
                color = Color(0xFF0B63CE),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .pointerInput(maxH) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            curtainBottomPx = (curtainBottomPx + drag.y).coerceIn(72f, maxH)
                        }
                    },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 16.dp),
                ) {
                    Text(
                        text = "≡  Drag Curtain Shade to Reveal  ≡",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close curtain shade", tint = Color.White)
                    }
                }
            }
        }
    }
}

