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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ZoomIn
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInteropFilter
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DrawingTool
import com.example.data.ShapeElement
import com.example.data.ShapeKind
import com.example.data.StrokeElement
import com.example.data.StrokePoint
import com.example.data.TextbookDiagram
import com.example.data.TextbookDiagramCatalog
import com.example.data.distanceToSegment
import com.example.network.WifiSyncState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import com.example.ui.canvas.StylusHoverState
import com.example.ui.canvas.StylusInputHelper
import com.example.ui.canvas.drawBoardBackground
import com.example.ui.canvas.drawDiagramStamp
import com.example.ui.canvas.drawLaserTrail
import com.example.ui.canvas.drawVectorShape
import com.example.ui.canvas.drawVectorStroke
import com.example.ui.components.BoardBackgroundDialog
import com.example.ui.components.ClassroomToolsDialog
import com.example.ui.components.CompactColorPopup
import com.example.ui.components.CompactEraserPopup
import com.example.ui.components.CompactPenPopup
import com.example.ui.components.CompactShapesPopup
import com.example.ui.components.CompactToolsPopup
import com.example.ui.components.CreateTableDialog
import com.example.ui.components.Dice3DDialog
import com.example.ui.components.DockPopupType
import com.example.ui.components.FloatingTimerStopwatchOverlay
import com.example.ui.components.InteractiveTableView
import com.example.ui.components.MathScienceToolkitDialog
import com.example.ui.components.NameSpinnerDialog
import com.example.ui.components.ScoreboardOverlay
import com.example.ui.components.SearchPenDialog
import com.example.ui.components.StickyNoteEditorDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.components.WifiStatusPill
import com.example.ui.components.isPenTool
import com.example.ui.components.penToolIcon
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

    // Palm erase & Samsung S Pen live state
    var isPalmErasing by remember { mutableStateOf(false) }
    var palmIndicatorPos by remember { mutableStateOf<Offset?>(null) }
    var stylusHover by remember { mutableStateOf<StylusHoverState?>(null) }
    var stylusEraserPos by remember { mutableStateOf<Offset?>(null) }
    var activePointerId by remember { mutableIntStateOf(MotionEvent.INVALID_POINTER_ID) }
    var activeIsStylus by remember { mutableStateOf(false) }
    var activeStylusErasing by remember { mutableStateOf(false) }
    var isStylusDown by remember { mutableStateOf(false) }
    var isStylusHovering by remember { mutableStateOf(false) }
    var lastStylusActiveMs by remember { mutableLongStateOf(0L) }
    var lastSelectDragScreen by remember { mutableStateOf<Offset?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val hostView = LocalView.current
    val latestUiState by rememberUpdatedState(uiState)
    val latestPage by rememberUpdatedState(page)
    val latestPan by rememberUpdatedState(panOffset)
    val latestZoom by rememberUpdatedState(zoom)

    var activePopup by remember { mutableStateOf(DockPopupType.NONE) }
    BackHandler(enabled = activePopup != DockPopupType.NONE) { activePopup = DockPopupType.NONE }

    var showBgDialog by remember { mutableStateOf(false) }
    var showStickyDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showTableDialog by remember { mutableStateOf(false) }
    var showMathLab by remember { mutableStateOf(false) }
    var showClassroomDialog by remember { mutableStateOf(false) }
    var showSearchPenDialog by remember { mutableStateOf(false) }
    var searchPenInitialTab by remember { mutableStateOf(0) }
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

    fun toWorld(screenPos: Offset): Offset = (screenPos - latestPan) / latestZoom

    fun clearTransientStroke() {
        activeStrokePoints.clear()
        previewShape = null
        activeSnap = null
        snapAnchorScreen = null
        lastSelectDragScreen = null
    }

    fun isStrokePenTool(tool: DrawingTool): Boolean = when (tool) {
        DrawingTool.PEN,
        DrawingTool.FOUNTAIN,
        DrawingTool.CALLIGRAPHY,
        DrawingTool.HIGHLIGHTER,
        DrawingTool.CHALK,
        DrawingTool.NEON,
        DrawingTool.RAINBOW,
        DrawingTool.DASHED,
        DrawingTool.ARROW_PEN -> true
        else -> false
    }

    fun startStrokeOrTool(
        screenPos: Offset,
        pressureFactor: Float,
        isEraserOverride: Boolean,
    ) {
        val st = latestUiState
        val world = toWorld(screenPos)
        if (isEraserOverride) {
            clearTransientStroke()
            stylusEraserPos = screenPos
            eraseNear(world, latestPage, viewModel, hitRadius = 30f)
            return
        }
        when {
            isStrokePenTool(st.selectedTool) || st.selectedTool == DrawingTool.MAGIC_SHAPE -> {
                val isRightSplit = st.splitBoardEnabled && canvasSize.width > 0 && screenPos.x > canvasSize.width / 2f
                activeStrokeColor = if (isRightSplit) st.splitSecondColor else st.inkColor
                snapAnchorScreen = screenPos
                activeSnap = null
                activeStrokePoints.clear()
                activeStrokePoints.add(StrokePoint(world.x, world.y, pressureFactor))
            }
            st.selectedTool == DrawingTool.SHAPE -> {
                previewShape = ShapeElement(
                    kind = st.selectedShapeKind,
                    startX = world.x,
                    startY = world.y,
                    endX = world.x,
                    endY = world.y,
                    color = st.inkColor,
                    strokeWidth = st.strokeWidth,
                    filled = st.shapeFilled,
                    showDimensions = st.showShapeDimensions || st.selectedShapeKind.is3D,
                    unit = st.selectedUnit,
                )
            }
            st.selectedTool == DrawingTool.LASER -> viewModel.appendLaserPoint(world.x, world.y)
            st.selectedTool == DrawingTool.ERASER -> {
                stylusEraserPos = screenPos
                eraseNear(world, latestPage, viewModel)
            }
            st.selectedTool == DrawingTool.SELECT -> {
                val hit = findElementAt(world, latestPage)
                viewModel.selectElement(hit)
                lastSelectDragScreen = screenPos
            }
            else -> Unit
        }
    }

    fun appendStrokeOrTool(
        screenPos: Offset,
        pressureFactor: Float,
        isEraserOverride: Boolean,
    ) {
        val st = latestUiState
        val world = toWorld(screenPos)
        if (isEraserOverride) {
            stylusEraserPos = screenPos
            eraseNear(world, latestPage, viewModel, hitRadius = 30f)
            return
        }
        when {
            isStrokePenTool(st.selectedTool) -> {
                val anchor = snapAnchorScreen ?: screenPos
                val snap = (if (st.showRuler) InstrumentSnapping.trySnapToRuler(anchor, screenPos, rulerState, st.selectedUnit) else null)
                    ?: (if (st.showProtractor) InstrumentSnapping.trySnapToProtractor(anchor, screenPos, protractorState, st.selectedUnit) else null)
                    ?: (if (st.showCompass) InstrumentSnapping.trySnapToCompass(anchor, screenPos, compassState) else null)
                    ?: (if (st.showSetSquare) InstrumentSnapping.trySnapToSetSquare(anchor, screenPos, setSquareState, st.selectedUnit) else null)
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
                    val last = activeStrokePoints.lastOrNull()
                    val minDistSq = if (st.ecoRamMode) 12f else 3.2f
                    if (last == null || (world.x - last.x) * (world.x - last.x) + (world.y - last.y) * (world.y - last.y) >= minDistSq) {
                        activeStrokePoints.add(StrokePoint(world.x, world.y, pressureFactor))
                    }
                }
            }
            st.selectedTool == DrawingTool.MAGIC_SHAPE -> {
                val last = activeStrokePoints.lastOrNull()
                if (last == null || (world.x - last.x) * (world.x - last.x) + (world.y - last.y) * (world.y - last.y) >= 4.5f) {
                    activeStrokePoints.add(StrokePoint(world.x, world.y, pressureFactor))
                }
            }
            st.selectedTool == DrawingTool.SHAPE -> {
                previewShape = previewShape?.copy(endX = world.x, endY = world.y)
            }
            st.selectedTool == DrawingTool.LASER -> viewModel.appendLaserPoint(world.x, world.y)
            st.selectedTool == DrawingTool.ERASER -> {
                stylusEraserPos = screenPos
                eraseNear(world, latestPage, viewModel)
            }
            st.selectedTool == DrawingTool.SELECT -> {
                val prev = lastSelectDragScreen
                if (prev != null) {
                    val drag = screenPos - prev
                    lastSelectDragScreen = screenPos
                    st.selectedElementId?.let { id ->
                        viewModel.moveElement(id, drag.x / latestZoom, drag.y / latestZoom)
                    }
                } else {
                    lastSelectDragScreen = screenPos
                }
            }
            else -> Unit
        }
    }

    fun finishStrokeOrTool(isEraserOverride: Boolean) {
        val st = latestUiState
        if (isEraserOverride) {
            clearTransientStroke()
            stylusEraserPos = null
            return
        }
        when {
            isStrokePenTool(st.selectedTool) || st.selectedTool == DrawingTool.MAGIC_SHAPE -> {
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
                            strokeWidth = st.strokeWidth,
                        )
                    )
                    viewModel.showToast("Snapped: ${snap.label}")
                } else if (activeStrokePoints.isNotEmpty()) {
                    viewModel.commitStroke(
                        points = activeStrokePoints.toList(),
                        colorOverride = activeStrokeColor,
                    )
                }
                clearTransientStroke()
            }
            st.selectedTool == DrawingTool.SHAPE -> {
                previewShape?.let { viewModel.addShape(it) }
                previewShape = null
            }
            st.selectedTool == DrawingTool.ERASER -> stylusEraserPos = null
            st.selectedTool == DrawingTool.SELECT -> lastSelectDragScreen = null
            else -> Unit
        }
    }

    fun pressureForStylus(event: MotionEvent, idx: Int, historicalIdx: Int = -1): Float {
        val st = latestUiState
        val useTilt = st.selectedTool == DrawingTool.CALLIGRAPHY || st.selectedTool == DrawingTool.CHALK
        val rawP = if (historicalIdx >= 0) event.getHistoricalPressure(idx, historicalIdx) else event.getPressure(idx)
        val tilt = if (useTilt) {
            runCatching {
                if (historicalIdx >= 0) {
                    event.getHistoricalAxisValue(MotionEvent.AXIS_TILT, idx, historicalIdx)
                } else {
                    event.getAxisValue(MotionEvent.AXIS_TILT, idx)
                }
            }.getOrDefault(0f)
        } else 0f
        return StylusInputHelper.normalizeStylusPressure(rawP, tilt, useTiltBoost = useTilt)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(page.background.colorLong))) {
        // 1. Main Low-Latency Vector Canvas (native Samsung S Pen + smart palm rejection + palm erase)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                // Passive hover observer for S Pen hover cursor & pre-touch palm rejection
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val pe = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = pe.changes.firstOrNull {
                                it.type == PointerType.Stylus || it.type == PointerType.Eraser
                            } ?: continue
                            val nowMs = SystemClock.uptimeMillis()
                            when (pe.type) {
                                PointerEventType.Enter, PointerEventType.Move -> {
                                    lastStylusActiveMs = nowMs
                                    if (!ch.pressed) {
                                        isStylusHovering = true
                                        val btnErase = ch.type == PointerType.Eraser ||
                                            pe.buttons.isSecondaryPressed ||
                                            pe.buttons.isTertiaryPressed
                                        stylusHover = StylusHoverState(position = ch.position, isEraser = btnErase)
                                    } else {
                                        stylusHover = null
                                    }
                                }
                                PointerEventType.Exit -> {
                                    isStylusHovering = false
                                    stylusHover = null
                                }
                                PointerEventType.Press -> {
                                    isStylusHovering = false
                                    stylusHover = null
                                    lastStylusActiveMs = nowMs
                                }
                                else -> Unit
                            }
                        }
                    }
                }
                .pointerInteropFilter { event ->
                    val st = latestUiState
                    if (st.selectedTool == DrawingTool.HAND_PAN) {
                        stylusEraserPos = null
                        return@pointerInteropFilter false
                    }

                    val nowMs = SystemClock.uptimeMillis()
                    val action = event.actionMasked
                    val actionIdx = event.actionIndex
                    val stylusIdx = StylusInputHelper.findStylusPointerIndex(event)

                    // ---- A. Samsung S Pen / Active Stylus Path (highest priority, zero touch slop) ----
                    if (stylusIdx >= 0) {
                        lastStylusActiveMs = nowMs
                        stylusHover = null
                        val stylusPtrId = event.getPointerId(stylusIdx)
                        val eraserPressed = StylusInputHelper.isStylusEraserActive(event, stylusIdx)

                        // If a resting palm/finger started a gesture before the S Pen landed, cancel it immediately.
                        if (!activeIsStylus && activePointerId != MotionEvent.INVALID_POINTER_ID || isPalmErasing) {
                            isPalmErasing = false
                            palmIndicatorPos = null
                            clearTransientStroke()
                            activePointerId = MotionEvent.INVALID_POINTER_ID
                        }

                        when (action) {
                            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                                if (action == MotionEvent.ACTION_DOWN || actionIdx == stylusIdx) {
                                    runCatching { hostView.requestUnbufferedDispatch(event) }
                                    isStylusDown = true
                                    activeIsStylus = true
                                    activePointerId = stylusPtrId
                                    activeStylusErasing = eraserPressed
                                    val pos = Offset(event.getX(stylusIdx), event.getY(stylusIdx))
                                    val pFactor = pressureForStylus(event, stylusIdx)
                                    startStrokeOrTool(pos, pFactor, isEraserOverride = eraserPressed)
                                }
                                return@pointerInteropFilter true
                            }
                            MotionEvent.ACTION_MOVE -> {
                                if (!activeIsStylus || activePointerId != stylusPtrId) {
                                    activeIsStylus = true
                                    activePointerId = stylusPtrId
                                    activeStylusErasing = eraserPressed
                                    val pos = Offset(event.getX(stylusIdx), event.getY(stylusIdx))
                                    startStrokeOrTool(pos, pressureForStylus(event, stylusIdx), eraserPressed)
                                    return@pointerInteropFilter true
                                }
                                // Support toggling side button cleanly mid-stroke
                                if (eraserPressed != activeStylusErasing) {
                                    if (eraserPressed) {
                                        clearTransientStroke()
                                        activeStylusErasing = true
                                    } else {
                                        activeStylusErasing = false
                                        stylusEraserPos = null
                                        val pos = Offset(event.getX(stylusIdx), event.getY(stylusIdx))
                                        startStrokeOrTool(pos, pressureForStylus(event, stylusIdx), false)
                                        return@pointerInteropFilter true
                                    }
                                }
                                // Full 240Hz+ historical batching for silky S Pen curves
                                val hCount = event.historySize
                                for (h in 0 until hCount) {
                                    val hPos = Offset(event.getHistoricalX(stylusIdx, h), event.getHistoricalY(stylusIdx, h))
                                    val hPress = pressureForStylus(event, stylusIdx, historicalIdx = h)
                                    appendStrokeOrTool(hPos, hPress, isEraserOverride = activeStylusErasing)
                                }
                                val pos = Offset(event.getX(stylusIdx), event.getY(stylusIdx))
                                appendStrokeOrTool(pos, pressureForStylus(event, stylusIdx), isEraserOverride = activeStylusErasing)
                                return@pointerInteropFilter true
                            }
                            MotionEvent.ACTION_POINTER_UP -> {
                                if (event.getPointerId(actionIdx) == stylusPtrId) {
                                    val wasEraser = activeStylusErasing
                                    isStylusDown = false
                                    activeIsStylus = false
                                    activeStylusErasing = false
                                    activePointerId = MotionEvent.INVALID_POINTER_ID
                                    stylusEraserPos = null
                                    finishStrokeOrTool(isEraserOverride = wasEraser)
                                }
                                return@pointerInteropFilter true
                            }
                            MotionEvent.ACTION_UP -> {
                                val wasEraser = activeStylusErasing
                                isStylusDown = false
                                activeIsStylus = false
                                activeStylusErasing = false
                                activePointerId = MotionEvent.INVALID_POINTER_ID
                                stylusEraserPos = null
                                finishStrokeOrTool(isEraserOverride = wasEraser)
                                return@pointerInteropFilter true
                            }
                            MotionEvent.ACTION_CANCEL -> {
                                isStylusDown = false
                                activeIsStylus = false
                                activeStylusErasing = false
                                activePointerId = MotionEvent.INVALID_POINTER_ID
                                stylusEraserPos = null
                                clearTransientStroke()
                                return@pointerInteropFilter true
                            }
                        }
                        return@pointerInteropFilter true
                    }

                    // ---- B. Finger / Palm Path (with smart S Pen palm rejection) ----
                    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                        val handled = isPalmErasing || (!activeIsStylus && activePointerId != MotionEvent.INVALID_POINTER_ID)
                        if (isPalmErasing) {
                            isPalmErasing = false
                            palmIndicatorPos = null
                        } else if (!activeIsStylus && activePointerId != MotionEvent.INVALID_POINTER_ID) {
                            if (action == MotionEvent.ACTION_CANCEL) clearTransientStroke()
                            else finishStrokeOrTool(isEraserOverride = false)
                        }
                        isStylusDown = false
                        activePointerId = MotionEvent.INVALID_POINTER_ID
                        activeIsStylus = false
                        activeStylusErasing = false
                        stylusEraserPos = null
                        return@pointerInteropFilter handled
                    }

                    // Suppress resting palm / stray fingers while S Pen is writing, hovering, or in cooldown (or Stylus Only mode)
                    if (StylusInputHelper.shouldRejectFingerTouch(
                            nowMs = nowMs,
                            lastStylusActiveMs = lastStylusActiveMs,
                            isStylusHovering = isStylusHovering,
                            isStylusDown = isStylusDown,
                            stylusOnlyMode = st.stylusOnlyMode,
                        )
                    ) {
                        isPalmErasing = false
                        palmIndicatorPos = null
                        return@pointerInteropFilter true
                    }

                    // Palm Erase (only when no S Pen is active/hovering)
                    if (st.palmEraseEnabled) {
                        val sens = st.palmSensitivity
                        var largeTouch = false
                        for (i in 0 until event.pointerCount) {
                            if (event.getSize(i) >= sens.sizeThreshold || event.getTouchMajor(i) >= sens.majorPxThreshold) {
                                largeTouch = true
                                break
                            }
                        }
                        val multiPalm = event.pointerCount >= 3
                        if (largeTouch || multiPalm) {
                            var sumX = 0f
                            var sumY = 0f
                            for (i in 0 until event.pointerCount) {
                                sumX += event.getX(i)
                                sumY += event.getY(i)
                            }
                            val screenPos = Offset(
                                sumX / event.pointerCount.coerceAtLeast(1),
                                sumY / event.pointerCount.coerceAtLeast(1),
                            )
                            isPalmErasing = true
                            palmIndicatorPos = screenPos
                            clearTransientStroke()
                            eraseNear(toWorld(screenPos), latestPage, viewModel, hitRadius = 48f)
                            return@pointerInteropFilter true
                        }
                    }

                    // Normal single-finger drawing when no stylus is near
                    when (action) {
                        MotionEvent.ACTION_DOWN -> {
                            activeIsStylus = false
                            activeStylusErasing = false
                            activePointerId = event.getPointerId(0)
                            startStrokeOrTool(Offset(event.getX(0), event.getY(0)), pressureFactor = 1f, isEraserOverride = false)
                            return@pointerInteropFilter true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (isPalmErasing) return@pointerInteropFilter true
                            val idx = event.findPointerIndex(activePointerId)
                            if (idx >= 0) {
                                for (h in 0 until event.historySize) {
                                    appendStrokeOrTool(
                                        Offset(event.getHistoricalX(idx, h), event.getHistoricalY(idx, h)),
                                        pressureFactor = 1f,
                                        isEraserOverride = false,
                                    )
                                }
                                appendStrokeOrTool(
                                    Offset(event.getX(idx), event.getY(idx)),
                                    pressureFactor = 1f,
                                    isEraserOverride = false,
                                )
                            }
                            return@pointerInteropFilter true
                        }
                        MotionEvent.ACTION_POINTER_UP -> {
                            if (event.getPointerId(actionIdx) == activePointerId) {
                                activePointerId = MotionEvent.INVALID_POINTER_ID
                                finishStrokeOrTool(isEraserOverride = false)
                            }
                            return@pointerInteropFilter true
                        }
                    }
                    true
                }
                .pointerInput(uiState.selectedTool == DrawingTool.HAND_PAN) {
                    if (uiState.selectedTool == DrawingTool.HAND_PAN) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val newZoom = (zoom * gestureZoom).coerceIn(0.45f, 3.2f)
                            zoom = newZoom
                            panOffset += pan
                        }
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
                        if (uiState.selectedElementId == stamp.id) {
                            drawRoundRect(
                                color = Color(0xFF0B63CE),
                                topLeft = Offset(stamp.x - 4f, stamp.y - 4f),
                                size = androidx.compose.ui.geometry.Size(stamp.width + 8f, stamp.height + 8f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f),
                            )
                        }
                    }
                    // Vector strokes
                    page.strokes.forEach { stroke ->
                        drawVectorStroke(stroke, ecoMode = uiState.ecoRamMode)
                        if (uiState.selectedElementId == stroke.id && stroke.points.isNotEmpty()) {
                            val minX = stroke.points.minOf { it.x } - 10f
                            val minY = stroke.points.minOf { it.y } - 10f
                            val maxX = stroke.points.maxOf { it.x } + 10f
                            val maxY = stroke.points.maxOf { it.y } + 10f
                            drawRoundRect(
                                color = Color(0xFF0B63CE),
                                topLeft = Offset(minX, minY),
                                size = androidx.compose.ui.geometry.Size((maxX - minX).coerceAtLeast(16f), (maxY - minY).coerceAtLeast(16f)),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 2.8f,
                                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                ),
                            )
                        }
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
                    page.shapes.forEach { shape ->
                        drawVectorShape(shape, isDarkBg = page.background.isDark)
                        if (uiState.selectedElementId == shape.id) {
                            val l = min(shape.startX, shape.endX) - 8f
                            val t = min(shape.startY, shape.endY) - 8f
                            val r = max(shape.startX, shape.endX) + 8f
                            val b = max(shape.startY, shape.endY) + 8f
                            drawRoundRect(
                                color = Color(0xFF0B63CE),
                                topLeft = Offset(l, t),
                                size = androidx.compose.ui.geometry.Size((r - l).coerceAtLeast(16f), (b - t).coerceAtLeast(16f)),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 2.8f,
                                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                ),
                            )
                        }
                    }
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

                // Active S Pen Eraser / Side-Button Ring Indicator
                stylusEraserPos?.let { p ->
                    drawCircle(
                        color = Color(0xFFEF4444).copy(alpha = 0.16f),
                        radius = 28f,
                        center = p,
                    )
                    drawCircle(
                        color = Color(0xFFEF4444).copy(alpha = 0.85f),
                        radius = 28f,
                        center = p,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.6f),
                    )
                }

                // Samsung S Pen Hover Cursor Preview
                stylusHover?.let { hv ->
                    val eraserCursor = hv.isEraser || uiState.selectedTool == DrawingTool.ERASER
                    if (eraserCursor) {
                        drawCircle(
                            color = Color(0xFFEF4444).copy(alpha = 0.12f),
                            radius = 24f,
                            center = hv.position,
                        )
                        drawCircle(
                            color = Color(0xFFEF4444).copy(alpha = 0.72f),
                            radius = 24f,
                            center = hv.position,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f),
                        )
                    } else {
                        val cursorR = (uiState.strokeWidth * zoom * 0.55f).coerceIn(6f, 26f)
                        val inkCol = Color(uiState.inkColor)
                        drawCircle(
                            color = inkCol.copy(alpha = 0.22f),
                            radius = cursorR,
                            center = hv.position,
                        )
                        drawCircle(
                            color = inkCol.copy(alpha = 0.88f),
                            radius = cursorR,
                            center = hv.position,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8f),
                        )
                        drawCircle(
                            color = inkCol,
                            radius = 2.4f,
                            center = hv.position,
                        )
                    }
                }
            }

            // 2. Inserted images & transparent textbook diagrams in world coordinates (draggable!)
            page.images.forEach { img ->
                val bmp = remember(img.localPath) { ExportHelper.loadThumbnailBitmap(img.localPath, maxSize = 720) }
                if (bmp != null) {
                    val sx = panOffset.x + img.x * zoom
                    val sy = panOffset.y + img.y * zoom
                    val isSel = uiState.selectedElementId == img.id
                    val isDiagram = img.localPath.contains("tb_")
                    val cardBg = when {
                        isDiagram && page.background.isDark -> Color(0xF0F8FAFC)
                        else -> Color.Transparent
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(sx.roundToInt(), sy.roundToInt()) }
                            .size((img.width * zoom).dp / 1.85f, (img.height * zoom).dp / 1.85f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cardBg)
                            .border(
                                width = if (isSel) 2.5.dp else 0.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .pointerInput(img.id, zoom) {
                                detectDragGestures(
                                    onDragStart = { viewModel.selectElement(img.id) },
                                ) { change, drag ->
                                    change.consume()
                                    viewModel.moveElement(img.id, drag.x / zoom, drag.y / zoom)
                                }
                            }
                            .clickable { viewModel.selectElement(img.id) }
                            .padding(if (isDiagram && page.background.isDark) 6.dp else 0.dp),
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = if (isDiagram) "Textbook science diagram" else "Inserted board image",
                            contentScale = ContentScale.Fit,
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
            }
        }

        // Dismiss scrim when any compact dock popup is open
        if (activePopup != DockPopupType.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { activePopup = DockPopupType.NONE },
            )
        }

        // Compact anchored popup directly above bottom dock
        AnimatedVisibility(
            visible = activePopup != DockPopupType.NONE,
            enter = fadeIn() + slideInVertically { it / 4 },
            exit = fadeOut() + slideOutVertically { it / 4 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 86.dp),
        ) {
            when (activePopup) {
                DockPopupType.COLOR -> CompactColorPopup(
                    selectedColor = uiState.inkColor,
                    strokeWidth = uiState.strokeWidth,
                    onColorSelected = { viewModel.setInkColor(it) },
                    onStrokeWidthChanged = { viewModel.setStrokeWidth(it) },
                )
                DockPopupType.PEN -> CompactPenPopup(
                    selectedTool = uiState.selectedTool,
                    selectedColor = uiState.inkColor,
                    strokeWidth = uiState.strokeWidth,
                    onSelectPen = {
                        viewModel.selectTool(it)
                        activePopup = DockPopupType.NONE
                    },
                    onOpenSearchPen = {
                        activePopup = DockPopupType.NONE
                        searchPenInitialTab = 1
                        showSearchPenDialog = true
                    },
                    onColorSelected = { viewModel.setInkColor(it) },
                    onStrokeWidthChanged = { viewModel.setStrokeWidth(it) },
                    stylusOnlyMode = uiState.stylusOnlyMode,
                    onToggleStylusOnly = { viewModel.toggleStylusOnlyMode() },
                )
                DockPopupType.ERASER -> CompactEraserPopup(
                    eraserActive = uiState.selectedTool == DrawingTool.ERASER,
                    palmEraseEnabled = uiState.palmEraseEnabled,
                    palmSensitivity = uiState.palmSensitivity,
                    onSelectEraser = {
                        viewModel.selectTool(DrawingTool.ERASER)
                        activePopup = DockPopupType.NONE
                    },
                    onTogglePalmErase = { viewModel.togglePalmErase() },
                    onSelectPalmSensitivity = { viewModel.setPalmSensitivity(it) },
                    onClearAll = {
                        activePopup = DockPopupType.NONE
                        showClearConfirm = true
                    },
                )
                DockPopupType.SHAPES -> CompactShapesPopup(
                    selectedKind = uiState.selectedShapeKind,
                    selectedUnit = uiState.selectedUnit,
                    showDimensions = uiState.showShapeDimensions,
                    filled = uiState.shapeFilled,
                    onSelectKind = {
                        viewModel.selectShapeKind(it)
                        activePopup = DockPopupType.NONE
                    },
                    onSelectUnit = { viewModel.setMeasureUnit(it) },
                    onToggleDimensions = { viewModel.toggleShowShapeDimensions() },
                    onToggleFilled = { viewModel.toggleShapeFilled() },
                )
                DockPopupType.TOOLS -> CompactToolsPopup(
                    selectedTool = uiState.selectedTool,
                    showRuler = uiState.showRuler,
                    showProtractor = uiState.showProtractor,
                    showCompass = uiState.showCompass,
                    showSetSquare = uiState.showSetSquare,
                    spotlightEnabled = uiState.spotlightEnabled,
                    curtainEnabled = uiState.curtainEnabled,
                    magnifierEnabled = uiState.magnifierEnabled,
                    floatingTimerEnabled = uiState.floatingTimerEnabled,
                    scoreboardEnabled = uiState.scoreboardEnabled,
                    splitBoardEnabled = uiState.splitBoardEnabled,
                    onSelectTool = {
                        viewModel.selectTool(it)
                        activePopup = DockPopupType.NONE
                    },
                    onOpenTable = {
                        activePopup = DockPopupType.NONE
                        showTableDialog = true
                    },
                    onOpenTextEq = {
                        activePopup = DockPopupType.NONE
                        showTextDialog = true
                    },
                    onOpenSticky = {
                        activePopup = DockPopupType.NONE
                        showStickyDialog = true
                    },
                    onOpenImage = {
                        activePopup = DockPopupType.NONE
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onOpenDiagrams = {
                        activePopup = DockPopupType.NONE
                        searchPenInitialTab = 0
                        showSearchPenDialog = true
                    },
                    onToggleRuler = { viewModel.toggleRuler(); activePopup = DockPopupType.NONE },
                    onToggleProtractor = { viewModel.toggleProtractor(); activePopup = DockPopupType.NONE },
                    onToggleCompass = { viewModel.toggleCompass(); activePopup = DockPopupType.NONE },
                    onToggleSetSquare = { viewModel.toggleSetSquare(); activePopup = DockPopupType.NONE },
                    onOpenMathLab = { activePopup = DockPopupType.NONE; showMathLab = true },
                    onToggleSpotlight = { viewModel.toggleSpotlight(); activePopup = DockPopupType.NONE },
                    onToggleCurtain = { viewModel.toggleCurtain(); activePopup = DockPopupType.NONE },
                    onToggleMagnifier = { viewModel.toggleMagnifier(); activePopup = DockPopupType.NONE },
                    onToggleFloatingTimer = { viewModel.toggleFloatingTimer(); activePopup = DockPopupType.NONE },
                    onToggleScoreboard = { viewModel.toggleScoreboard(); activePopup = DockPopupType.NONE },
                    onToggleSplitBoard = { viewModel.toggleSplitBoard() },
                    onOpenDice3D = { activePopup = DockPopupType.NONE; showDice3DDialog = true },
                    onOpenNameSpinner = { activePopup = DockPopupType.NONE; showNameSpinnerDialog = true },
                    onOpenScience3D = { activePopup = DockPopupType.NONE; showScience3DDialog = true },
                    onOpenClassroomDialog = { activePopup = DockPopupType.NONE; showClassroomDialog = true },
                )
                DockPopupType.NONE -> Unit
            }
        }

        // Floating Offline Textbook Diagram Auto-Suggestion Popup while teaching
        AnimatedVisibility(
            visible = uiState.suggestedDiagrams.isNotEmpty() && activePopup == DockPopupType.NONE,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 86.dp, start = 12.dp, end = 12.dp),
        ) {
            DiagramSuggestionPopup(
                queryLabel = uiState.suggestionQueryLabel,
                diagrams = uiState.suggestedDiagrams,
                onImport = { d -> viewModel.insertTextbookDiagram(d) },
                onDismiss = { viewModel.dismissDiagramSuggestions() },
            )
        }

        // 7. Clean Floating Bottom Dock (includes direct Select button!)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 8.dp,
            shadowElevation = if (uiState.ecoRamMode) 2.dp else 6.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                // Ink color + size swatch
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (activePopup == DockPopupType.COLOR) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .clickable {
                            activePopup = if (activePopup == DockPopupType.COLOR) DockPopupType.NONE else DockPopupType.COLOR
                        }
                        .testTag("dock_color_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(uiState.inkColor))
                            .border(2.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                }

                // Select anything (strokes, shapes, images, diagrams, texts, notes, tables, stamps)
                DockToolButton(
                    label = "Select",
                    icon = Icons.Rounded.TouchApp,
                    selected = uiState.selectedTool == DrawingTool.SELECT,
                    tag = "dock_select_button",
                ) {
                    activePopup = DockPopupType.NONE
                    viewModel.selectTool(DrawingTool.SELECT)
                }

                // Pen (all pens + Search Pen in compact popup)
                DockToolButton(
                    label = if (isPenTool(uiState.selectedTool)) uiState.selectedTool.label else "Pen",
                    icon = penToolIcon(uiState.selectedTool),
                    selected = isPenTool(uiState.selectedTool) || activePopup == DockPopupType.PEN,
                    hasPopup = true,
                    tag = "dock_pen_button",
                ) {
                    activePopup = if (activePopup == DockPopupType.PEN) DockPopupType.NONE else DockPopupType.PEN
                }

                // Eraser (stroke eraser + palm erase + clear in compact popup)
                DockToolButton(
                    label = "Eraser",
                    icon = Icons.Rounded.CleaningServices,
                    selected = uiState.selectedTool == DrawingTool.ERASER || activePopup == DockPopupType.ERASER,
                    hasPopup = true,
                    tag = "dock_eraser_button",
                ) {
                    if (uiState.selectedTool != DrawingTool.ERASER) {
                        viewModel.selectTool(DrawingTool.ERASER)
                    }
                    activePopup = if (activePopup == DockPopupType.ERASER) DockPopupType.NONE else DockPopupType.ERASER
                }

                // Clear all button right beside Eraser
                DockToolButton(
                    label = "Clear",
                    icon = Icons.Rounded.DeleteSweep,
                    selected = false,
                    destructive = true,
                    tag = "dock_clear_button",
                ) {
                    activePopup = DockPopupType.NONE
                    showClearConfirm = true
                }

                // Undo / Redo right beside Clear
                DockToolButton(
                    label = "Undo",
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    selected = false,
                    enabled = uiState.canUndo,
                    tag = "dock_undo_button",
                ) {
                    activePopup = DockPopupType.NONE
                    viewModel.undo()
                }
                DockToolButton(
                    label = "Redo",
                    icon = Icons.AutoMirrored.Rounded.Redo,
                    selected = false,
                    enabled = uiState.canRedo,
                    tag = "dock_redo_button",
                ) {
                    activePopup = DockPopupType.NONE
                    viewModel.redo()
                }

                // Shapes (compact 2D/3D popup)
                DockToolButton(
                    label = "Shapes",
                    icon = Icons.Rounded.Category,
                    selected = uiState.selectedTool == DrawingTool.SHAPE || activePopup == DockPopupType.SHAPES,
                    hasPopup = true,
                    tag = "dock_shapes_button",
                ) {
                    activePopup = if (activePopup == DockPopupType.SHAPES) DockPopupType.NONE else DockPopupType.SHAPES
                }

                // Tools (Table, Text/Eq, Note, Image, Diagrams, Pan, Laser, Geometry, Classroom)
                val anyToolActive = uiState.selectedTool in setOf(
                    DrawingTool.HAND_PAN, DrawingTool.LASER
                ) || uiState.showRuler || uiState.showProtractor || uiState.showCompass ||
                    uiState.showSetSquare || uiState.spotlightEnabled || uiState.curtainEnabled ||
                    uiState.magnifierEnabled || uiState.scoreboardEnabled || uiState.floatingTimerEnabled ||
                    uiState.splitBoardEnabled
                DockToolButton(
                    label = "Tools",
                    icon = Icons.Rounded.Build,
                    selected = activePopup == DockPopupType.TOOLS || anyToolActive,
                    accent = !anyToolActive && activePopup != DockPopupType.TOOLS,
                    hasPopup = true,
                    tag = "dock_tools_button",
                ) {
                    activePopup = if (activePopup == DockPopupType.TOOLS) DockPopupType.NONE else DockPopupType.TOOLS
                }
            }
        }
    }

    // Dialogs (only full editors/pickers remain dialogs)
    if (showSearchPenDialog) {
        SearchPenDialog(
            initialTab = searchPenInitialTab,
            onSelectDiagram = { diagram -> viewModel.insertTextbookDiagram(diagram) },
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
            onImportDiagram = { d -> viewModel.insertTextbookDiagram(d) },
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
            onImportDiagram = { d -> viewModel.insertTextbookDiagram(d) },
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
    destructive: Boolean = false,
    enabled: Boolean = true,
    hasPopup: Boolean = false,
    tag: String = "",
    onClick: () -> Unit,
) {
    val alpha = if (enabled) 1f else 0.36f
    val bg = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        accent -> MaterialTheme.colorScheme.tertiaryContainer
        else -> Color.Transparent
    }
    val fg = when {
        selected -> MaterialTheme.colorScheme.primary
        destructive -> MaterialTheme.colorScheme.error
        accent -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }.copy(alpha = alpha)
    Box(
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                color = fg,
                maxLines = 1,
                fontWeight = if (selected || destructive) FontWeight.Bold else FontWeight.Medium,
            )
        }
        if (hasPopup) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 1.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(fg.copy(alpha = 0.7f)),
            )
        }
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

