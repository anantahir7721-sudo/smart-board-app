package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.rounded.Science
import com.example.data.BoardBackground
import com.example.data.GridPattern
import com.example.data.MeasureUnit
import com.example.data.ShapeKind
import com.example.data.TextbookDiagram
import com.example.data.TextbookDiagramCatalog
import com.example.math.EquationFormatter
import com.example.ui.theme.InkPresetColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StickyNoteColors
import com.example.viewmodel.TimerState
import kotlin.random.Random

@Composable
fun ColorStrokeDialog(
    selectedColor: Long,
    strokeWidth: Float,
    onColorSelected: (Long) -> Unit,
    onStrokeWidthChanged: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ink & Brush Size") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(104.dp),
                ) {
                    items(InkPresetColors) { hex ->
                        val active = hex == selectedColor
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (active) 3.dp else 1.5.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                )
                                .clickable { onColorSelected(hex) },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Stroke Width", style = MaterialTheme.typography.titleSmall)
                    Text("${strokeWidth.toInt()} px", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelLarge)
                }
                Slider(
                    value = strokeWidth,
                    onValueChange = onStrokeWidthChanged,
                    valueRange = 2f..34f,
                )
                // Live stroke preview dot/bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(strokeWidth.dp.coerceIn(2.dp, 30.dp))
                            .clip(CircleShape)
                            .background(Color(selectedColor)),
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        },
    )
}

