package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class Science3DModelKind(val label: String, val subtitle: String, val formula: String) {
    ATOM("Atom (Bohr)", "Nucleus + 3 orbital shells", "Protons • Neutrons • e⁻"),
    DNA("DNA Helix", "Double-helix base pairs", "A-T  •  G-C  •  Sugar-PO₄"),
    H2O("Water (H₂O)", "Bent polar molecule", "∠ H-O-H = 104.5°"),
    CH4("Methane (CH₄)", "Tetrahedral carbon", "∠ H-C-H = 109.5°"),
    SOLAR("Solar System", "Sun + 6 orbiting planets", "Kepler elliptical orbits"),
    LATTICE("NaCl Crystal", "3D ionic cubic lattice", "Na⁺ (blue) • Cl⁻ (green)"),
}

private data class Vec3(val x: Float, val y: Float, val z: Float)
private data class Projected(val x: Float, val y: Float, val z: Float, val scale: Float)

private fun project3D(v: Vec3, yaw: Float, pitch: Float, cx: Float, cy: Float, radius: Float): Projected {
    val cyaw = cos(yaw); val syaw = sin(yaw)
    val x1 = v.x * cyaw + v.z * syaw
    val z1 = -v.x * syaw + v.z * cyaw
    val cp = cos(pitch); val sp = sin(pitch)
    val y2 = v.y * cp - z1 * sp
    val z2 = v.y * sp + z1 * cp
    val perspective = 3.2f / (3.2f - z2)
    return Projected(
        x = cx + x1 * radius * perspective,
        y = cy + y2 * radius * perspective,
        z = z2,
        scale = perspective,
    )
}

/**
 * Interactive rotatable 3D Science Models dialog using lightweight pure-Canvas 3D projection.
 * Smooth 60 FPS even on old low-RAM interactive panels without OpenGL/WebView memory cost.
 */