@Composable
private fun DiagramSuggestionPopup(
    queryLabel: String,
    diagrams: List<TextbookDiagram>,
    onImport: (TextbookDiagram) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        tonalElevation = 10.dp,
        shadowElevation = 8.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
        ),
        modifier = Modifier.widthIn(min = 260.dp, max = 380.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Textbook diagram for \"$queryLabel\"",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss diagram suggestion", modifier = Modifier.size(18.dp))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                diagrams.forEach { d ->
                    var bmp by remember(d.assetPath) { mutableStateOf<Bitmap?>(null) }
                    LaunchedEffect(d.assetPath) {
                        bmp = withContext(Dispatchers.IO) {
                            TextbookDiagramCatalog.loadAssetBitmap(context, d.assetPath, maxSize = 200)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .width(142.dp)
                            .clickable { onImport(d) }
                            .testTag("suggest_diagram_${d.id}"),
                    ) {
                        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val loaded = bmp
                                if (loaded != null) {
                                    Image(
                                        bitmap = loaded.asImageBitmap(),
                                        contentDescription = d.titleEn,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Text(d.titleEn, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(d.titleGu, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Text(
                                text = "+ Add (${d.displayChapter})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun findElementAt(world: Offset, page: com.example.data.BoardPageData): String? {
    page.tables.asReversed().firstOrNull { t ->
        val estW = t.colWidths.sum() * t.scaleFactor
        val estH = t.rowHeights.sum() * t.scaleFactor
        world.x in (t.x - 10f)..(t.x + estW + 10f) && world.y in (t.y - 10f)..(t.y + estH + 10f)
    }?.let { return it.id }

    page.stickyNotes.asReversed().firstOrNull {
        world.x in (it.x - 8f)..(it.x + it.width + 8f) && world.y in (it.y - 8f)..(it.y + it.height + 8f)
    }?.let { return it.id }

    page.texts.asReversed().firstOrNull { t ->
        val estW = (t.text.length * t.fontSize * 0.42f).coerceIn(60f, 520f)
        val estH = (t.fontSize * 1.4f).coerceAtLeast(40f)
        world.x in (t.x - 12f)..(t.x + estW + 12f) && world.y in (t.y - 12f)..(t.y + estH + 12f)
    }?.let { return it.id }

    page.images.asReversed().firstOrNull {
        world.x in (it.x - 12f)..(it.x + it.width + 12f) && world.y in (it.y - 12f)..(it.y + it.height + 12f)
    }?.let { return it.id }

    page.stamps.asReversed().firstOrNull {
        world.x in (it.x - 8f)..(it.x + it.width + 8f) && world.y in (it.y - 8f)..(it.y + it.height + 8f)
    }?.let { return it.id }

    page.shapes.asReversed().firstOrNull {
        val l = min(it.startX, it.endX) - 20f
        val r = max(it.startX, it.endX) + 20f
        val t = min(it.startY, it.endY) - 20f
        val b = max(it.startY, it.endY) + 20f
        world.x in l..r && world.y in t..b
    }?.let { return it.id }

    page.strokes.asReversed().firstOrNull { s ->
        val hit = max(28f, s.strokeWidth * 1.6f)
        s.points.indices.any { i ->
            val p = s.points[i]
            val nearPt = abs(p.x - world.x) < hit && abs(p.y - world.y) < hit
            val nearSeg = if (i > 0) {
                val prev = s.points[i - 1]
                distanceToSegment(world, Offset(prev.x, prev.y), Offset(p.x, p.y)) <= hit
            } else false
            nearPt || nearSeg
        }
    }?.let { return it.id }

    return null
}
