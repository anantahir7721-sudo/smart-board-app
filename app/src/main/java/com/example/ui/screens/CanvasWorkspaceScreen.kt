package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import android.view.MotionEvent
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DrawingTool
import com.example.data.ShapeElement
import com.example.data.ShapeKind
import com.example.data.StrokeElement
import com.example.data.StrokePoint
import com.example.data.distanceToSegment
import com.example.network.WifiSyncState
import com.example.ui.canvas.CompassInstrumentState
import com.example.ui.canvas.CompassOverlay
import com.example.ui.canvas.ExportHelper
import com.example.ui.canvas.InstrumentSnapping
import com.example.ui.canvas.MagnifierOverlay
import com.example.ui.canvas.ProtractorInstrumentState
import com.example.ui.canvas.ProtractorOverlay
import com.example.ui.canvas.RulerInstrumentState
import com.example.ui.canvas.RulerOverlay
import com.example.ui.canvas.Science3DModelsDialog
import com.example.ui.canvas.ScreenCurtainOverlay
import com.example.ui.canvas.SetSquareInstrumentState
import com.example.ui.canvas.SetSquareOverlay
import com.example.ui.canvas.SnapKind
import com.example.ui.canvas.SnapResult
import com.example.ui.canvas.SpotlightOverlay
import com.example.ui.canvas.drawBoardBackground
import com.example.ui.canvas.drawDiagramStamp
import com.example.ui.canvas.drawLaserTrail
import com.example.ui.canvas.drawVectorShape
import com.example.ui.canvas.drawVectorStroke
import com.example.ui.components.BoardBackgroundDialog
import com.example.ui.components.ClassroomToolsDialog
import com.example.ui.components.ColorStrokeDialog
import com.example.ui.components.CreateTableDialog
import com.example.ui.components.Dice3DDialog
import com.example.ui.components.FloatingTimerStopwatchOverlay
import com.example.ui.components.InteractiveTableView
import com.example.ui.components.MathScienceToolkitDialog
import com.example.ui.components.NameSpinnerDialog
import com.example.ui.components.ScoreboardOverlay
import com.example.ui.components.SearchPenDialog
import com.example.ui.components.ShapePickerDialog
import com.example.ui.components.StickyNoteEditorDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.components.WifiStatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.viewmodel.CanvasUiState
import com.example.viewmodel.BoardSyncViewModel
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CanvasWorkspaceScreen(
    uiState: CanvasUiState,
    wifiState: WifiSyncState,
    viewModel: BoardSyncViewModel,
    onBackHome: () -> Unit,
    onOpenWifiHub: () -> Unit,
) {
    BackHandler { onBackHome() }

    val context = LocalContext.current
    val page = uiState.activePage

    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var activeStrokeColor by remember { mutableLongStateOf(uiState.inkColor) }
    val activeStrokePoints = remember { mutableStateListOf<StrokePoint>() }
    var previewShape by remember { mutableStateOf<ShapeElement?>(null) }

    // Shared geometry states for magnetic instrument snapping
    val rulerState = remember { RulerInstrumentState() }
    val protractorState = remember { ProtractorInstrumentState() }
    val compassState = remember { CompassInstrumentState() }
    val setSquareState = remember { SetSquareInstrumentState() }
    var snapAnchorScreen by remember { mutableStateOf<Offset?>(null) }
    var activeSnap by remember { mutableStateOf<SnapResult?>(null) }

    // Palm erase live contact state
    var isPalmErasing by remember { mutableStateOf(false) }
    var palmIndicatorPos by remember { mutableStateOf<Offset?>(null) }

    var showColorDialog by remember { mutableStateOf(false) }
    var showShapeDialog by remember { mutableStateOf(false) }
    var showBgDialog by remember { mutableStateOf(false) }
    var showStickyDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showTableDialog by remember { mutableStateOf(false) }
    var showMathLab by remember { mutableStateOf(false) }
    var showClassroomDialog by remember { mutableStateOf(false) }
    var showSearchPenDialog by remember { mutableStateOf(false) }
    var showDice3DDialog by remember { mutableStateOf(false) }
    var showNameSpinnerDialog by remember { mutableStateOf(false) }
    var showScience3DDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) viewModel.importAndInsertImage(uri) }

    LaunchedEffect(uiState.zoomResetSignal) {
        panOffset = Offset.Zero
        zoom = 1f
    }

    var laserNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(uiState.laserPoints.isNotEmpty()) {
        while (uiState.laserPoints.isNotEmpty()) {
            laserNowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(if (uiState.ecoRamMode) 60L else 32L)
        }
    }

    fun toWorld(screenPos: Offset): Offset = (screenPos - panOffset) / zoom

    Box(modifier = Modifier.fillMaxSize().background(Color(page.background.colorLong))) {
        // 1. Main Low-Latency Vector Canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInteropFilter { event ->
                    if (!uiState.palmEraseEnabled) return@pointerInteropFilter false
                    val action = event.actionMasked
                    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                        val wasPalm = isPalmErasing
                        isPalmErasing = false
                        palmIndicatorPos = null
                        return@pointerInteropFilter wasPalm
                    }
                    val sens = uiState.palmSensitivity
                    val toolIsEraser = event.getToolType(0) == MotionEvent.TOOL_TYPE_ERASER
                    val largeTouch = event.getSize(0) >= sens.sizeThreshold || event.getTouchMajor(0) >= sens.majorPxThreshold
                    val multiPalm = event.pointerCount >= 3
                    if (toolIsEraser || largeTouch || multiPalm) {
                        var sumX = 0f
                        var sumY = 0f
                        for (i in 0 until event.pointerCount) {
                            sumX += event.getX(i)
                            sumY += event.getY(i)
                        }
                        val cx = sumX / event.pointerCount.coerceAtLeast(1)
                        val cy = sumY / event.pointerCount.coerceAtLeast(1)
                        val screenPos = Offset(cx, cy)
                        isPalmErasing = true
                        palmIndicatorPos = screenPos
                        activeStrokePoints.clear()
                        activeSnap = null
                        eraseNear(toWorld(screenPos), page, viewModel, hitRadius = 48f)
                        return@pointerInteropFilter true
                    }
                    false
                }
                .pointerInput(
                    uiState.selectedTool,
                    uiState.inkColor,
                    uiState.strokeWidth,
                    uiState.selectedShapeKind,
                    uiState.selectedUnit,
                    uiState.showShapeDimensions,
                    uiState.shapeFilled,
                    uiState.splitBoardEnabled,
                    uiState.showRuler,
                    uiState.showProtractor,
                    uiState.showCompass,
                    uiState.showSetSquare,
                    panOffset,
                    zoom,
                ) {
                    if (uiState.selectedTool == DrawingTool.HAND_PAN) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val newZoom = (zoom * gestureZoom).coerceIn(0.45f, 3.2f)
                            zoom = newZoom
                            panOffset += pan
                        }
                    } else {
                        detectDragGestures(
                            onDragStart = { screenPos ->
                                val world = toWorld(screenPos)
                                when (uiState.selectedTool) {
                                    DrawingTool.PEN,
                                    DrawingTool.FOUNTAIN,
                                    DrawingTool.CALLIGRAPHY,
                                    DrawingTool.HIGHLIGHTER,
                                    DrawingTool.CHALK,
                                    DrawingTool.NEON,
                                    DrawingTool.RAINBOW,
                                    DrawingTool.DASHED,
                                    DrawingTool.ARROW_PEN,
                                    DrawingTool.MAGIC_SHAPE -> {
                                        val isRightSplit = uiState.splitBoardEnabled && screenPos.x > size.width / 2f
                                        activeStrokeColor = if (isRightSplit) uiState.splitSecondColor else uiState.inkColor
                                        snapAnchorScreen = screenPos
                                        activeSnap = null
                                        activeStrokePoints.clear()
                                        activeStrokePoints.add(StrokePoint(world.x, world.y, 1f))
                                    }
                                    DrawingTool.SHAPE -> {
                                        previewShape = ShapeElement(
                                            kind = uiState.selectedShapeKind,
                                            startX = world.x,
                                            startY = world.y,
                                            endX = world.x,
                                            endY = world.y,
                                            color = uiState.inkColor,
                                            strokeWidth = uiState.strokeWidth,
                                            filled = uiState.shapeFilled,
                                            showDimensions = uiState.showShapeDimensions || uiState.selectedShapeKind.is3D,
                                            unit = uiState.selectedUnit,
                                        )
                                    }
                                    DrawingTool.LASER -> viewModel.appendLaserPoint(world.x, world.y)
                                    DrawingTool.ERASER -> eraseNear(world, page, viewModel)
                                    DrawingTool.SELECT -> {
                                        val hit = findElementAt(world, page)
                                        viewModel.selectElement(hit)
                                    }
                                    else -> Unit
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val world = toWorld(change.position)
                                when (uiState.selectedTool) {
                                    DrawingTool.PEN,
                                    DrawingTool.FOUNTAIN,
                                    DrawingTool.CALLIGRAPHY,
                                    DrawingTool.HIGHLIGHTER,
                                    DrawingTool.CHALK,
                                    DrawingTool.NEON,
                                    DrawingTool.RAINBOW,
                                    DrawingTool.DASHED,
                                    DrawingTool.ARROW_PEN -> {
                                        val anchor = snapAnchorScreen ?: change.position
                                        val snap = (if (uiState.showRuler) InstrumentSnapping.trySnapToRuler(anchor, change.position, rulerState, uiState.selectedUnit) else null)
                                            ?: (if (uiState.showProtractor) InstrumentSnapping.trySnapToProtractor(anchor, change.position, protractorState, uiState.selectedUnit) else null)
                                            ?: (if (uiState.showCompass) InstrumentSnapping.trySnapToCompass(anchor, change.position, compassState) else null)
                                            ?: (if (uiState.showSetSquare) InstrumentSnapping.trySnapToSetSquare(anchor, change.position, setSquareState, uiState.selectedUnit) else null)
                                        if (snap != null) {
                                            activeSnap = snap
                                            activeStrokePoints.clear()
                                            if (snap.kind == SnapKind.PROTRACTOR_ARC || snap.kind == SnapKind.COMPASS) {
                                                InstrumentSnapping.buildArcPoints(
                                                    snap.arcCenter, snap.arcRadius, snap.arcStartRad, snap.arcEndRad,
                                                ).forEach { sp ->
                                                    val wp = toWorld(sp)
                                                    activeStrokePoints.add(StrokePoint(wp.x, wp.y, 1f))
                                                }
                                            } else {
                                                val ws = toWorld(snap.start)
                                                val we = toWorld(snap.end)
                                                activeStrokePoints.add(StrokePoint(ws.x, ws.y, 1f))
                                                activeStrokePoints.add(StrokePoint(we.x, we.y, 1f))
                                            }
                                        } else {
                                            activeSnap = null
                                            activeStrokePoints.add(StrokePoint(world.x, world.y, 1f))
                                        }
                                    }
                                    DrawingTool.MAGIC_SHAPE -> {
                                        activeStrokePoints.add(StrokePoint(world.x, world.y, 1f))
                                    }
                                    DrawingTool.SHAPE -> {
                                        previewShape = previewShape?.copy(endX = world.x, endY = world.y)
                                    }
                                    DrawingTool.LASER -> viewModel.appendLaserPoint(world.x, world.y)
                                    DrawingTool.ERASER -> eraseNear(world, page, viewModel)
                                    DrawingTool.SELECT -> {
                                        uiState.selectedElementId?.let { id ->
                                            viewModel.moveElement(id, dragAmount.x / zoom, dragAmount.y / zoom)
                                        }
                                    }
                                    else -> Unit
                                }
                            },
                            onDragEnd = {
                                when (uiState.selectedTool) {
                                    DrawingTool.PEN,
                                    DrawingTool.FOUNTAIN,
                                    DrawingTool.CALLIGRAPHY,
                                    DrawingTool.HIGHLIGHTER,
                                    DrawingTool.CHALK,
                                    DrawingTool.NEON,
                                    DrawingTool.RAINBOW,
                                    DrawingTool.DASHED,
                                    DrawingTool.ARROW_PEN,
                                    DrawingTool.MAGIC_SHAPE -> {
                                        val snap = activeSnap
                                        if (snap != null && (snap.kind == SnapKind.RULER || snap.kind == SnapKind.SET_SQUARE || snap.kind == SnapKind.PROTRACTOR_BASE || snap.kind == SnapKind.PROTRACTOR_RAY)) {
                                            val ws = toWorld(snap.start)
                                            val we = toWorld(snap.end)
                                            viewModel.addShape(
                                                ShapeElement(
                                                    kind = ShapeKind.LINE,
                                                    startX = ws.x,
                                                    startY = ws.y,
                                                    endX = we.x,
                                                    endY = we.y,
                                                    color = activeStrokeColor,
                                                    strokeWidth = uiState.strokeWidth,
                                                )
                                            )
                                            viewModel.showToast("Snapped: ${snap.label}")
                                        } else if (activeStrokePoints.isNotEmpty()) {
                                            viewModel.commitStroke(
                                                points = activeStrokePoints.toList(),
                                                colorOverride = activeStrokeColor,
                                            )
                                        }
                                        activeStrokePoints.clear()
                                        activeSnap = null
                                        snapAnchorScreen = null
                                    }
                                    DrawingTool.SHAPE -> {
                                        previewShape?.let { viewModel.addShape(it) }
                                        previewShape = null
                                    }
                                    else -> Unit
                                }
                            },
                            onDragCancel = {
                                activeStrokePoints.clear()
                                previewShape = null
                                activeSnap = null
                                snapAnchorScreen = null
                            },
                        )
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawBoardBackground(page.background, page.gridPattern, panOffset, zoom)

                withTransform({
                    translate(panOffset.x, panOffset.y)
                    scale(zoom, zoom, Offset.Zero)
                }) {
                    // Diagram stamps & graphs
                    page.stamps.forEach { stamp ->
                        drawDiagramStamp(stamp, page.background.isDark)
                    }
                    // Vector strokes
                    page.strokes.forEach { stroke ->
                        drawVectorStroke(stroke, ecoMode = uiState.ecoRamMode)
                    }
                    // Active live stroke
                    if (activeStrokePoints.isNotEmpty()) {
                        drawVectorStroke(
                            StrokeElement(
                                tool = uiState.selectedTool,
                                color = activeStrokeColor,
                                strokeWidth = uiState.strokeWidth,
                                points = activeStrokePoints,
                            ),
                            ecoMode = uiState.ecoRamMode,
                        )
                    }
                    // Vector shapes
                    page.shapes.forEach { shape -> drawVectorShape(shape, isDarkBg = page.background.isDark) }
                    previewShape?.let { drawVectorShape(it, isDarkBg = page.background.isDark) }

                    // Fading laser trail
                    drawLaserTrail(uiState.laserPoints, laserNowMs)
                }

                // Split 2-Student Classroom Divider
                if (uiState.splitBoardEnabled) {
                    val midX = size.width / 2f
                    drawLine(
                        color = Color(0xFFD97706).copy(alpha = 0.7f),
                        start = Offset(midX, 0f),
                        end = Offset(midX, size.height),
                        strokeWidth = 3.5f,
                    )
                }

                // Palm Eraser Contact Ring Indicator
                palmIndicatorPos?.let { p ->
                    drawCircle(
                        color = Color(0xFFEF4444).copy(alpha = 0.18f),
                        radius = 52f,
                        center = p,
                    )
                    drawCircle(
                        color = Color(0xFFEF4444).copy(alpha = 0.75f),
                        radius = 52f,
                        center = p,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f),
                    )
                }
            }

            // 2. Inserted RAM-safe RGB_565 images in world coordinates
            page.images.forEach { img ->
                val bmp = remember(img.localPath) { ExportHelper.loadThumbnailBitmap(img.localPath) }
                if (bmp != null) {
                    val sx = panOffset.x + img.x * zoom
                    val sy = panOffset.y + img.y * zoom
                    val isSel = uiState.selectedElementId == img.id
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(sx.roundToInt(), sy.roundToInt()) }
                            .size((img.width * zoom).dp / 2.2f, (img.height * zoom).dp / 2.2f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isSel) 2.5.dp else 1.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            ),
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Inserted board image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // 3. Sticky Notes in world space
            page.stickyNotes.forEach { note ->
                val sx = panOffset.x + note.x * zoom
                val sy = panOffset.y + note.y * zoom
                val isSel = uiState.selectedElementId == note.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(note.color),
                    shadowElevation = if (uiState.ecoRamMode) 1.dp else 4.dp,
                    modifier = Modifier
                        .offset { IntOffset(sx.roundToInt(), sy.roundToInt()) }
                        .width((note.width * zoom / 1.45f).coerceIn(110f, 320f).dp)
                        .border(
                            width = if (isSel) 2.5.dp else 0.dp,
                            color = if (isSel) Color(0xFF0B63CE) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .pointerInput(note.id) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                viewModel.moveElement(note.id, drag.x / zoom, drag.y / zoom)
                            }
                        }
                        .clickable { viewModel.selectElement(note.id) },
                ) {
                    Text(
                        text = note.text,
                        color = Color(0xFF111827),
                        fontSize = (13f * zoom).coerceIn(10f, 20f).sp,
                        lineHeight = (18f * zoom).coerceIn(13f, 26f).sp,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // 4. Text Elements in world space
            page.texts.forEach { tx ->
                val sx = panOffset.x + tx.x * zoom
                val sy = panOffset.y + tx.y * zoom
                val isSel = uiState.selectedElementId == tx.id
                Box(
                    modifier = Modifier
                        .offset { IntOffset(sx.roundToInt(), sy.roundToInt()) }
                        .border(
                            if (isSel) 1.5.dp else 0.dp,
                            if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                            RoundedCornerShape(6.dp),
                        )
                        .pointerInput(tx.id) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                viewModel.moveElement(tx.id, drag.x / zoom, drag.y / zoom)
                            }
                        }
                        .clickable { viewModel.selectElement(tx.id) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = tx.text,
                        color = Color(tx.color),
                        fontSize = (tx.fontSize * 0.52f * zoom).coerceIn(12f, 40f).sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            // 4b. Smart Auto-Sizing Interactive Tables in world space
            page.tables.forEach { table ->
                InteractiveTableView(
                    table = table,
                    panOffset = panOffset,
                    zoom = zoom,
                    selected = uiState.selectedElementId == table.id,
                    onSelect = { viewModel.selectElement(table.id) },
                    onMove = { dx, dy -> viewModel.moveElement(table.id, dx, dy) },
                    onResizeScale = { sc -> viewModel.resizeTableScale(table.id, sc) },
                    onCellChange = { r, c, value -> viewModel.updateTableCell(table.id, r, c, value) },
                    onAddRow = { viewModel.addTableRow(table.id) },
                    onAddCol = { viewModel.addTableCol(table.id) },
                    onRemoveRow = { viewModel.removeTableRow(table.id) },
                    onRemoveCol = { viewModel.removeTableCol(table.id) },
                    onFormatEquations = { viewModel.formatTableEquations(table.id) },
                    onDelete = { viewModel.deleteElementById(elementId = table.id) },
                )
            }
        }

        // Live magnetic instrument snap measurement badge
        activeSnap?.let { snap ->
            val midX = (snap.start.x + snap.end.x) / 2f
            val midY = min(snap.start.y, snap.end.y) - 42f
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp,
                modifier = Modifier.offset { IntOffset((midX - 58f).roundToInt().coerceAtLeast(16), midY.roundToInt().coerceAtLeast(80)) },
            ) {
                Text(
                    text = snap.label,
                    fontFamily = JetBrainsMonoFamily,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        // 5. Interactive Math Instruments Overlays
        if (uiState.showRuler) {
            RulerOverlay(
                state = rulerState,
                onDrawRuledLine = { start, end ->
                    val ws = toWorld(start)
                    val we = toWorld(end)
                    viewModel.addShape(
                        ShapeElement(
                            kind = ShapeKind.LINE,
                            startX = ws.x,
                            startY = ws.y,
                            endX = we.x,
                            endY = we.y,
                            color = uiState.inkColor,
                            strokeWidth = uiState.strokeWidth,
                        )
                    )
                },
                onClose = { viewModel.toggleRuler() },
            )
        }
        if (uiState.showProtractor) {
            ProtractorOverlay(
                state = protractorState,
                onDrawAngleRay = { start, end, deg ->
                    val ws = toWorld(start)
                    val we = toWorld(end)
                    viewModel.addShape(
                        ShapeElement(
                            kind = ShapeKind.LINE,
                            startX = ws.x,
                            startY = ws.y,
                            endX = we.x,
                            endY = we.y,
                            color = uiState.inkColor,
                            strokeWidth = uiState.strokeWidth,
                        )
                    )
                    viewModel.showToast("Drew ${deg.roundToInt()}° ray")
                },
                onClose = { viewModel.toggleProtractor() },
            )
        }
        if (uiState.showCompass) {
            CompassOverlay(
                state = compassState,
                onStampCircle = { center, radius ->
                    val wc = toWorld(center)
                    val wr = radius / zoom
                    viewModel.addShape(
                        ShapeElement(
                            kind = ShapeKind.CIRCLE,
                            startX = wc.x - wr,
                            startY = wc.y - wr,
                            endX = wc.x + wr,
                            endY = wc.y + wr,
                            color = uiState.inkColor,
                            strokeWidth = uiState.strokeWidth,
                        )
                    )
                },
                onClose = { viewModel.toggleCompass() },
            )
        }
        if (uiState.showSetSquare) {
            SetSquareOverlay(
                state = setSquareState,
                onClose = { viewModel.toggleSetSquare() },
            )
        }
        if (uiState.magnifierEnabled) {
            MagnifierOverlay(
                page = page,
                panOffset = panOffset,
                boardZoom = zoom,
                ecoRamMode = uiState.ecoRamMode,
                laserPoints = uiState.laserPoints,
                laserNowMs = laserNowMs,
                onClose = { viewModel.toggleMagnifier() },
            )
        }
        if (uiState.scoreboardEnabled) {
            ScoreboardOverlay(onClose = { viewModel.toggleScoreboard() })
        }
        if (uiState.floatingTimerEnabled) {
            FloatingTimerStopwatchOverlay(
                timer = uiState.timer,
                onSetTimerPreset = { viewModel.setTimerPreset(it) },
                onToggleTimer = { viewModel.toggleTimer() },
                onClose = { viewModel.toggleFloatingTimer() },
            )
        }
        if (uiState.spotlightEnabled) {
            SpotlightOverlay(
                initialX = uiState.spotlightX,
                initialY = uiState.spotlightY,
                onMove = { x, y -> viewModel.updateSpotlightPos(x, y) },
                onClose = { viewModel.toggleSpotlight() },
            )
        }
        if (uiState.curtainEnabled) {
            ScreenCurtainOverlay(onClose = { viewModel.toggleCurtain() })
        }

        // Split board student badges
        if (uiState.splitBoardEnabled) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(shape = CircleShape, color = Color(uiState.inkColor).copy(alpha = 0.85f)) {
                    Text("Student A", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
                Surface(shape = CircleShape, color = Color(uiState.splitSecondColor).copy(alpha = 0.85f)) {
                    Text("Student B", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
        }

        // Selected Element Floating Action Pill (with Format Equation button for text)
        uiState.selectedElementId?.let { selId ->
            val isTextSelected = page.texts.any { it.id == selId }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 68.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                ) {
                    Icon(Icons.Rounded.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Drag to move", style = MaterialTheme.typography.labelLarge)
                    if (isTextSelected) {
                        IconButton(onClick = { viewModel.formatTextElementAsEquation(selId) }) {
                            Icon(Icons.Rounded.Functions, contentDescription = "Format as equation", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = { viewModel.deleteElementById(elementId = selId) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = { viewModel.selectElement(null) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Deselect")
                    }
                }
            }
        }

        // 6. Floating Top Bar
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            shadowElevation = if (uiState.ecoRamMode) 1.dp else 4.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                IconButton(onClick = onBackHome, modifier = Modifier.testTag("canvas_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Boards")
                }
                Text(
                    text = uiState.activeBoard?.title ?: "Board",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    modifier = Modifier.padding(end = 6.dp),
                )
                // Undo / Redo
                IconButton(onClick = { viewModel.undo() }, enabled = uiState.canUndo) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(onClick = { viewModel.redo() }, enabled = uiState.canRedo) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                }
                // Zoom indicator / reset
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.clickable { viewModel.requestZoomReset() },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Reset zoom", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("${(zoom * 100).toInt()}%", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.width(4.dp))
                // Multi-page controls
                IconButton(
                    onClick = { viewModel.switchPage(uiState.activePageIndex - 1) },
                    enabled = uiState.activePageIndex > 0,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous page")
                }
                Text(
                    text = "${uiState.activePageIndex + 1}/${uiState.pages.size}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
                IconButton(
                    onClick = { viewModel.switchPage(uiState.activePageIndex + 1) },
                    enabled = uiState.activePageIndex < uiState.pages.lastIndex,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next page")
                }
                IconButton(onClick = { viewModel.addPage() }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add new page")
                }
                // Running timer badge if active
                if (uiState.timer.running || uiState.timer.secondsRemaining != uiState.timer.totalSeconds) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.clickable { showClassroomDialog = true },
                    ) {
                        val m = uiState.timer.secondsRemaining / 60
                        val s = uiState.timer.secondsRemaining % 60
                        Text(
                            text = String.format(java.util.Locale.US, "%02d:%02d", m, s),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                WifiStatusPill(wifiState = wifiState, onClick = onOpenWifiHub, modifier = Modifier.padding(horizontal = 4.dp))
                IconButton(onClick = { showBgDialog = true }) {
                    Icon(Icons.Rounded.GridOn, contentDescription = "Canvas surface & grid")
                }
                IconButton(onClick = {
                    val ok = ExportHelper.exportPageAndShare(context, uiState.activeBoard?.title ?: "BoardSync", page)
                    if (!ok) viewModel.showToast("Export failed")
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = "Export & share PNG")
                }
                IconButton(onClick = { showClearConfirm = true }) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = "Clear page", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        // 7. Floating Bottom Instrument Dock
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 8.dp,
            shadowElevation = if (uiState.ecoRamMode) 2.dp else 6.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                // Ink color + width swatch
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { showColorDialog = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(uiState.inkColor))
                            .border(2.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                }

                DockToolButton("Pen", Icons.Rounded.Edit, uiState.selectedTool == DrawingTool.PEN) {
                    viewModel.selectTool(DrawingTool.PEN)
                }
                DockToolButton("Fountain", Icons.Rounded.Create, uiState.selectedTool == DrawingTool.FOUNTAIN) {
                    viewModel.selectTool(DrawingTool.FOUNTAIN)
                }
                DockToolButton("Brush", Icons.Rounded.Brush, uiState.selectedTool == DrawingTool.CALLIGRAPHY) {
                    viewModel.selectTool(DrawingTool.CALLIGRAPHY)
                }
                DockToolButton("Marker", Icons.Rounded.BorderColor, uiState.selectedTool == DrawingTool.HIGHLIGHTER) {
                    viewModel.selectTool(DrawingTool.HIGHLIGHTER)
                }
                DockToolButton("Chalk", Icons.Rounded.AutoFixHigh, uiState.selectedTool == DrawingTool.CHALK) {
                    viewModel.selectTool(DrawingTool.CHALK)
                }
                DockToolButton("Neon", Icons.Rounded.ElectricBolt, uiState.selectedTool == DrawingTool.NEON) {
                    viewModel.selectTool(DrawingTool.NEON)
                }
                DockToolButton("Rainbow", Icons.Rounded.Palette, uiState.selectedTool == DrawingTool.RAINBOW) {
                    viewModel.selectTool(DrawingTool.RAINBOW)
                }
                DockToolButton("Dashed", Icons.Rounded.HorizontalRule, uiState.selectedTool == DrawingTool.DASHED) {
                    viewModel.selectTool(DrawingTool.DASHED)
                }
                DockToolButton("Arrow", Icons.Rounded.TrendingUp, uiState.selectedTool == DrawingTool.ARROW_PEN) {
                    viewModel.selectTool(DrawingTool.ARROW_PEN)
                }
                DockToolButton("Magic", Icons.Rounded.AutoGraph, uiState.selectedTool == DrawingTool.MAGIC_SHAPE) {
                    viewModel.selectTool(DrawingTool.MAGIC_SHAPE)
                }
                DockToolButton("Search", Icons.Rounded.ImageSearch, showSearchPenDialog, accent = true) {
                    showSearchPenDialog = true
                }
                DockToolButton("Eraser", Icons.Rounded.CleaningServices, uiState.selectedTool == DrawingTool.ERASER) {
                    viewModel.selectTool(DrawingTool.ERASER)
                }
                DockToolButton("Select", Icons.Rounded.TouchApp, uiState.selectedTool == DrawingTool.SELECT) {
                    viewModel.selectTool(DrawingTool.SELECT)
                }
                DockToolButton("Pan", Icons.Rounded.PanTool, uiState.selectedTool == DrawingTool.HAND_PAN) {
                    viewModel.selectTool(DrawingTool.HAND_PAN)
                }
                DockToolButton("Laser", Icons.Rounded.Highlight, uiState.selectedTool == DrawingTool.LASER) {
                    viewModel.selectTool(DrawingTool.LASER)
                }
                DockToolButton("Shapes", Icons.Rounded.Category, uiState.selectedTool == DrawingTool.SHAPE) {
                    showShapeDialog = true
                }
                DockToolButton("Note", Icons.Rounded.StickyNote2, false) {
                    showStickyDialog = true
                }
                DockToolButton("Table", Icons.Rounded.TableChart, showTableDialog) {
                    showTableDialog = true
                }
                DockToolButton("Text/Eq", Icons.Rounded.TextFields, false) {
                    showTextDialog = true
                }
                DockToolButton("Image", Icons.Rounded.AddPhotoAlternate, false) {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                DockToolButton("Lab", Icons.Rounded.Science, false, accent = true) {
                    showMathLab = true
                }
                DockToolButton("Class", Icons.Rounded.School, false) {
                    showClassroomDialog = true
                }
            }
        }
    }

    // Dialogs
    if (showColorDialog) {
        ColorStrokeDialog(
            selectedColor = uiState.inkColor,
            strokeWidth = uiState.strokeWidth,
            onColorSelected = { viewModel.setInkColor(it) },
            onStrokeWidthChanged = { viewModel.setStrokeWidth(it) },
            onDismiss = { showColorDialog = false },
        )
    }
    if (showShapeDialog) {
        ShapePickerDialog(
            selectedKind = uiState.selectedShapeKind,
            selectedUnit = uiState.selectedUnit,
            showDimensions = uiState.showShapeDimensions,
            filled = uiState.shapeFilled,
            onSelectKind = { viewModel.selectShapeKind(it) },
            onSelectUnit = { viewModel.setMeasureUnit(it) },
            onToggleDimensions = { viewModel.toggleShowShapeDimensions() },
            onToggleFilled = { viewModel.toggleShapeFilled() },
            onDismiss = { showShapeDialog = false },
        )
    }
    if (showSearchPenDialog) {
        SearchPenDialog(
            onSelectImage = { result -> viewModel.insertSearchedImage(result) },
            onDismiss = { showSearchPenDialog = false },
        )
    }
    if (showBgDialog) {
        BoardBackgroundDialog(
            currentBg = page.background,
            currentPattern = page.gridPattern,
            onSelectBg = { viewModel.setBackground(it) },
            onSelectPattern = { viewModel.setGridPattern(it) },
            onDismiss = { showBgDialog = false },
        )
    }
    if (showStickyDialog) {
        StickyNoteEditorDialog(
            onCreate = { txt, col -> viewModel.addStickyNote(txt, col) },
            onDismiss = { showStickyDialog = false },
        )
    }
    if (showTableDialog) {
        CreateTableDialog(
            borderColor = uiState.inkColor,
            onCreateTable = { r, c, hdr, col -> viewModel.addTable(r, c, hdr, col) },
            onDismiss = { showTableDialog = false },
        )
    }
    if (showTextDialog) {
        TextInputDialog(
            onAddText = { txt, sz -> viewModel.addTextElement(txt, fontSize = sz) },
            onDismiss = { showTextDialog = false },
        )
    }
    if (showMathLab) {
        MathScienceToolkitDialog(
            currentInkColor = uiState.inkColor,
            selectedUnit = uiState.selectedUnit,
            onSelectUnit = { viewModel.setMeasureUnit(it) },
            onInsertShape = { viewModel.addShape(it) },
            onInsertStamp = { viewModel.addStamp(it) },
            onInsertFormulaText = { viewModel.addTextElement(it, fontSize = 30f) },
            onToggleRuler = { viewModel.toggleRuler() },
            onToggleProtractor = { viewModel.toggleProtractor() },
            onToggleCompass = { viewModel.toggleCompass() },
            onToggleSetSquare = { viewModel.toggleSetSquare() },
            onDismiss = { showMathLab = false },
        )
    }
    if (showClassroomDialog) {
        ClassroomToolsDialog(
            timer = uiState.timer,
            spotlightEnabled = uiState.spotlightEnabled,
            curtainEnabled = uiState.curtainEnabled,
            magnifierEnabled = uiState.magnifierEnabled,
            scoreboardEnabled = uiState.scoreboardEnabled,
            floatingTimerEnabled = uiState.floatingTimerEnabled,
            palmEraseEnabled = uiState.palmEraseEnabled,
            splitBoardEnabled = uiState.splitBoardEnabled,
            onSetTimerPreset = { viewModel.setTimerPreset(it) },
            onToggleTimer = { viewModel.toggleTimer() },
            onToggleSpotlight = { viewModel.toggleSpotlight() },
            onToggleCurtain = { viewModel.toggleCurtain() },
            onToggleMagnifier = { viewModel.toggleMagnifier() },
            onToggleScoreboard = { viewModel.toggleScoreboard() },
            onToggleFloatingTimer = { viewModel.toggleFloatingTimer() },
            onTogglePalmErase = { viewModel.togglePalmErase() },
            onToggleSplitBoard = { viewModel.toggleSplitBoard() },
            onOpenDice3D = { showDice3DDialog = true },
            onOpenNameSpinner = { showNameSpinnerDialog = true },
            onOpenScience3D = { showScience3DDialog = true },
            onDismiss = { showClassroomDialog = false },
        )
    }
    if (showDice3DDialog) {
        Dice3DDialog(
            onStampResult = { res -> viewModel.addTextElement(res, fontSize = 30f) },
            onDismiss = { showDice3DDialog = false },
        )
    }
    if (showNameSpinnerDialog) {
        NameSpinnerDialog(
            onPickWinner = { res -> viewModel.addTextElement(res, fontSize = 32f) },
            onDismiss = { showNameSpinnerDialog = false },
        )
    }
    if (showScience3DDialog) {
        Science3DModelsDialog(
            onStampInfo = { info -> viewModel.addStickyNote(info, 0xFFBFDBFE) },
            onDismiss = { showScience3DDialog = false },
        )
    }
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear this page?") },
            text = { Text("All strokes, shapes, notes, and diagrams on page ${uiState.activePageIndex + 1} will be cleared. You can Undo right after.") },
            confirmButton = {
                Button(onClick = { viewModel.clearActivePage(); showClearConfirm = false }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DockToolButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        accent -> MaterialTheme.colorScheme.tertiaryContainer
        else -> Color.Transparent
    }
    val fg = when {
        selected -> MaterialTheme.colorScheme.primary
        accent -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(21.dp))
        Text(label, fontSize = 10.sp, color = fg, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

private fun eraseNear(
    world: Offset,
    page: com.example.data.BoardPageData,
    viewModel: BoardSyncViewModel,
    hitRadius: Float = 26f,
) {
    for (s in page.strokes.asReversed()) {
        for (i in 0 until s.points.size) {
            val p = s.points[i]
            val d = (world - Offset(p.x, p.y)).getDistance()
            if (d <= max(hitRadius, s.strokeWidth)) {
                viewModel.deleteElementById(elementId = s.id)
                return
            }
            if (i > 0) {
                val prev = s.points[i - 1]
                if (distanceToSegment(world, Offset(prev.x, prev.y), Offset(p.x, p.y)) <= max(hitRadius, s.strokeWidth)) {
                    viewModel.deleteElementById(elementId = s.id)
                    return
                }
            }
        }
    }
    for (sh in page.shapes.asReversed()) {
        val l = min(sh.startX, sh.endX) - 14f
        val r = max(sh.startX, sh.endX) + 14f
        val t = min(sh.startY, sh.endY) - 14f
        val b = max(sh.startY, sh.endY) + 14f
        if (world.x in l..r && world.y in t..b) {
            viewModel.deleteElementById(elementId = sh.id)
            return
        }
    }
    for (st in page.stamps.asReversed()) {
        if (world.x in st.x..(st.x + st.width) && world.y in st.y..(st.y + st.height)) {
            viewModel.deleteElementById(elementId = st.id)
            return
        }
    }
}

private fun findElementAt(world: Offset, page: com.example.data.BoardPageData): String? {
    page.stickyNotes.asReversed().firstOrNull {
        world.x in it.x..(it.x + it.width) && world.y in it.y..(it.y + it.height)
    }?.let { return it.id }

    page.stamps.asReversed().firstOrNull {
        world.x in it.x..(it.x + it.width) && world.y in it.y..(it.y + it.height)
    }?.let { return it.id }

    page.images.asReversed().firstOrNull {
        world.x in it.x..(it.x + it.width) && world.y in it.y..(it.y + it.height)
    }?.let { return it.id }

    page.shapes.asReversed().firstOrNull {
        val l = min(it.startX, it.endX) - 16f
        val r = max(it.startX, it.endX) + 16f
        val t = min(it.startY, it.endY) - 16f
        val b = max(it.startY, it.endY) + 16f
        world.x in l..r && world.y in t..b
    }?.let { return it.id }

    page.strokes.asReversed().firstOrNull { s ->
        s.points.any { p -> abs(p.x - world.x) < 28f && abs(p.y - world.y) < 28f }
    }?.let { return it.id }

    return null
}
