package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BoardPageData
import com.example.data.LaserPoint
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

/**
 * Vector-sharp Magnifier Lens overlay — zero bitmap overhead so older low-RAM smart panels
 * zoom cleanly into tiny textbook notes, formulas, shapes, and diagrams.
 */
@Composable
fun MagnifierOverlay(
    page: BoardPageData,
    panOffset: Offset,
    boardZoom: Float,
    ecoRamMode: Boolean,
    laserPoints: List<LaserPoint>,
    laserNowMs: Long,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var lensCenterX by remember { mutableFloatStateOf(420f) }
    var lensCenterY by remember { mutableFloatStateOf(380f) }
    var magFactor by remember { mutableFloatStateOf(2.5f) }
    val lensDiameterDp = 210.dp

    Box(modifier = modifier.fillMaxSize()) {
        // Vector magnifying lens layer
        Canvas(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val radiusPx = (lensDiameterDp.toPx()) / 2f
            val center = Offset(lensCenterX, lensCenterY)
            val circlePath = Path().apply {
                addOval(Rect(center.x - radiusPx, center.y - radiusPx, center.x + radiusPx, center.y + radiusPx))
            }

            // World point currently under the center of the magnifying glass
            val worldFocusX = (center.x - panOffset.x) / boardZoom
            val worldFocusY = (center.y - panOffset.y) / boardZoom
            val effectiveZoom = boardZoom * magFactor

            clipPath(circlePath) {
                drawRect(Color(page.background.colorLong))
                drawBoardBackground(
                    page.background,
                    page.gridPattern,
                    Offset(center.x - worldFocusX * effectiveZoom, center.y - worldFocusY * effectiveZoom),
                    effectiveZoom,
                )
                withTransform({
                    translate(center.x - worldFocusX * effectiveZoom, center.y - worldFocusY * effectiveZoom)
                    scale(effectiveZoom, effectiveZoom, Offset.Zero)
                }) {
                    page.stamps.forEach { drawDiagramStamp(it, page.background.isDark) }
                    page.strokes.forEach { drawVectorStroke(it, ecoMode = ecoRamMode) }
                    page.shapes.forEach { drawVectorShape(it, isDarkBg = page.background.isDark) }
                    page.texts.forEach { tx ->
                        drawStampText(
                            text = tx.text,
                            x = tx.x,
                            y = tx.y + tx.fontSize * 0.72f,
                            color = Color(tx.color),
                            sizePx = tx.fontSize * 0.92f,
                            bold = true,
                        )
                    }
                    page.stickyNotes.forEach { note ->
                        drawRoundRect(
                            color = Color(note.color),
                            topLeft = Offset(note.x, note.y),
                            size = androidx.compose.ui.geometry.Size(note.width, note.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f),
                        )
                        drawStampText(
                            text = note.text.replace('\n', ' ').take(48),
                            x = note.x + 16f,
                            y = note.y + 42f,
                            color = Color(0xFF111827),
                            sizePx = 20f,
                            bold = false,
                        )
                    }
                    drawLaserTrail(laserPoints, laserNowMs)
                }

                // Subtle lens specular & center crosshair
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = radiusPx * 0.65f,
                    center = Offset(center.x - radiusPx * 0.2f, center.y - radiusPx * 0.22f),
                )
                drawLine(
                    color = Color(0xFF0B63CE).copy(alpha = 0.35f),
                    start = Offset(center.x - 14f, center.y),
                    end = Offset(center.x + 14f, center.y),
                    strokeWidth = 2f,
                )
                drawLine(
                    color = Color(0xFF0B63CE).copy(alpha = 0.35f),
                    start = Offset(center.x, center.y - 14f),
                    end = Offset(center.x, center.y + 14f),
                    strokeWidth = 2f,
                )
            }

            // Crisp metallic rim
            drawCircle(
                color = Color(0xFF0B63CE),
                radius = radiusPx,
                center = center,
                style = Stroke(width = 7f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = radiusPx - 5f,
                center = center,
                style = Stroke(width = 2f),
            )
        }

        // Transparent draggable hit area matching the lens exactly
        val radiusPxHit = with(LocalDensity.current) { (lensDiameterDp / 2f).toPx() }
        Box(
            modifier = Modifier
                .offset { IntOffset((lensCenterX - radiusPxHit).roundToInt(), (lensCenterY - radiusPxHit).roundToInt()) }
                .size(lensDiameterDp)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        lensCenterX = (lensCenterX + drag.x).coerceAtLeast(80f)
                        lensCenterY = (lensCenterY + drag.y).coerceAtLeast(80f)
                    }
                },
        )

        // Bottom control pill for zoom level
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp)) {
                Text(
                    text = "Magnifier ${String.format(java.util.Locale.US, "%.1f×", magFactor)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                IconButton(onClick = { magFactor = (magFactor - 0.5f).coerceAtLeast(1.5f) }) {
                    Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { magFactor = (magFactor + 0.5f).coerceAtMost(4.0f) }) {
                    Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close magnifier", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
