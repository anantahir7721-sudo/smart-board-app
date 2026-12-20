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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.Scoreboard
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DrawingTool
import com.example.data.MeasureUnit
import com.example.data.ShapeKind
import com.example.ui.theme.InkPresetColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.PalmSensitivity
import kotlin.random.Random

enum class DockPopupType {
    NONE,
    COLOR,
    PEN,
    ERASER,
    SHAPES,
    TOOLS,
}

private data class PenOption(val tool: DrawingTool, val label: String, val icon: ImageVector)

private val AllPenOptions = listOf(
    PenOption(DrawingTool.PEN, "Pen", Icons.Rounded.Edit),
    PenOption(DrawingTool.FOUNTAIN, "Fountain", Icons.Rounded.Create),
    PenOption(DrawingTool.CALLIGRAPHY, "Brush", Icons.Rounded.Brush),
    PenOption(DrawingTool.HIGHLIGHTER, "Marker", Icons.Rounded.BorderColor),
    PenOption(DrawingTool.CHALK, "Chalk", Icons.Rounded.AutoFixHigh),
    PenOption(DrawingTool.NEON, "Neon", Icons.Rounded.ElectricBolt),
    PenOption(DrawingTool.RAINBOW, "Rainbow", Icons.Rounded.Palette),
    PenOption(DrawingTool.DASHED, "Dashed", Icons.Rounded.HorizontalRule),
    PenOption(DrawingTool.ARROW_PEN, "Arrow", Icons.Rounded.TrendingUp),
    PenOption(DrawingTool.MAGIC_SHAPE, "Magic", Icons.Rounded.AutoGraph),
)

fun isPenTool(tool: DrawingTool): Boolean = AllPenOptions.any { it.tool == tool }

fun penToolIcon(tool: DrawingTool): ImageVector =
    AllPenOptions.firstOrNull { it.tool == tool }?.icon ?: Icons.Rounded.Edit

@Composable
fun CompactColorPopup(
    selectedColor: Long,
    strokeWidth: Float,
    onColorSelected: (Long) -> Unit,
    onStrokeWidthChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    PopoverCard(modifier = modifier.widthIn(min = 240.dp, max = 310.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Ink Color & Size", style = MaterialTheme.typography.titleSmall)
            val rows = remember { InkPresetColors.chunked(5) }
            rows.forEach { rowColors ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    rowColors.forEach { hex ->
                        val active = hex == selectedColor
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onColorSelected(hex) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (active) 3.dp else 1.5.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Thickness", style = MaterialTheme.typography.labelLarge)
                Text("${strokeWidth.toInt()} px", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium)
            }
            Slider(
                value = strokeWidth,
                onValueChange = onStrokeWidthChanged,
                valueRange = 2f..34f,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(strokeWidth.dp.coerceIn(2.dp, 26.dp))
                        .clip(CircleShape)
                        .background(Color(selectedColor)),
                )
            }
        }
    }
}

