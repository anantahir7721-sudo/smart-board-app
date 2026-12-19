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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
    state: RulerInstrumentState = remember { RulerInstrumentState() },
) {
    Box(
        modifier = modifier
            .offset { IntOffset(state.posX.roundToInt(), state.posY.roundToInt()) }
            .rotate(state.angleDeg)
            .size(width = 360.dp, height = 74.dp)
            .onSizeChanged {
                state.widthPx = it.width.toFloat()
                state.heightPx = it.height.toFloat()
            }
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xE8F8FAFC))
            .border(1.5.dp, Color(0xFF0B63CE).copy(alpha = 0.78f), RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val rad = Math.toRadians(state.angleDeg.toDouble())
                    val dx = (dragAmount.x * cos(rad) - dragAmount.y * sin(rad)).toFloat()
                    val dy = (dragAmount.x * sin(rad) + dragAmount.y * cos(rad)).toFloat()
                    state.posX += dx
                    state.posY += dy
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val totalCm = 15
            val stepPx = size.width / totalCm
            // Magnetic 0-mark highlight dot
            drawCircle(Color(0xFF0F766E).copy(alpha = 0.24f), radius = 14.dp.toPx(), center = Offset(4f, 0f))
            for (i in 0..(totalCm * 5)) {
                val x = i * (stepPx / 5f)
                val isCm = i % 5 == 0
                val tickH = if (isCm) 22.dp.toPx() else 11.dp.toPx()
                drawLine(
                    color = when {
                        i == 0 -> Color(0xFF0F766E)
                        isCm -> Color(0xFF0F172A)
                        else -> Color(0xFF475569)
                    },
                    start = Offset(x, 0f),
                    end = Offset(x, tickH),
                    strokeWidth = if (i == 0) 4f else if (isCm) 2f else 1.1f,
                )
                if (isCm && i < totalCm * 5) {
                    drawStampText(
                        "${i / 5}",
                        if (i == 0) 10.dp.toPx() else x,
                        35.dp.toPx(),
                        if (i == 0) Color(0xFF0F766E) else Color(0xFF0F172A),
                        22f,
                        bold = true,
                        center = true,
                    )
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
                text = "${state.angleDeg.roundToInt()}°  •  Snap ON",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0B63CE),
                modifier = Modifier.padding(start = 6.dp, end = 4.dp),
            )
            IconButton(
                onClick = { state.angleDeg = (state.angleDeg + 15f) % 360f },
            ) {
                Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate ruler", tint = Color(0xFF0B63CE), modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    val zero = InstrumentSnapping.rulerZeroPoint(state, topEdge = true)
                    val rad = Math.toRadians(state.angleDeg.toDouble())
                    val len = state.widthPx.coerceAtLeast(320f)
                    val end = Offset(zero.x + (len * cos(rad)).toFloat(), zero.y + (len * sin(rad)).toFloat())
                    onDrawRuledLine(zero, end)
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
    state: ProtractorInstrumentState = remember { ProtractorInstrumentState() },
    onDrawAngleRay: ((start: Offset, end: Offset, angleDeg: Float) -> Unit)? = null,
) {
    val bottomPadPx = with(LocalDensity.current) { 16.dp.toPx() }
    state.bottomPaddingPx = bottomPadPx

    Box(
        modifier = modifier
            .offset { IntOffset(state.posX.roundToInt(), state.posY.roundToInt()) }
            .size(width = 300.dp, height = 165.dp)
            .onSizeChanged {
                state.widthPx = it.width.toFloat()
                state.heightPx = it.height.toFloat()
            }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    state.posX += drag.x
                    state.posY += drag.y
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
            val mRad = Math.toRadians(180.0 + state.rayAngleDeg)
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
                    text = "∠ ${state.rayAngleDeg.roundToInt()}°",
                    fontFamily = JetBrainsMonoFamily,
                    color = Color(0xFFFBBF24),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = { state.rayAngleDeg = (state.rayAngleDeg + 15f) % 181f }) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = "Step angle", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                if (onDrawAngleRay != null) {
                    IconButton(onClick = {
                        val r = state.widthPx * 0.48f
                        val c = Offset(state.posX + state.widthPx / 2f, state.posY + state.heightPx - state.bottomPaddingPx)
                        val mRad = Math.toRadians(180.0 + state.rayAngleDeg)
                        val end = Offset(c.x + (r * cos(mRad)).toFloat(), c.y + (r * sin(mRad)).toFloat())
                        onDrawAngleRay(c, end, state.rayAngleDeg)
                    }) {
                        Icon(Icons.Rounded.Straighten, contentDescription = "Draw angle ray", tint = Color(0xFF4FD1C5), modifier = Modifier.size(18.dp))
                    }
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
    state: CompassInstrumentState = remember { CompassInstrumentState() },
) {
    val sizeDp = ((state.radiusPx * 2f) / 2.2f).coerceIn(140f, 340f).dp
    val halfPx = with(LocalDensity.current) { (sizeDp / 2f).toPx() }

    Box(
        modifier = modifier
            .offset { IntOffset((state.centerX - halfPx).roundToInt(), (state.centerY - halfPx).roundToInt()) }
            .size(sizeDp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    state.centerX += drag.x
                    state.centerY += drag.y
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
            drawStampText("r=${String.format(java.util.Locale.US, "%.1f", r / 25f)}cm", center.x + r * 0.45f, center.y - 10f, Color(0xFF0F766E), 22f, bold = true, center = true)
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xEE0F172A),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                IconButton(onClick = { state.radiusPx = (state.radiusPx - 20f).coerceAtLeast(60f) }) {
                    Text("-", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                IconButton(onClick = { state.radiusPx = (state.radiusPx + 20f).coerceAtMost(280f) }) {
                    Text("+", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                IconButton(onClick = { onStampCircle(Offset(state.centerX, state.centerY), halfPx - 4f) }) {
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
    state: SetSquareInstrumentState = remember { SetSquareInstrumentState() },
) {
    Box(
        modifier = modifier
            .offset { IntOffset(state.posX.roundToInt(), state.posY.roundToInt()) }
            .rotate(state.angleDeg)
            .size(210.dp)
            .onSizeChanged { state.sizePx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    val rad = Math.toRadians(state.angleDeg.toDouble())
                    state.posX += (drag.x * cos(rad) - drag.y * sin(rad)).toFloat()
                    state.posY += (drag.x * sin(rad) + drag.y * cos(rad)).toFloat()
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
            IconButton(onClick = { state.angleDeg = (state.angleDeg + 45f) % 360f }) {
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
                    val maxX = (size.width - 40f).coerceAtLeast(40f)
                    val maxY = (size.height - 40f).coerceAtLeast(40f)
                    spotX = (spotX + drag.x).coerceIn(40f, maxX)
                    spotY = (spotY + drag.y).coerceIn(40f, maxY)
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

