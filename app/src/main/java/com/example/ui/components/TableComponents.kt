package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TableElement
import com.example.math.EquationFormatter
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Dialog letting teachers insert a table of any size (1..12 rows × 1..8 columns)
 * with quick presets and optional highlighted header row.
 */
@Composable
fun CreateTableDialog(
    borderColor: Long,
    onCreateTable: (rows: Int, cols: Int, headerRow: Boolean, borderColor: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var rows by remember { mutableIntStateOf(3) }
    var cols by remember { mutableIntStateOf(3) }
    var headerRow by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.TableChart, contentDescription = null) },
        title = { Text("Insert Smart Table") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Cells automatically widen and grow taller as you type or paste equations inside.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Quick presets
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(2 to 2, 3 to 3, 4 to 3, 5 to 4, 6 to 5).forEach { (r, c) ->
                        FilterChip(
                            selected = rows == r && cols == c,
                            onClick = { rows = r; cols = c },
                            label = { Text("${r}×$c", fontFamily = JetBrainsMonoFamily) },
                        )
                    }
                }

                // Rows stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Rows", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { rows = (rows - 1).coerceAtLeast(1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease rows")
                        }
                        Text(
                            "$rows",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(onClick = { rows = (rows + 1).coerceAtMost(12) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase rows")
                        }
                    }
                }

                // Cols stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Columns", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { cols = (cols - 1).coerceAtLeast(1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease columns")
                        }
                        Text(
                            "$cols",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        IconButton(onClick = { cols = (cols + 1).coerceAtMost(8) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase columns")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Highlight Header Row", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = headerRow, onCheckedChange = { headerRow = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onCreateTable(rows, cols, headerRow, borderColor)
                onDismiss()
            }) {
                Text("Insert ${rows}×$cols Table")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/**
 * Interactive world-space smart table:
 * - Tap any cell to type directly on the board.
 * - Cells automatically expand horizontally & vertically to fit long text or equations.
 * - Drag top handle bar to move anywhere on the canvas.
 * - Drag bottom-right corner to resize table proportionally.
 * - Quick toolbar adds rows/columns, auto-formats equations inside cells, or deletes table.
 */
@Composable
fun InteractiveTableView(
    table: TableElement,
    panOffset: androidx.compose.ui.geometry.Offset,
    zoom: Float,
    selected: Boolean,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResizeScale: (Float) -> Unit,
    onCellChange: (row: Int, col: Int, value: String) -> Unit,
    onAddRow: () -> Unit,
    onAddCol: () -> Unit,
    onRemoveRow: () -> Unit,
    onRemoveCol: () -> Unit,
    onFormatEquations: () -> Unit,
    onDelete: () -> Unit,
) {
    val sx = panOffset.x + table.x * zoom
    val sy = panOffset.y + table.y * zoom
    val effectiveScale = (zoom * table.scaleFactor).coerceIn(0.65f, 2.2f)
    val accentColor = Color(table.borderColor)

    // Auto-calculate each column's width based on the longest content inside that column!
    val computedColWidthsDp = remember(table.cells, table.cols, table.colWidths, effectiveScale) {
        List(table.cols) { c ->
            val baseW = table.colWidths.getOrElse(c) { 126f }
            val longestLine = table.cells.maxOfOrNull { row ->
                row.getOrElse(c) { "" }.split('\n').maxOfOrNull { it.length } ?: 0
            } ?: 0
            val contentNeeded = (longestLine * 9.5f + 26f).coerceIn(baseW, 300f)
            (max(baseW, contentNeeded) * effectiveScale).dp
        }
    }

    val minRowHeightDp = (46f * effectiveScale).dp
    val fontSizeSp = (13.5f * effectiveScale).coerceIn(10f, 24f).sp

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = if (selected) 8.dp else 3.dp,
        modifier = Modifier
            .offset { IntOffset(sx.roundToInt(), sy.roundToInt()) }
            .border(
                width = if (selected) 2.5.dp else 1.5.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else accentColor.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
            )
            .clickable { onSelect() },
    ) {
        Column {
            // Top drag handle & smart table action strip
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(accentColor.copy(alpha = if (selected) 0.22f else 0.12f))
                    .pointerInput(table.id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            onSelect()
                            onMove(drag.x / zoom, drag.y / zoom)
                        }
                    }
                    .padding(horizontal = 4.dp),
            ) {
                Icon(
                    Icons.Rounded.DragIndicator,
                    contentDescription = "Drag table",
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    "${table.rows}×${table.cols}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(end = 4.dp),
                )
                if (selected) {
                    TableMiniChip("+Row", onAddRow)
                    TableMiniChip("+Col", onAddCol)
                    if (table.rows > 1) TableMiniChip("-R", onRemoveRow)
                    if (table.cols > 1) TableMiniChip("-C", onRemoveCol)
                    IconButton(onClick = onFormatEquations) {
                        Icon(
                            Icons.Rounded.Functions,
                            contentDescription = "Format equations in table",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete table",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Grid rows (IntrinsicSize.Min lets every cell in a row expand vertically together!)
            for (r in 0 until table.rows) {
                val isHeader = table.headerRow && r == 0
                Row(
                    modifier = Modifier
                        .height(IntrinsicSize.Min)
                        .background(
                            if (isHeader) accentColor.copy(alpha = 0.14f)
                            else Color.Transparent
                        ),
                ) {
                    for (c in 0 until table.cols) {
                        val cellText = table.cells.getOrNull(r)?.getOrNull(c) ?: ""
                        val colW = computedColWidthsDp[c]
                        // Compute extra height hint if wrapped text exceeds column width
                        val charsPerLine = max((colW.value / (fontSizeSp.value * 0.62f)).toInt(), 6)
                        val wrappedLines = cellText.split('\n').sumOf { line ->
                            max(1, ceil(line.length.toDouble() / charsPerLine).toInt())
                        }
                        val autoMinH = max(minRowHeightDp.value, (wrappedLines * (fontSizeSp.value * 1.45f) + 18f)).dp

                        Box(
                            modifier = Modifier
                                .width(colW)
                                .heightIn(min = autoMinH)
                                .fillMaxHeight()
                                .border(0.8.dp, accentColor.copy(alpha = 0.35f))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            BasicTextField(
                                value = cellText,
                                onValueChange = { updated ->
                                    onCellChange(r, c, updated)
                                },
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = fontSizeSp,
                                    fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                    lineHeight = (fontSizeSp.value * 1.32f).sp,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                decorationBox = { innerTextField ->
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (cellText.isEmpty() && isHeader) {
                                            Text(
                                                "Col ${c + 1}",
                                                fontSize = fontSizeSp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focus ->
                                        if (focus.isFocused) {
                                            onSelect()
                                        } else if (cellText.isNotBlank() && EquationFormatter.looksLikeEquation(cellText)) {
                                            val formatted = EquationFormatter.format(cellText, onlyIfEquation = true)
                                            if (formatted != cellText) {
                                                onCellChange(r, c, formatted)
                                            }
                                        }
                                    },
                            )
                        }
                    }
                }
            }

            // Bottom-right corner resize handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Transparent),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .pointerInput(table.id) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                onSelect()
                                val delta = (drag.x + drag.y) * 0.0022f
                                onResizeScale((table.scaleFactor + delta).coerceIn(0.65f, 2.2f))
                            }
                        },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        Icons.Rounded.OpenInFull,
                        contentDescription = "Resize table",
                        tint = accentColor,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TableMiniChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        modifier = Modifier
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .minimumInteractiveComponentSize()
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
