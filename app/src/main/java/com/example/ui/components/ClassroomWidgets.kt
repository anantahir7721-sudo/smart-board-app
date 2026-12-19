package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.canvas.drawStampText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.TimerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Floating draggable Scoreboard widget for classroom quizzes & team games (up to 4 teams).
 */
@Composable
fun ScoreboardOverlay(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var posX by remember { mutableFloatStateOf(40f) }
    var posY by remember { mutableFloatStateOf(160f) }
    val teamColors = listOf(Color(0xFF0B63CE), Color(0xFFDC2626), Color(0xFF059669), Color(0xFFD97706))
    val teamNames = remember { mutableStateListOf("Team A", "Team B") }
    val scores = remember { mutableStateListOf(0, 0) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 8.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(276.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    posX += drag.x
                    posY += drag.y
                }
            },
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.DragIndicator, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Scoreboard", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (teamNames.size < 4) {
                    IconButton(onClick = {
                        teamNames.add("Team ${('A' + teamNames.size)}")
                        scores.add(0)
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add team", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = { for (i in scores.indices) scores[i] = 0 }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset scores", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close scoreboard", modifier = Modifier.size(18.dp))
                }
            }
            teamNames.forEachIndexed { idx, name ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = teamColors[idx % teamColors.size].copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(teamColors[idx % teamColors.size], CircleShape),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { scores[idx] = (scores[idx] - 1).coerceAtLeast(0) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Subtract point", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            "${scores[idx]}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = teamColors[idx % teamColors.size],
                        )
                        IconButton(onClick = { scores[idx] += 1 }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add point", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating draggable Timer + Stopwatch classroom widget.
 */
@Composable
fun FloatingTimerStopwatchOverlay(
    timer: TimerState,
    onSetTimerPreset: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var posX by remember { mutableFloatStateOf(40f) }
    var posY by remember { mutableFloatStateOf(420f) }
    var isStopwatch by remember { mutableStateOf(false) }
    var swRunning by remember { mutableStateOf(false) }
    var swMillis by remember { mutableLongStateOf(0L) }

    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(100L)
            swMillis += 100L
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 8.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(248.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    posX += drag.x
                    posY += drag.y
                }
            },
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isStopwatch) "Stopwatch" else "Timer",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close timer", modifier = Modifier.size(18.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = !isStopwatch, onClick = { isStopwatch = false }, label = { Text("Timer") })
                FilterChip(selected = isStopwatch, onClick = { isStopwatch = true }, label = { Text("Stopwatch") })
            }
            val display = if (isStopwatch) {
                val totalSec = swMillis / 1000
                val m = totalSec / 60
                val s = totalSec % 60
                val d = (swMillis % 1000) / 100
                String.format(java.util.Locale.US, "%02d:%02d.%d", m, s, d)
            } else {
                val m = timer.secondsRemaining / 60
                val s = timer.secondsRemaining % 60
                String.format(java.util.Locale.US, "%02d:%02d", m, s)
            }
            Text(
                text = display,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = {
                    if (isStopwatch) swRunning = !swRunning else onToggleTimer()
                }) {
                    val running = if (isStopwatch) swRunning else timer.running
                    Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Start/Pause")
                }
                IconButton(onClick = {
                    if (isStopwatch) { swRunning = false; swMillis = 0L }
                    else onSetTimerPreset(timer.totalSeconds)
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset")
                }
            }
        }
    }
}

/**
 * Customizable animated 3D Isometric Dice roller dialog.
 * Supports d4, d6, d8, d12, d20, 1–3 dice, or custom comma-separated faces!
 */