@Composable
fun ShapePickerDialog(
    selectedKind: ShapeKind,
    selectedUnit: MeasureUnit,
    showDimensions: Boolean,
    filled: Boolean,
    onSelectKind: (ShapeKind) -> Unit,
    onSelectUnit: (MeasureUnit) -> Unit,
    onToggleDimensions: () -> Unit,
    onToggleFilled: () -> Unit,
    onDismiss: () -> Unit,
) {
    var tabIndex by remember { mutableIntStateOf(if (selectedKind.is3D) 1 else 0) }
    val filteredShapes = remember(tabIndex) {
        if (tabIndex == 1) ShapeKind.entries.filter { it.is3D }
        else ShapeKind.entries.filter { !it.is3D }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Shapes & 3D Geometry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryTabRow(selectedTabIndex = tabIndex) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        text = { Text("2D Plane") },
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text("3D Solids") },
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(212.dp),
                ) {
                    items(filteredShapes) { kind ->
                        val active = kind == selectedKind
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { onSelectKind(kind); onDismiss() },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = kind.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Text("Measurement Unit", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MeasureUnit.entries.forEach { u ->
                        FilterChip(
                            selected = u == selectedUnit,
                            onClick = { onSelectUnit(u) },
                            label = { Text(u.symbol, fontFamily = JetBrainsMonoFamily) },
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (tabIndex == 1) "3D sizes always auto-label" else "Auto-show measurements",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = showDimensions || tabIndex == 1,
                        onCheckedChange = { onToggleDimensions() },
                        enabled = tabIndex == 0,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Soft translucent fill", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = filled, onCheckedChange = { onToggleFilled() })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
fun BoardBackgroundDialog(
    currentBg: BoardBackground,
    currentPattern: GridPattern,
    onSelectBg: (BoardBackground) -> Unit,
    onSelectPattern: (GridPattern) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Canvas Surface & Grid") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Board Surface", style = MaterialTheme.typography.titleSmall)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(140.dp),
                ) {
                    items(BoardBackground.entries) { bg ->
                        val active = bg == currentBg
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelectBg(bg) }
                                .padding(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(bg.colorLong)),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(bg.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
                Text("Overlay Pattern", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GridPattern.entries.forEach { gp ->
                        FilterChip(
                            selected = gp == currentPattern,
                            onClick = { onSelectPattern(gp) },
                            label = { Text(gp.label) },
                        )
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
fun StickyNoteEditorDialog(
    initialText: String = "",
    onCreate: (String, Long) -> Unit,
    onImportDiagram: (TextbookDiagram) -> Unit = {},
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }
    var color by remember { mutableStateOf(StickyNoteColors.first()) }
    val matchingDiagrams = remember(text) { TextbookDiagramCatalog.suggestForText(text, limit = 2) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Sticky Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Note text") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (matchingDiagrams.isNotEmpty()) {
                    Text(
                        "Matching Textbook Diagrams",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        matchingDiagrams.forEach { d ->
                            FilterChip(
                                selected = false,
                                onClick = { onImportDiagram(d) },
                                label = { Text("+ ${d.titleEn}", fontSize = 11.sp, maxLines = 1) },
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StickyNoteColors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    if (c == color) 3.dp else 1.dp,
                                    if (c == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    CircleShape,
                                )
                                .clickable { color = c },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(text, color); onDismiss() }) { Text("Place Note") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun TextInputDialog(
    onAddText: (String, Float) -> Unit,
    onImportDiagram: (TextbookDiagram) -> Unit = {},
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var sizePx by remember { mutableStateOf(34f) }
    var autoFormatEq by remember { mutableStateOf(true) }
    val isEq = remember(text) { EquationFormatter.looksLikeEquation(text) }
    val matchingDiagrams = remember(text) { TextbookDiagramCatalog.suggestForText(text, limit = 3) }
    val formattedPreview = remember(text, autoFormatEq) {
        if (autoFormatEq) EquationFormatter.format(text, onlyIfEquation = true) else text
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Text / Equation") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Text or math/science equation") },
                    placeholder = { Text("e.g. x^2 + 2x + 1 = 0 or 2H2 + O2 -> 2H2O") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Quick math & science symbols row
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    EquationFormatter.quickSymbols.forEach { sym ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .height(40.dp)
                                .clickable { text += sym },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(sym, fontFamily = JetBrainsMonoFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Sample equation chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EquationFormatter.sampleEquations.forEach { sample ->
                        FilterChip(
                            selected = text == sample,
                            onClick = { text = sample },
                            label = { Text(EquationFormatter.format(sample), fontSize = 11.sp) },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Auto-format equations", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoFormatEq, onCheckedChange = { autoFormatEq = it })
                }

                if (autoFormatEq && isEq && text.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                "Equation Recognized",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                            )
                            Text(
                                formattedPreview,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                if (matchingDiagrams.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                "Textbook Diagram Found (Offline)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                matchingDiagrams.forEach { d ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onImportDiagram(d)
                                            onDismiss()
                                        },
                                        label = { Text("+ ${d.titleEn} (${d.titleGu})", fontSize = 11.sp, maxLines = 1) },
                                    )
                                }
                            }
                        }
                    }
                }

                Text("Size: ${sizePx.toInt()} px", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelLarge)
                Slider(value = sizePx, onValueChange = { sizePx = it }, valueRange = 20f..64f)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val out = if (autoFormatEq) EquationFormatter.format(text, onlyIfEquation = true) else text
                    if (out.isNotBlank()) onAddText(out, sizePx)
                    onDismiss()
                }
            ) { Text("Place") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun ClassroomToolsDialog(
    timer: TimerState,
    spotlightEnabled: Boolean,
    curtainEnabled: Boolean,
    magnifierEnabled: Boolean,
    scoreboardEnabled: Boolean,
    floatingTimerEnabled: Boolean,
    palmEraseEnabled: Boolean,
    splitBoardEnabled: Boolean,
    onSetTimerPreset: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onToggleSpotlight: () -> Unit,
    onToggleCurtain: () -> Unit,
    onToggleMagnifier: () -> Unit,
    onToggleScoreboard: () -> Unit,
    onToggleFloatingTimer: () -> Unit,
    onTogglePalmErase: () -> Unit,
    onToggleSplitBoard: () -> Unit,
    onOpenDice3D: () -> Unit,
    onOpenNameSpinner: () -> Unit,
    onOpenScience3D: () -> Unit,
    onDismiss: () -> Unit,
) {
    var quickResult by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Classroom Widgets", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close classroom tools")
                    }
                }

                // Timer Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            val mins = timer.secondsRemaining / 60
                            val secs = timer.secondsRemaining % 60
                            Text(
                                text = String.format(java.util.Locale.US, "%02d:%02d", mins, secs),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onToggleTimer) {
                                Icon(
                                    if (timer.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (timer.running) "Pause" else "Start",
                                )
                            }
                            IconButton(onClick = { onSetTimerPreset(timer.totalSeconds) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(60 to "1m", 180 to "3m", 300 to "5m", 600 to "10m").forEach { (sec, lbl) ->
                                FilterChip(
                                    selected = timer.totalSeconds == sec,
                                    onClick = { onSetTimerPreset(sec) },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                    }
                }

                // Focus & Reveal Overlays (Spotlight, Curtain, Magnifier)
                Text("Focus & Reveal", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Presentation Spotlight", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = spotlightEnabled, onCheckedChange = { onToggleSpotlight(); onDismiss() })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Screen Curtain / Reveal Shade", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = curtainEnabled, onCheckedChange = { onToggleCurtain(); onDismiss() })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Magnifier Lens (Zoom Text)", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = magnifierEnabled, onCheckedChange = { onToggleMagnifier(); onDismiss() })
                }

                // Floating Classroom Widgets
                Text("Board Widgets", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Floating Timer & Stopwatch", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = floatingTimerEnabled, onCheckedChange = { onToggleFloatingTimer(); onDismiss() })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Team Scoreboard Overlay", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = scoreboardEnabled, onCheckedChange = { onToggleScoreboard(); onDismiss() })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Split Board (2-Student Mode)", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = splitBoardEnabled, onCheckedChange = { onToggleSplitBoard() })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Palm Erase Gesture", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = palmEraseEnabled, onCheckedChange = { onTogglePalmErase() })
                }

                // Interactive Activities
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { onDismiss(); onOpenDice3D() },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("3D Dice")
                    }
                    Button(
                        onClick = { onDismiss(); onOpenNameSpinner() },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Spinner")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { onDismiss(); onOpenScience3D() },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("3D Science")
                    }
                    OutlinedButton(
                        onClick = { quickResult = "Coin: ${if (Random.nextBoolean()) "Heads" else "Tails"}" },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Flip Coin")
                    }
                }
                quickResult?.let {
                    Text(it, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}
