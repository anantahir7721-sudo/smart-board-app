package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MeasureUnit
import com.example.data.ShapeElement
import com.example.data.ShapeKind
import com.example.data.StampCategory
import com.example.data.StampElement
import com.example.math.Geometry3DCalculator
import com.example.math.MathEngine
import com.example.science.ChemicalElement
import com.example.science.PeriodicTableData
import com.example.science.StampCatalog
import com.example.ui.canvas.drawVectorShape
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs

@Composable
fun MathScienceToolkitDialog(
    currentInkColor: Long,
    selectedUnit: MeasureUnit,
    onSelectUnit: (MeasureUnit) -> Unit,
    onInsertShape: (ShapeElement) -> Unit,
    onInsertStamp: (StampElement) -> Unit,
    onInsertFormulaText: (String) -> Unit,
    onToggleRuler: () -> Unit,
    onToggleProtractor: () -> Unit,
    onToggleCompass: () -> Unit,
    onToggleSetSquare: () -> Unit,
    onDismiss: () -> Unit,
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var graphExprState by remember { mutableStateOf("sin(x)") }
    val tabs = listOf("Graph", "3D", "Solve", "Calc", "Elements", "Stamps")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .height(620.dp),
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Math & Science Lab",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close toolkit")
                    }
                }

                // Quick Drafting Instrument Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InstrumentChip("Ruler") { onToggleRuler(); onDismiss() }
                    InstrumentChip("Protractor") { onToggleProtractor(); onDismiss() }
                    InstrumentChip("Compass") { onToggleCompass(); onDismiss() }
                    InstrumentChip("Set Square") { onToggleSetSquare(); onDismiss() }
                }

                PrimaryScrollableTabRow(
                    selectedTabIndex = tabIndex,
                    edgePadding = 12.dp,
                ) {
                    tabs.forEachIndexed { i, title ->
                        Tab(
                            selected = tabIndex == i,
                            onClick = { tabIndex = i },
                            text = { Text(title, maxLines = 1) },
                            icon = {
                                val icon = when (i) {
                                    0 -> Icons.Rounded.ShowChart
                                    1 -> Icons.Rounded.ViewInAr
                                    2 -> Icons.Rounded.Functions
                                    3 -> Icons.Rounded.Calculate
                                    4 -> Icons.Rounded.ViewModule
                                    else -> Icons.Rounded.Science
                                }
                                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(14.dp)) {
                    when (tabIndex) {
                        0 -> GraphPlotterTab(
                            expr = graphExprState,
                            onExprChange = { graphExprState = it },
                            inkColor = currentInkColor,
                            onStampGraph = { expr ->
                                onInsertStamp(
                                    StampElement(
                                        stampKey = "graph_plot",
                                        label = "y = $expr",
                                        x = 120f,
                                        y = 140f,
                                        width = 340f,
                                        height = 240f,
                                        color = currentInkColor,
                                        extraData = expr,
                                    )
                                )
                                onDismiss()
                            },
                        )
                        1 -> Geometry3DBuilderTab(
                            inkColor = currentInkColor,
                            selectedUnit = selectedUnit,
                            onSelectUnit = onSelectUnit,
                            onPlaceShape = { shape ->
                                onInsertShape(shape)
                                onDismiss()
                            },
                        )
                        2 -> EquationSolverTab(
                            onStampSolution = { text ->
                                onInsertFormulaText(text)
                                onDismiss()
                            },
                            onPlotExpression = { expr ->
                                graphExprState = expr
                                tabIndex = 0
                            },
                        )
                        3 -> ScientificCalcAndConverterTab(
                            onInsertResult = { txt ->
                                onInsertFormulaText(txt)
                                onDismiss()
                            },
                        )
                        4 -> PeriodicTableTab(
                            onStampElement = { el ->
                                onInsertStamp(
                                    StampElement(
                                        stampKey = "element_card",
                                        label = "${el.symbol} ${el.name}",
                                        x = 150f,
                                        y = 150f,
                                        width = 180f,
                                        height = 200f,
                                        color = el.category.colorLong,
                                        extraData = "${el.number}|${el.symbol}|${el.name}|${el.mass}",
                                    )
                                )
                                onDismiss()
                            },
                        )
                        5 -> DiagramStampsTab(
                            inkColor = currentInkColor,
                            onInsertStamp = { stamp ->
                                onInsertStamp(stamp)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InstrumentChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun GraphPlotterTab(
    expr: String,
    onExprChange: (String) -> Unit,
    inkColor: Long,
    onStampGraph: (String) -> Unit,
) {
    val presets = listOf("sin(x)", "cos(x)", "x^2 - 2", "2*x + 1", "0.5*x^3", "sqrt(abs(x))", "1/x")
    val previewColor = MaterialTheme.colorScheme.primary
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = expr,
            onValueChange = onExprChange,
            label = { Text("Function  y = f(x)") },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presets.forEach { p ->
                FilterChip(
                    selected = expr == p,
                    onClick = { onExprChange(p) },
                    label = { Text(p, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp) },
                )
            }
        }

        // Live preview plot
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        ) {
            Canvas(modifier = Modifier.padding(12.dp)) {
                val ox = size.width / 2f
                val oy = size.height / 2f
                for (i in 0..8) {
                    val tx = size.width * i / 8f
                    val ty = size.height * i / 8f
                    drawLine(axisColor.copy(alpha = 0.16f), Offset(tx, 0f), Offset(tx, size.height), 1f)
                    drawLine(axisColor.copy(alpha = 0.16f), Offset(0f, ty), Offset(size.width, ty), 1f)
                }
                drawLine(axisColor.copy(alpha = 0.7f), Offset(0f, oy), Offset(size.width, oy), 2f)
                drawLine(axisColor.copy(alpha = 0.7f), Offset(ox, 0f), Offset(ox, size.height), 2f)

                val xRange = 5.0
                val yRange = 5.0
                val pts = MathEngine.sampleFunction(expr, -xRange, xRange, steps = 160)
                val path = Path()
                var started = false
                for ((xv, yv) in pts) {
                    if (yv.isNaN() || yv.isInfinite() || abs(yv) > 15.0) {
                        started = false
                        continue
                    }
                    val sx = ox + ((xv / xRange) * (size.width / 2f)).toFloat()
                    val sy = oy - ((yv / yRange) * (size.height / 2f)).toFloat()
                    if (!started) {
                        path.moveTo(sx, sy); started = true
                    } else {
                        path.lineTo(sx, sy)
                    }
                }
                drawPath(path, previewColor, style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        Button(
            onClick = { onStampGraph(expr.ifBlank { "sin(x)" }) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Place Graph on Board")
        }
    }
}

@Composable
private fun Geometry3DBuilderTab(
    inkColor: Long,
    selectedUnit: MeasureUnit,
    onSelectUnit: (MeasureUnit) -> Unit,
    onPlaceShape: (ShapeElement) -> Unit,
) {
    val solids = remember { ShapeKind.entries.filter { it.is3D } }
    var selectedSolid by remember { mutableStateOf(ShapeKind.CONE) }
    var primaryFrac by remember { mutableFloatStateOf(0.5f) }
    var secondaryFrac by remember { mutableFloatStateOf(0.6f) }

    val primaryRange = remember(selectedUnit) {
        when (selectedUnit) {
            MeasureUnit.MM -> 20.0..100.0
            MeasureUnit.CM -> 2.0..10.0
            MeasureUnit.M -> 0.2..1.0
            MeasureUnit.IN -> 1.0..5.0
            MeasureUnit.FT -> 0.1..0.5
        }
    }
    val secondaryRange = remember(selectedUnit) {
        when (selectedUnit) {
            MeasureUnit.MM -> 40.0..160.0
            MeasureUnit.CM -> 4.0..16.0
            MeasureUnit.M -> 0.4..1.6
            MeasureUnit.IN -> 2.0..8.0
            MeasureUnit.FT -> 0.15..0.8
        }
    }

    val primaryVal = primaryRange.start + (primaryRange.endInclusive - primaryRange.start) * primaryFrac
    val secondaryVal = secondaryRange.start + (secondaryRange.endInclusive - secondaryRange.start) * secondaryFrac
    val needsHeight = selectedSolid !in setOf(ShapeKind.SPHERE, ShapeKind.HEMISPHERE, ShapeKind.CUBE)

    val primaryLabel = when (selectedSolid) {
        ShapeKind.CUBE, ShapeKind.PYRAMID -> "Base edge (a)"
        ShapeKind.CUBOID -> "Length (l)"
        ShapeKind.PRISM -> "Base (b)"
        else -> "Radius (r)"
    }

    val metrics = remember(selectedSolid, primaryVal, secondaryVal, selectedUnit) {
        Geometry3DCalculator.buildShapeMetricsFromValues(selectedSolid, primaryVal, secondaryVal, selectedUnit)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()),
    ) {
        // 3D Solid selector
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            solids.forEach { kind ->
                FilterChip(
                    selected = kind == selectedSolid,
                    onClick = { selectedSolid = kind },
                    label = { Text(kind.label) },
                )
            }
        }

        // Unit selector
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Unit:", style = MaterialTheme.typography.labelLarge)
            MeasureUnit.entries.forEach { u ->
                FilterChip(
                    selected = u == selectedUnit,
                    onClick = { onSelectUnit(u) },
                    label = { Text(u.symbol, fontFamily = JetBrainsMonoFamily) },
                )
            }
        }

        // Live 3D-in-2D Preview
        val previewColor = MaterialTheme.colorScheme.primary
        val isDarkSurface = MaterialTheme.colorScheme.surface.red < 0.4f
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        ) {
            Canvas(modifier = Modifier.padding(12.dp)) {
                val maxW = size.width * 0.62f
                val maxH = size.height * 0.62f
                val cx = size.width / 2f
                val cy = size.height / 2f - 12f
                val ratio = (secondaryVal / (primaryVal * 2.0)).toFloat().coerceIn(0.45f, 1.45f)
                val drawW = if (ratio > 1f) maxW / ratio * 0.9f else maxW * 0.85f
                val drawH = (drawW * ratio).coerceIn(58f, maxH)
                val preview = ShapeElement(
                    kind = selectedSolid,
                    startX = cx - drawW / 2f,
                    startY = cy - drawH / 2f,
                    endX = cx + drawW / 2f,
                    endY = cy + drawH / 2f,
                    color = previewColor.toArgb().toLong() and 0xFFFFFFFFL,
                    strokeWidth = 3.5f,
                    filled = true,
                    showDimensions = false,
                    unit = selectedUnit,
                )
                drawVectorShape(preview, isDarkBg = isDarkSurface)
            }
        }

        // Sliders
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(primaryLabel, style = MaterialTheme.typography.labelLarge)
            Text(
                String.format(java.util.Locale.US, "%.2f %s", primaryVal, selectedUnit.symbol),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(value = primaryFrac, onValueChange = { primaryFrac = it })

        if (needsHeight) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Height (h)", style = MaterialTheme.typography.labelLarge)
                Text(
                    String.format(java.util.Locale.US, "%.2f %s", secondaryVal, selectedUnit.symbol),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                )
            }
            Slider(value = secondaryFrac, onValueChange = { secondaryFrac = it })
        }

        // Auto-calculated measurements summary
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "${metrics.title}  •  ${metrics.formulaHint}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = metrics.primaryDimensions,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "${metrics.volumeOrArea}    ${metrics.surfaceOrPerimeter}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        Button(
            onClick = {
                val scale = selectedUnit.unitsPer100Px * 4.0
                val rawW = when (selectedSolid) {
                    ShapeKind.CUBE -> (primaryVal / 0.72 / scale) * 100.0
                    ShapeKind.PYRAMID -> (primaryVal / 0.85 / scale) * 100.0
                    ShapeKind.CUBOID, ShapeKind.PRISM -> (primaryVal / scale) * 100.0
                    else -> ((primaryVal * 2.0) / scale) * 100.0
                }.toFloat().coerceIn(110f, 440f)
                val rawH = when (selectedSolid) {
                    ShapeKind.SPHERE, ShapeKind.CUBE -> rawW
                    ShapeKind.HEMISPHERE -> (rawW / 2f).coerceAtLeast(80f)
                    else -> ((secondaryVal / scale) * 100.0).toFloat().coerceIn(100f, 400f)
                }
                onPlaceShape(
                    ShapeElement(
                        kind = selectedSolid,
                        startX = 180f,
                        startY = 140f,
                        endX = 180f + rawW,
                        endY = 140f + rawH,
                        color = inkColor,
                        strokeWidth = 4f,
                        filled = true,
                        showDimensions = true,
                        unit = selectedUnit,
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Place 3D ${selectedSolid.label} on Board")
        }
    }
}

@Composable
private fun EquationSolverTab(
    onStampSolution: (String) -> Unit,
    onPlotExpression: (String) -> Unit,
) {
    var aText by remember { mutableStateOf("1") }
    var bText by remember { mutableStateOf("-5") }
    var cText by remember { mutableStateOf("6") }

    val a = aText.toDoubleOrNull() ?: 0.0
    val b = bText.toDoubleOrNull() ?: 0.0
    val c = cText.toDoubleOrNull() ?: 0.0
    val sol = remember(a, b, c) { Geometry3DCalculator.solveQuadratic(a, b, c) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = "Quadratic & Linear Equation Solver",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "ax² + bx + c = 0  (set a = 0 for linear)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = JetBrainsMonoFamily,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = aText,
                onValueChange = { aText = it },
                label = { Text("a") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = bText,
                onValueChange = { bText = it },
                label = { Text("b") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = cText,
                onValueChange = { cText = it },
                label = { Text("c") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                modifier = Modifier.weight(1f),
            )
        }

        // Quick examples
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                "x²-5x+6" to Triple("1", "-5", "6"),
                "x²-4" to Triple("1", "0", "-4"),
                "x²+2x+1" to Triple("1", "2", "1"),
                "x²+4" to Triple("1", "0", "4"),
                "2x-8" to Triple("0", "2", "-8"),
            ).forEach { (label, coeffs) ->
                FilterChip(
                    selected = aText == coeffs.first && bText == coeffs.second && cText == coeffs.third,
                    onClick = { aText = coeffs.first; bText = coeffs.second; cText = coeffs.third },
                    label = { Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 12.sp) },
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = sol.equationText,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text = "${sol.summary}  •  Δ = ${MathEngine.formatResult(sol.discriminant)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                )
                Text(
                    text = sol.rootsLine,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text = sol.vertexLine,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val stamped = "${sol.equationText}\n${sol.rootsLine}\n${sol.vertexLine}"
                    onStampSolution(stamped)
                },
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Text("Stamp Solution")
            }
            OutlinedButton(
                onClick = { onPlotExpression(sol.plotExpression) },
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Icon(Icons.Rounded.ShowChart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Plot Graph")
            }
        }
    }
}

@Composable
private fun ScientificCalcAndConverterTab(
    onInsertResult: (String) -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Calc, 1 = Unit Converter
    var input by remember { mutableStateOf("sin(pi/4)*2") }
    var result by remember { mutableStateOf(MathEngine.formatResult(MathEngine.evaluate("sin(pi/4)*2"))) }

    var unitCat by remember { mutableStateOf(MathEngine.UnitCategory.LENGTH) }
    var unitVal by remember { mutableStateOf("10") }
    var fromUnit by remember { mutableStateOf("m") }
    var toUnit by remember { mutableStateOf("cm") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("Calculator") })
            FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Unit Converter") })
        }

        if (mode == 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = input.ifEmpty { "0" },
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "= $result",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            val rows = listOf(
                listOf("sin(", "cos(", "tan(", "sqrt("),
                listOf("pi", "e", "^", "("),
                listOf("7", "8", "9", "/"),
                listOf("4", "5", "6", "*"),
                listOf("1", "2", "3", "-"),
                listOf("0", ".", ")", "+"),
                listOf("C", "⌫", "log(", "="),
            )
            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { key ->
                        val isEq = key == "="
                        val isClear = key == "C"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isEq -> MaterialTheme.colorScheme.primary
                                isClear -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable {
                                    when (key) {
                                        "C" -> { input = ""; result = "0" }
                                        "⌫" -> {
                                            input = input.dropLast(1)
                                            result = if (input.isEmpty()) "0" else MathEngine.formatResult(MathEngine.evaluate(input))
                                        }
                                        "=" -> result = MathEngine.formatResult(MathEngine.evaluate(input))
                                        else -> {
                                            input += key
                                            val r = MathEngine.evaluate(input)
                                            if (!r.isNaN()) result = MathEngine.formatResult(r)
                                        }
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        isEq -> MaterialTheme.colorScheme.onPrimary
                                        isClear -> MaterialTheme.colorScheme.onErrorContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
            Button(
                onClick = { onInsertResult("$input = $result") },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Insert Equation on Board")
            }
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MathEngine.UnitCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = unitCat == cat,
                        onClick = {
                            unitCat = cat
                            fromUnit = cat.units.first()
                            toUnit = cat.units.getOrElse(1) { cat.units.first() }
                        },
                        label = { Text(cat.label) },
                    )
                }
            }
            OutlinedTextField(
                value = unitVal,
                onValueChange = { unitVal = it },
                label = { Text("Value ($fromUnit)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("From", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                unitCat.units.forEach { u ->
                    FilterChip(selected = fromUnit == u, onClick = { fromUnit = u }, label = { Text(u) })
                }
            }
            Text("To", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                unitCat.units.forEach { u ->
                    FilterChip(selected = toUnit == u, onClick = { toUnit = u }, label = { Text(u) })
                }
            }
            val parsed = unitVal.toDoubleOrNull() ?: 0.0
            val converted = MathEngine.convertUnit(parsed, fromUnit, toUnit, unitCat)
            val convText = "${MathEngine.formatResult(parsed)} $fromUnit = ${MathEngine.formatResult(converted)} $toUnit"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = convText,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(16.dp),
                )
            }
            Button(
                onClick = { onInsertResult(convText) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Place Conversion on Board")
            }
        }
    }
}

@Composable
private fun PeriodicTableTab(
    onStampElement: (ChemicalElement) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<ChemicalElement?>(PeriodicTableData.elements.first()) }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) PeriodicTableData.elements
        else PeriodicTableData.elements.filter {
            it.name.lowercase().contains(q) || it.symbol.lowercase().contains(q) || it.number.toString() == q
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Search 118 elements (e.g. Fe, Oxygen, 79)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        selected?.let { el ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(el.category.colorLong).copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(el.category.colorLong),
                        modifier = Modifier.size(54.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("${el.number}", color = Color.White, fontSize = 10.sp, fontFamily = JetBrainsMonoFamily)
                            Text(el.symbol, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${el.name} (${el.mass} u)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${el.category.label} • ${el.state} • EN: ${el.electronegativity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Shells: ${el.shells}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Button(onClick = { onStampElement(el) }) {
                        Text("Stamp")
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 58.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(filtered, key = { it.number }) { el ->
                val isSel = selected?.number == el.number
                val catColor = Color(el.category.colorLong)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .height(58.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) catColor else catColor.copy(alpha = 0.16f))
                        .border(1.dp, catColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .clickable { selected = el }
                        .padding(4.dp),
                ) {
                    Text(
                        "${el.number}",
                        fontSize = 9.sp,
                        fontFamily = JetBrainsMonoFamily,
                        color = if (isSel) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        el.symbol,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        el.name,
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (isSel) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagramStampsTab(
    inkColor: Long,
    onInsertStamp: (StampElement) -> Unit,
) {
    var category by remember { mutableStateOf<StampCategory?>(null) }
    val stamps = remember(category) {
        if (category == null) StampCatalog.allStamps
        else StampCatalog.allStamps.filter { it.category == category }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(selected = category == null, onClick = { category = null }, label = { Text("All") })
            StampCategory.entries.forEach { cat ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 140.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(stamps, key = { it.key }) { def ->
                Card(
                    onClick = {
                        onInsertStamp(
                            StampElement(
                                stampKey = def.key,
                                label = def.title,
                                x = 130f,
                                y = 140f,
                                width = def.defaultWidth,
                                height = def.defaultHeight,
                                color = inkColor,
                                extraData = def.formulaOrNote,
                            )
                        )
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            def.category.label.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(def.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            def.formulaOrNote,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Formula Reference Cards
            items(StampCatalog.quickFormulas, key = { "fm_${it.first}" }) { (title, expr) ->
                Card(
                    onClick = {
                        onInsertStamp(
                            StampElement(
                                stampKey = "formula_card",
                                label = title,
                                x = 120f,
                                y = 180f,
                                width = 340f,
                                height = 108f,
                                color = 0xFFD97706,
                                extraData = expr,
                            )
                        )
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("FORMULA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(expr, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Start)
                    }
                }
            }
        }
    }
}