@Composable
fun CompactPenPopup(
    selectedTool: DrawingTool,
    selectedColor: Long,
    strokeWidth: Float,
    onSelectPen: (DrawingTool) -> Unit,
    onOpenSearchPen: () -> Unit,
    onColorSelected: (Long) -> Unit,
    onStrokeWidthChanged: (Float) -> Unit,
    stylusOnlyMode: Boolean = false,
    onToggleStylusOnly: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    PopoverCard(modifier = modifier.widthIn(min = 280.dp, max = 356.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Pens", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${strokeWidth.toInt()} px",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // Compact 4-column grid of all pens + Search Pen
            val gridItems = remember {
                AllPenOptions.map { Triple(it.label, it.icon, it.tool) } +
                    listOf(Triple("Search", Icons.Rounded.ImageSearch, null))
            }
            gridItems.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { (label, icon, tool) ->
                        val active = tool != null && selectedTool == tool
                        val isSearch = tool == null
                        CompactTileButton(
                            label = label,
                            icon = icon,
                            selected = active,
                            accent = isSearch,
                            onClick = {
                                if (tool != null) onSelectPen(tool) else onOpenSearchPen()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(4 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Quick ink color dots row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                InkPresetColors.take(8).forEach { hex ->
                    val active = hex == selectedColor
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onColorSelected(hex) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }

            Slider(
                value = strokeWidth,
                onValueChange = onStrokeWidthChanged,
                valueRange = 2f..34f,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("S Pen / Stylus Only", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Ignores finger/palm while writing",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = stylusOnlyMode, onCheckedChange = { onToggleStylusOnly() })
            }
        }
    }
}

@Composable
fun CompactEraserPopup(
    eraserActive: Boolean,
    palmEraseEnabled: Boolean,
    palmSensitivity: PalmSensitivity,
    onSelectEraser: () -> Unit,
    onTogglePalmErase: () -> Unit,
    onSelectPalmSensitivity: (PalmSensitivity) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PopoverCard(modifier = modifier.widthIn(min = 240.dp, max = 300.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Eraser", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CompactTileButton(
                    label = "Stroke Eraser",
                    icon = Icons.Rounded.CleaningServices,
                    selected = eraserActive,
                    onClick = onSelectEraser,
                    modifier = Modifier.weight(1f),
                )
                CompactTileButton(
                    label = "Clear Page",
                    icon = Icons.Rounded.DeleteSweep,
                    selected = false,
                    destructive = true,
                    onClick = onClearAll,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Palm Erase", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = palmEraseEnabled, onCheckedChange = { onTogglePalmErase() })
            }
            if (palmEraseEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PalmSensitivity.entries.forEach { lvl ->
                        FilterChip(
                            selected = lvl == palmSensitivity,
                            onClick = { onSelectPalmSensitivity(lvl) },
                            label = { Text(lvl.label, fontSize = 11.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactShapesPopup(
    selectedKind: ShapeKind,
    selectedUnit: MeasureUnit,
    showDimensions: Boolean,
    filled: Boolean,
    onSelectKind: (ShapeKind) -> Unit,
    onSelectUnit: (MeasureUnit) -> Unit,
    onToggleDimensions: () -> Unit,
    onToggleFilled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tabIndex by remember { mutableIntStateOf(if (selectedKind.is3D) 1 else 0) }
    val shapes = remember(tabIndex) {
        if (tabIndex == 1) ShapeKind.entries.filter { it.is3D }
        else ShapeKind.entries.filter { !it.is3D }
    }

    PopoverCard(modifier = modifier.widthIn(min = 280.dp, max = 356.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Shapes", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                SegmentedPill("2D", selected = tabIndex == 0, onClick = { tabIndex = 0 })
                SegmentedPill("3D", selected = tabIndex == 1, onClick = { tabIndex = 1 })
            }

            shapes.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { kind ->
                        val active = kind == selectedKind
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectKind(kind) },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                                Text(
                                    text = kind.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MeasureUnit.entries.forEach { u ->
                    FilterChip(
                        selected = u == selectedUnit,
                        onClick = { onSelectUnit(u) },
                        label = { Text(u.symbol, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp) },
                    )
                }
                FilterChip(
                    selected = filled,
                    onClick = onToggleFilled,
                    label = { Text("Fill", fontSize = 11.sp) },
                )
                if (tabIndex == 0) {
                    FilterChip(
                        selected = showDimensions,
                        onClick = onToggleDimensions,
                        label = { Text("Size", fontSize = 11.sp) },
                    )
                }
            }
        }
    }
}

@Composable
fun CompactToolsPopup(
    selectedTool: DrawingTool,
    showRuler: Boolean,
    showProtractor: Boolean,
    showCompass: Boolean,
    showSetSquare: Boolean,
    spotlightEnabled: Boolean,
    curtainEnabled: Boolean,
    magnifierEnabled: Boolean,
    floatingTimerEnabled: Boolean,
    scoreboardEnabled: Boolean,
    splitBoardEnabled: Boolean,
    onSelectTool: (DrawingTool) -> Unit,
    onOpenTable: () -> Unit,
    onOpenTextEq: () -> Unit,
    onOpenSticky: () -> Unit,
    onOpenImage: () -> Unit,
    onOpenDiagrams: () -> Unit,
    onToggleRuler: () -> Unit,
    onToggleProtractor: () -> Unit,
    onToggleCompass: () -> Unit,
    onToggleSetSquare: () -> Unit,
    onOpenMathLab: () -> Unit,
    onToggleSpotlight: () -> Unit,
    onToggleCurtain: () -> Unit,
    onToggleMagnifier: () -> Unit,
    onToggleFloatingTimer: () -> Unit,
    onToggleScoreboard: () -> Unit,
    onToggleSplitBoard: () -> Unit,
    onOpenDice3D: () -> Unit,
    onOpenNameSpinner: () -> Unit,
    onOpenScience3D: () -> Unit,
    onOpenClassroomDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var coinResult by remember { mutableStateOf<String?>(null) }

    PopoverCard(
        modifier = modifier
            .widthIn(min = 300.dp, max = 380.dp)
            .heightIn(max = 420.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            Text("Tools", style = MaterialTheme.typography.titleSmall)

            // Section 1: Insert & Board Actions
            SectionLabel("Insert & Move")
            ToolsGridRow(
                listOf(
                    ToolItem("Table", Icons.Rounded.TableChart, false, true, onOpenTable),
                    ToolItem("Text / Eq", Icons.Rounded.TextFields, false, false, onOpenTextEq),
                    ToolItem("Note", Icons.Rounded.StickyNote2, false, false, onOpenSticky),
                    ToolItem("Image", Icons.Rounded.AddPhotoAlternate, false, false, onOpenImage),
                )
            )
            ToolsGridRow(
                listOf(
                    ToolItem("Diagrams", Icons.Rounded.MenuBook, false, true, onOpenDiagrams),
                    ToolItem("Pan", Icons.Rounded.PanTool, selectedTool == DrawingTool.HAND_PAN, false) { onSelectTool(DrawingTool.HAND_PAN) },
                    ToolItem("Laser", Icons.Rounded.Highlight, selectedTool == DrawingTool.LASER, false) { onSelectTool(DrawingTool.LASER) },
                    ToolItem("Class", Icons.Rounded.School, false, false, onOpenClassroomDialog),
                )
            )

            // Section 2: Geometry & Math
            SectionLabel("Geometry & Math")
            ToolsGridRow(
                listOf(
                    ToolItem("Ruler", Icons.Rounded.Straighten, showRuler, false, onToggleRuler),
                    ToolItem("Protractor", Icons.Rounded.Architecture, showProtractor, false, onToggleProtractor),
                    ToolItem("Compass", Icons.Rounded.RadioButtonUnchecked, showCompass, false, onToggleCompass),
                    ToolItem("Set Sq", Icons.Rounded.ChangeHistory, showSetSquare, false, onToggleSetSquare),
                )
            )
            ToolsGridRow(
                listOf(
                    ToolItem("Math Lab", Icons.Rounded.Science, false, true, onOpenMathLab),
                    ToolItem("3D Models", Icons.Rounded.ViewInAr, false, false, onOpenScience3D),
                    ToolItem("Magnifier", Icons.Rounded.ZoomIn, magnifierEnabled, false, onToggleMagnifier),
                    ToolItem("Split", Icons.Rounded.VerticalSplit, splitBoardEnabled, false, onToggleSplitBoard),
                )
            )

            // Section 3: Classroom Focus & Activities
            SectionLabel("Classroom & Focus")
            ToolsGridRow(
                listOf(
                    ToolItem("Spotlight", Icons.Rounded.WbSunny, spotlightEnabled, false, onToggleSpotlight),
                    ToolItem("Curtain", Icons.Rounded.VisibilityOff, curtainEnabled, false, onToggleCurtain),
                    ToolItem("Timer", Icons.Rounded.Timer, floatingTimerEnabled, false, onToggleFloatingTimer),
                    ToolItem("Score", Icons.Rounded.Scoreboard, scoreboardEnabled, false, onToggleScoreboard),
                )
            )
            ToolsGridRow(
                listOf(
                    ToolItem("3D Dice", Icons.Rounded.Casino, false, false, onOpenDice3D),
                    ToolItem("Spinner", Icons.Rounded.Shuffle, false, false, onOpenNameSpinner),
                    ToolItem(coinResult ?: "Coin Flip", Icons.Rounded.RadioButtonUnchecked, coinResult != null, false) {
                        coinResult = if (Random.nextBoolean()) "Heads" else "Tails"
                    },
                )
            )
        }
    }
}

private data class ToolItem(
    val label: String,
    val icon: ImageVector,
    val active: Boolean,
    val accent: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun ToolsGridRow(items: List<ToolItem>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEach { item ->
            CompactTileButton(
                label = item.label,
                icon = item.icon,
                selected = item.active,
                accent = item.accent,
                onClick = item.onClick,
                modifier = Modifier.weight(1f),
            )
        }
        repeat((4 - items.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 2.dp),
    )
}

@Composable
private fun SegmentedPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 52.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CompactTileButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        destructive -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
        accent -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = when {
        selected -> MaterialTheme.colorScheme.primary
        destructive -> MaterialTheme.colorScheme.error
        accent -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("popup_tile_${label.lowercase().replace(" ", "_")}"),
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(19.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            color = fg,
            fontWeight = if (selected || accent || destructive) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PopoverCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        tonalElevation = 10.dp,
        shadowElevation = 10.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        ),
        modifier = modifier.padding(horizontal = 12.dp),
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}