@Composable
fun Dice3DDialog(
    onStampResult: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var sides by remember { mutableIntStateOf(6) }
    var diceCount by remember { mutableIntStateOf(1) }
    var customFacesText by remember { mutableStateOf("") }
    var useCustom by remember { mutableStateOf(false) }
    var rolling by remember { mutableStateOf(false) }
    val spin = remember { Animatable(0f) }
    var results by remember { mutableStateOf(listOf("6")) }

    fun rollDice() {
        if (rolling) return
        rolling = true
        scope.launch {
            val faces = customFacesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val job = launch {
                repeat(8) {
                    results = List(diceCount) {
                        if (useCustom && faces.isNotEmpty()) faces.random()
                        else "${Random.nextInt(1, sides + 1)}"
                    }
                    delay(55L)
                }
            }
            spin.snapTo(0f)
            spin.animateTo(360f, tween(480, easing = FastOutSlowInEasing))
            job.join()
            results = List(diceCount) {
                if (useCustom && faces.isNotEmpty()) faces.random()
                else "${Random.nextInt(1, sides + 1)}"
            }
            rolling = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("3D Dice Roller", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close dice")
                    }
                }

                // 3D isometric dice display
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    results.forEach { faceText ->
                        val cubeTilt = if (rolling) sin(spin.value * PI.toFloat() / 180f) * 14f else 0f
                        Canvas(modifier = Modifier.size(96.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f + cubeTilt * 0.4f
                            val r = 34.dp.toPx()
                            val dy = r * 0.48f
                            val top = Path().apply {
                                moveTo(cx, cy - r)
                                lineTo(cx + r, cy - dy)
                                lineTo(cx, cy)
                                lineTo(cx - r, cy - dy)
                                close()
                            }
                            val left = Path().apply {
                                moveTo(cx - r, cy - dy)
                                lineTo(cx, cy)
                                lineTo(cx, cy + r)
                                lineTo(cx - r, cy + dy)
                                close()
                            }
                            val right = Path().apply {
                                moveTo(cx + r, cy - dy)
                                lineTo(cx, cy)
                                lineTo(cx, cy + r)
                                lineTo(cx + r, cy + dy)
                                close()
                            }
                            drawPath(top, Color(0xFF3B82F6))
                            drawPath(left, Color(0xFF1D4ED8))
                            drawPath(right, Color(0xFF60A5FA))
                            drawPath(top, Color.White.copy(alpha = 0.7f), style = Stroke(2f))
                            drawPath(left, Color.White.copy(alpha = 0.4f), style = Stroke(2f))
                            drawPath(right, Color.White.copy(alpha = 0.4f), style = Stroke(2f))
                            drawStampText(
                                text = faceText.take(6),
                                x = cx,
                                y = cy - dy + 6f,
                                color = Color.White,
                                sizePx = if (faceText.length > 2) 18f else 28f,
                                bold = true,
                                center = true,
                            )
                        }
                    }
                }

                if (!useCustom && diceCount > 1) {
                    val sum = results.sumOf { it.toIntOrNull() ?: 0 }
                    Text(
                        "Total: $sum",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(4, 6, 8, 12, 20).forEach { s ->
                        FilterChip(
                            selected = !useCustom && sides == s,
                            onClick = { useCustom = false; sides = s },
                            label = { Text("d$s", fontFamily = JetBrainsMonoFamily) },
                        )
                    }
                    FilterChip(
                        selected = useCustom,
                        onClick = { useCustom = true },
                        label = { Text("Custom") },
                    )
                }

                if (useCustom) {
                    OutlinedTextField(
                        value = customFacesText,
                        onValueChange = { customFacesText = it },
                        label = { Text("Custom faces (comma separated)") },
                        placeholder = { Text("e.g. +, -, ×, ÷, ?, Bonus") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Count:", style = MaterialTheme.typography.labelLarge)
                    listOf(1, 2, 3).forEach { cnt ->
                        FilterChip(
                            selected = diceCount == cnt,
                            onClick = {
                                diceCount = cnt
                                results = List(cnt) { "${Random.nextInt(1, sides + 1)}" }
                            },
                            label = { Text("$cnt") },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { rollDice() },
                        enabled = !rolling,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(if (rolling) "Rolling..." else "Roll 3D Dice")
                    }
                    OutlinedButton(
                        onClick = {
                            onStampResult("Dice Roll: ${results.joinToString(", ")}")
                            onDismiss()
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Stamp")
                    }
                }
            }
        }
    }
}

/**
 * Animated Random-Name Spinner Wheel dialog for classroom participation.
 */
@Composable
fun NameSpinnerDialog(
    onPickWinner: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var namesText by remember { mutableStateOf("Aarav, Maya, Leo, Priya, Noah, Zara, Eli, Hana") }
    val names = remember(namesText) {
        namesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Student 1", "Student 2") }
    }
    val rotation = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var winner by remember { mutableStateOf<String?>(null) }

    val sliceColors = listOf(
        Color(0xFF0B63CE), Color(0xFF0F766E), Color(0xFFD97706), Color(0xFFDC2626),
        Color(0xFF7C3AED), Color(0xFF0284C7), Color(0xFF059669), Color(0xFFEA580C),
    )

    fun spinWheel() {
        if (spinning || names.isEmpty()) return
        spinning = true
        winner = null
        scope.launch {
            val extra = 1440f + Random.nextFloat() * 720f
            val target = rotation.value + extra
            rotation.animateTo(target, tween(2400, easing = FastOutSlowInEasing))
            val normalized = ((rotation.value % 360f) + 360f) % 360f
            // Top pointer is at 270°
            val pointerDeg = ((270f - normalized) % 360f + 360f) % 360f
            val sweep = 360f / names.size
            val idx = (pointerDeg / sweep).toInt().coerceIn(0, names.lastIndex)
            winner = names[idx]
            spinning = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Name Spinner Wheel", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close spinner")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(220.dp)) {
                        val r = size.minDimension / 2f - 10f
                        val sweep = 360f / names.size
                        names.forEachIndexed { idx, name ->
                            val start = rotation.value + idx * sweep
                            drawArc(
                                color = sliceColors[idx % sliceColors.size],
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset(center.x - r, center.y - r),
                                size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                            )
                            drawArc(
                                color = Color.White.copy(alpha = 0.7f),
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset(center.x - r, center.y - r),
                                size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                                style = Stroke(2f),
                            )
                            val midRad = Math.toRadians((start + sweep / 2f).toDouble())
                            val tx = center.x + (r * 0.62f * cos(midRad)).toFloat()
                            val ty = center.y + (r * 0.62f * sin(midRad)).toFloat() + 6f
                            drawStampText(name.take(8), tx, ty, Color.White, 18f, bold = true, center = true)
                        }
                        // Center hub
                        drawCircle(Color.White, 16f, center)
                        drawCircle(Color(0xFF0F172A), 8f, center)
                        // Top pointer triangle
                        val ptr = Path().apply {
                            moveTo(center.x, 20f)
                            lineTo(center.x - 14f, 0f)
                            lineTo(center.x + 14f, 0f)
                            close()
                        }
                        drawPath(ptr, Color(0xFFEF4444))
                    }
                }

                winner?.let {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Winner: $it",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = namesText,
                    onValueChange = { namesText = it },
                    label = { Text("Names (comma separated)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { spinWheel() },
                        enabled = !spinning,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(if (spinning) "Spinning..." else "Spin Wheel")
                    }
                    if (winner != null) {
                        OutlinedButton(
                            onClick = {
                                onPickWinner("Selected: $winner")
                                onDismiss()
                            },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Stamp")
                        }
                    }
                }
            }
        }
    }
}