@Composable
fun Science3DModelsDialog(
    onStampInfo: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var model by remember { mutableStateOf(Science3DModelKind.DNA) }
    var yaw by remember { mutableFloatStateOf(0.6f) }
    var pitch by remember { mutableFloatStateOf(0.35f) }
    var autoSpin by remember { mutableStateOf(true) }

    LaunchedEffect(autoSpin) {
        while (autoSpin) {
            yaw += 0.028f
            delay(30L)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .height(540.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("3D Science Models", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Drag the model to rotate in 3D",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { autoSpin = !autoSpin }) {
                        Icon(
                            if (autoSpin) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (autoSpin) "Pause spin" else "Auto spin",
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close 3D models")
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Science3DModelKind.entries.forEach { k ->
                        FilterChip(
                            selected = model == k,
                            onClick = { model = k },
                            label = { Text(k.label) },
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0F172A),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                autoSpin = false
                                yaw += drag.x * 0.012f
                                pitch = (pitch + drag.y * 0.01f).coerceIn(-1.35f, 1.35f)
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val rad = size.minDimension * 0.34f
                        when (model) {
                            Science3DModelKind.ATOM -> drawAtom3D(yaw, pitch, cx, cy, rad)
                            Science3DModelKind.DNA -> drawDnaHelix3D(yaw, pitch, cx, cy, rad)
                            Science3DModelKind.H2O -> drawWater3D(yaw, pitch, cx, cy, rad)
                            Science3DModelKind.CH4 -> drawMethane3D(yaw, pitch, cx, cy, rad)
                            Science3DModelKind.SOLAR -> drawSolar3D(yaw, pitch, cx, cy, rad)
                            Science3DModelKind.LATTICE -> drawLattice3D(yaw, pitch, cx, cy, rad)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(model.subtitle, style = MaterialTheme.typography.titleSmall)
                        Text(
                            model.formula,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Button(
                        onClick = {
                            onStampInfo("${model.label}\n${model.subtitle}\n${model.formula}")
                            onDismiss()
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Spacer(Modifier.width(2.dp))
                        Text("Add Card")
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAtom3D(yaw: Float, pitch: Float, cx: Float, cy: Float, rad: Float) {
    // Glowing nucleus cluster
    drawCircle(Color(0xFFEF4444).copy(alpha = 0.25f), rad * 0.28f, Offset(cx, cy))
    listOf(
        Vec3(-0.08f, -0.05f, 0.04f) to Color(0xFFEF4444),
        Vec3(0.08f, 0.05f, -0.03f) to Color(0xFF94A3B8),
        Vec3(0f, -0.08f, -0.06f) to Color(0xFFEF4444),
        Vec3(-0.03f, 0.09f, 0.06f) to Color(0xFF94A3B8),
    ).forEach { (v, col) ->
        val p = project3D(v, yaw, pitch, cx, cy, rad)
        drawCircle(col, 14f * p.scale, Offset(p.x, p.y))
    }
    // 3 tilted orbital rings
    val tilts = listOf(0.0, PI / 3.0, -PI / 3.0)
    tilts.forEachIndexed { idx, tilt ->
        var prev: Projected? = null
        for (i in 0..48) {
            val a = i / 48.0 * 2.0 * PI
            val rx = cos(a).toFloat()
            val rz = sin(a).toFloat()
            val v = Vec3(rx, (rz * sin(tilt)).toFloat() * 0.65f, (rz * cos(tilt)).toFloat())
            val p = project3D(v, yaw, pitch, cx, cy, rad)
            prev?.let { drawLine(Color(0xFF38BDF8).copy(alpha = 0.55f), Offset(it.x, it.y), Offset(p.x, p.y), 2.5f) }
            prev = p
        }
        val ea = yaw * 2.2 + idx * 2.1
        val erx = cos(ea).toFloat()
        val erz = sin(ea).toFloat()
        val ep = project3D(Vec3(erx, (erz * sin(tilt)).toFloat() * 0.65f, (erz * cos(tilt)).toFloat()), yaw, pitch, cx, cy, rad)
        drawCircle(Color(0xFF38BDF8), 11f * ep.scale, Offset(ep.x, ep.y))
        drawCircle(Color.White, 4f * ep.scale, Offset(ep.x - 2f, ep.y - 2f))
    }
}

private fun DrawScope.drawDnaHelix3D(yaw: Float, pitch: Float, cx: Float, cy: Float, rad: Float) {
    val steps = 22
    val strandA = mutableListOf<Projected>()
    val strandB = mutableListOf<Projected>()
    for (i in 0..steps) {
        val t = (i.toFloat() / steps) * 2f - 1f
        val angle = i * 0.52f
        val a = project3D(Vec3(cos(angle) * 0.55f, t * 1.15f, sin(angle) * 0.55f), yaw, pitch, cx, cy, rad)
        val b = project3D(Vec3(cos(angle + PI.toFloat()) * 0.55f, t * 1.15f, sin(angle + PI.toFloat()) * 0.55f), yaw, pitch, cx, cy, rad)
        strandA.add(a)
        strandB.add(b)
    }
    // Base pair rungs
    for (i in 1 until steps) {
        val col = if (i % 2 == 0) Color(0xFFFBBF24) else Color(0xFF34D399)
        drawLine(col.copy(alpha = 0.85f), Offset(strandA[i].x, strandA[i].y), Offset(strandB[i].x, strandB[i].y), 4f)
    }
    for (i in 0 until steps) {
        drawLine(Color(0xFF38BDF8), Offset(strandA[i].x, strandA[i].y), Offset(strandA[i + 1].x, strandA[i + 1].y), 5.5f)
        drawLine(Color(0xFFF472B6), Offset(strandB[i].x, strandB[i].y), Offset(strandB[i + 1].x, strandB[i + 1].y), 5.5f)
    }
    strandA.forEach { drawCircle(Color(0xFF7DD3FC), 6.5f * it.scale, Offset(it.x, it.y)) }
    strandB.forEach { drawCircle(Color(0xFFF9A8D4), 6.5f * it.scale, Offset(it.x, it.y)) }
}

private fun DrawScope.drawWater3D(yaw: Float, pitch: Float, cx: Float, cy: Float, rad: Float) {
    val halfAngle = Math.toRadians(104.5 / 2.0)
    val o = project3D(Vec3(0f, -0.15f, 0f), yaw, pitch, cx, cy, rad)
    val h1 = project3D(Vec3((-sin(halfAngle) * 0.9f).toFloat(), (cos(halfAngle) * 0.9f - 0.15f).toFloat(), 0f), yaw, pitch, cx, cy, rad)
    val h2 = project3D(Vec3((sin(halfAngle) * 0.9f).toFloat(), (cos(halfAngle) * 0.9f - 0.15f).toFloat(), 0f), yaw, pitch, cx, cy, rad)

    drawLine(Color(0xFFE2E8F0), Offset(o.x, o.y), Offset(h1.x, h1.y), 14f)
    drawLine(Color(0xFFE2E8F0), Offset(o.x, o.y), Offset(h2.x, h2.y), 14f)

    val nodes = listOf(Triple(o, Color(0xFFEF4444), 46f), Triple(h1, Color(0xFFE2E8F0), 28f), Triple(h2, Color(0xFFE2E8F0), 28f))
        .sortedBy { it.first.z }
    nodes.forEach { (p, col, r) ->
        drawCircle(col, r * p.scale, Offset(p.x, p.y))
        drawCircle(Color.White.copy(alpha = 0.45f), r * 0.25f * p.scale, Offset(p.x - r * 0.25f, p.y - r * 0.25f))
    }
    drawStampText("O", o.x, o.y + 8f, Color.White, 28f, bold = true, center = true)
    drawStampText("H", h1.x, h1.y + 7f, Color(0xFF0F172A), 20f, bold = true, center = true)
    drawStampText("H", h2.x, h2.y + 7f, Color(0xFF0F172A), 20f, bold = true, center = true)
}

private fun DrawScope.drawMethane3D(yaw: Float, pitch: Float, cx: Float, cy: Float, rad: Float) {
    val c = project3D(Vec3(0f, 0f, 0f), yaw, pitch, cx, cy, rad)
    val corners = listOf(
        Vec3(0.6f, 0.6f, 0.6f),
        Vec3(0.6f, -0.6f, -0.6f),
        Vec3(-0.6f, 0.6f, -0.6f),
        Vec3(-0.6f, -0.6f, 0.6f),
    ).map { project3D(it, yaw, pitch, cx, cy, rad) }

    corners.forEach { h -> drawLine(Color(0xFF94A3B8), Offset(c.x, c.y), Offset(h.x, h.y), 10f) }
    val all = (corners.map { Triple(it, Color(0xFFE2E8F0), 22f) } + Triple(c, Color(0xFF475569), 34f))
        .sortedBy { it.first.z }
    all.forEach { (p, col, r) ->
        drawCircle(col, r * p.scale, Offset(p.x, p.y))
        drawCircle(Color.White.copy(alpha = 0.3f), r * 0.25f * p.scale, Offset(p.x - r * 0.25f, p.y - r * 0.25f))
    }
}

private fun DrawScope.drawSolar3D(yaw: Float, pitch: Float, cx: Float, cy: Float, rad: Float) {
    val sun = project3D(Vec3(0f, 0f, 0f), yaw, pitch, cx, cy, rad)
    drawCircle(Color(0xFFFBBF24).copy(alpha = 0.25f), 46f, Offset(sun.x, sun.y))
    drawCircle(Color(0xFFF59E0B), 28f, Offset(sun.x, sun.y))

    val planets = listOf(
        Triple(0.35f, 1.8f, Color(0xFF94A3B8) to 6f),
        Triple(0.50f, 1.4f, Color(0xFFFDBA74) to 8f),
        Triple(0.68f, 1.0f, Color(0xFF38BDF8) to 9f),
        Triple(0.84f, 0.8f, Color(0xFFEF4444) to 7f),
        Triple(1.04f, 0.55f, Color(0xFFFDE047) to 15f),
        Triple(1.24f, 0.42f, Color(0xFFD6B88C) to 12f),
    )
    planets.forEachIndexed { idx, (dist, speed, style) ->
        var prev: Projected? = null
        for (i in 0..48) {
            val a = i / 48.0 * 2.0 * PI
            val p = project3D(Vec3((cos(a) * dist).toFloat(), 0f, (sin(a) * dist).toFloat()), yaw, pitch, cx, cy, rad)
            prev?.let { drawLine(Color.White.copy(alpha = 0.18f), Offset(it.x, it.y), Offset(p.x, p.y), 1.5f) }
            prev = p
        }
        val pa = yaw * speed + idx * 1.1f
        val p = project3D(Vec3(cos(pa) * dist, 0f, sin(pa) * dist), yaw, pitch, cx, cy, rad)
        drawCircle(style.first, style.second * p.scale, Offset(p.x, p.y))
        if (idx == 5) {
            drawOval(
                color = Color(0xFFFDE68A).copy(alpha = 0.65f),
                topLeft = Offset(p.x - 22f * p.scale, p.y - 6f * p.scale),
                size = androidx.compose.ui.geometry.Size(44f * p.scale, 12f * p.scale),
                style = Stroke(width = 2.5f),
            )
        }
    }
}

private fun DrawScope.drawLattice3D(yaw: Float, pitch: Float, cx: Float, cy: Float, rad: Float) {
    val coords = listOf(-0.65f, 0f, 0.65f)
    val pts = mutableListOf<Triple<Int, Int, Int>>()
    for (ix in 0..2) for (iy in 0..2) for (iz in 0..2) pts.add(Triple(ix, iy, iz))

    fun pOf(ix: Int, iy: Int, iz: Int) = project3D(Vec3(coords[ix], coords[iy], coords[iz]), yaw, pitch, cx, cy, rad)

    // Bonds
    pts.forEach { (ix, iy, iz) ->
        val p0 = pOf(ix, iy, iz)
        if (ix < 2) { val p1 = pOf(ix + 1, iy, iz); drawLine(Color.White.copy(alpha = 0.28f), Offset(p0.x, p0.y), Offset(p1.x, p1.y), 2f) }
        if (iy < 2) { val p1 = pOf(ix, iy + 1, iz); drawLine(Color.White.copy(alpha = 0.28f), Offset(p0.x, p0.y), Offset(p1.x, p1.y), 2f) }
        if (iz < 2) { val p1 = pOf(ix, iy, iz + 1); drawLine(Color.White.copy(alpha = 0.28f), Offset(p0.x, p0.y), Offset(p1.x, p1.y), 2f) }
    }
    // Depth-sorted alternating Na+ / Cl- ions
    pts.map { (ix, iy, iz) ->
        val p = pOf(ix, iy, iz)
        val isNa = (ix + iy + iz) % 2 == 0
        Triple(p, if (isNa) Color(0xFF38BDF8) else Color(0xFF4ADE80), if (isNa) 12f else 17f)
    }.sortedBy { it.first.z }.forEach { (p, col, r) ->
        drawCircle(col, r * p.scale, Offset(p.x, p.y))
        drawCircle(Color.White.copy(alpha = 0.35f), r * 0.25f * p.scale, Offset(p.x - r * 0.25f, p.y - r * 0.25f))
    }
}
