package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppScreen
import com.example.data.BoardBackground
import com.example.data.BoardDatabase
import com.example.data.BoardEntity
import com.example.data.BoardPageData
import com.example.data.BoardRepository
import com.example.data.BoardTemplate
import com.example.data.DrawingTool
import com.example.data.EraserMode
import com.example.data.GridPattern
import com.example.data.ImageElement
import com.example.data.LaserPoint
import com.example.data.MeasureUnit
import com.example.data.ShapeElement
import com.example.data.ShapeKind
import com.example.data.StampElement
import com.example.data.StickyNoteElement
import com.example.data.StrokeElement
import com.example.data.StrokePoint
import com.example.data.TableElement
import com.example.data.TextElement
import com.example.data.TextbookDiagram
import com.example.data.TextbookDiagramCatalog
import com.example.math.EquationFormatter
import com.example.math.ShapeRecognizer
import com.example.network.SearchImageResult
import com.example.network.SearchPenService
import com.example.network.SyncEvent
import com.example.network.WifiSyncEngine
import com.example.network.WifiSyncRole
import com.example.network.WifiSyncState
import com.example.ui.canvas.ExportHelper
import com.example.ui.theme.AppThemeMode
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdateManager
import com.example.update.UpdateUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class BoardMemoryStats(
    val usedMb: Int = 0,
    val maxMb: Int = 256,
    val strokeCountOnPage: Int = 0,
)

data class TimerState(
    val secondsRemaining: Int = 300,
    val totalSeconds: Int = 300,
    val running: Boolean = false,
)

enum class PalmSensitivity(val label: String, val sizeThreshold: Float, val majorPxThreshold: Float) {
    LOW("Low", 0.42f, 145f),
    MEDIUM("Medium", 0.28f, 102f),
    HIGH("High", 0.19f, 76f),
}

data class CanvasUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val activeBoard: BoardEntity? = null,
    val pages: List<BoardPageData> = listOf(BoardPageData()),
    val activePageIndex: Int = 0,
    val selectedTool: DrawingTool = DrawingTool.PEN,
    val selectedShapeKind: ShapeKind = ShapeKind.RECT,
    val selectedUnit: MeasureUnit = MeasureUnit.CM,
    val showShapeDimensions: Boolean = true,
    val shapeFilled: Boolean = false,
    val eraserMode: EraserMode = EraserMode.STROKE,
    val inkColor: Long = 0xFF0B63CE,
    val strokeWidth: Float = 7f,
    val splitSecondColor: Long = 0xFFDC2626,
    val splitBoardEnabled: Boolean = false,
    val selectedElementId: String? = null,
    val showRuler: Boolean = false,
    val showProtractor: Boolean = false,
    val showCompass: Boolean = false,
    val showSetSquare: Boolean = false,
    val curtainEnabled: Boolean = false,
    val magnifierEnabled: Boolean = false,
    val scoreboardEnabled: Boolean = false,
    val floatingTimerEnabled: Boolean = false,
    val palmEraseEnabled: Boolean = true,
    val palmSensitivity: PalmSensitivity = PalmSensitivity.MEDIUM,
    val stylusOnlyMode: Boolean = false,
    val spotlightEnabled: Boolean = false,
    val spotlightX: Float = 420f,
    val spotlightY: Float = 320f,
    val laserPoints: List<LaserPoint> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val ecoRamMode: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val toastMessage: String? = null,
    val memoryStats: BoardMemoryStats = BoardMemoryStats(),
    val timer: TimerState = TimerState(),
    val zoomResetSignal: Int = 0,
    val suggestedDiagrams: List<TextbookDiagram> = emptyList(),
    val suggestionQueryLabel: String = "",
) {
    val activePage: BoardPageData
        get() = pages.getOrElse(activePageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))) {
            BoardPageData()
        }
}

class BoardSyncViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("boardsync_prefs", Application.MODE_PRIVATE)
    private val repository = BoardRepository(BoardDatabase.getInstance(application).boardDao())
    val wifiEngine = WifiSyncEngine(application)
    val updateManager = AppUpdateManager(application)

    val allBoards: StateFlow<List<BoardEntity>> = repository.allBoards.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val wifiState: StateFlow<WifiSyncState> = wifiEngine.state
    val updateState: StateFlow<UpdateUiState> = updateManager.state

    private val _uiState = MutableStateFlow(
        CanvasUiState(
            themeMode = runCatching {
                AppThemeMode.valueOf(prefs.getString("theme_mode", AppThemeMode.SYSTEM.name) ?: "SYSTEM")
            }.getOrDefault(AppThemeMode.SYSTEM),
            ecoRamMode = prefs.getBoolean("eco_ram_mode", false),
            palmEraseEnabled = prefs.getBoolean("palm_erase_enabled", true),
            palmSensitivity = runCatching {
                PalmSensitivity.valueOf(prefs.getString("palm_sensitivity", PalmSensitivity.MEDIUM.name) ?: "MEDIUM")
            }.getOrDefault(PalmSensitivity.MEDIUM),
            stylusOnlyMode = prefs.getBoolean("stylus_only_mode", false),
        )
    )
    val uiState: StateFlow<CanvasUiState> = _uiState.asStateFlow()

    // Per-page undo / redo stacks kept compact in memory (capped in Eco-RAM mode)
    private val undoStacks = mutableMapOf<String, ArrayDeque<BoardPageData>>()
    private val redoStacks = mutableMapOf<String, ArrayDeque<BoardPageData>>()
    private var autoSaveJob: Job? = null
    private var timerJob: Job? = null

    init {
        refreshMemoryStats()
        observeSyncEvents()
        startLaserCleaner()
        seedSampleBoardIfFirstLaunch()
        checkForUpdates(silentIfUnconfigured = true)
    }

    private fun seedSampleBoardIfFirstLaunch() {
        viewModelScope.launch {
            if (!prefs.getBoolean("seeded_welcome", false)) {
                prefs.edit().putBoolean("seeded_welcome", true).apply()
                val (board, pages) = repository.createBoard(
                    title = "Welcome Studio",
                    background = BoardBackground.WHITE,
                    gridPattern = GridPattern.GRID,
                )
                val welcomePage = pages.first().copy(
                    stickyNotes = listOf(
                        StickyNoteElement(
                            x = 64f,
                            y = 84f,
                            width = 270f,
                            height = 175f,
                            text = "Tap Tools for Ruler,\nGraph Plotter, Periodic\nTable & Diagram Stamps!",
                            color = 0xFFFEF08A,
                        ),
                        StickyNoteElement(
                            x = 368f,
                            y = 84f,
                            width = 270f,
                            height = 175f,
                            text = "Tap Wi-Fi icon to pair\nyour Android phone as a\nlive remote & mini-board.",
                            color = 0xFFBFDBFE,
                        ),
                    ),
                    stamps = listOf(
                        StampElement(
                            stampKey = "graph_plot",
                            label = "y = sin(x)",
                            x = 64f,
                            y = 290f,
                            width = 320f,
                            height = 220f,
                            color = 0xFF0B63CE,
                            extraData = "sin(x)",
                        ),
                    ),
                )
                repository.saveBoardAndPages(board, listOf(welcomePage))
            }
        }
    }

    private fun observeSyncEvents() {
        viewModelScope.launch {
            wifiEngine.events.collect { event ->
                when (event) {
                    SyncEvent.RequestFullState -> {
                        val st = _uiState.value
                        val title = st.activeBoard?.title ?: "BoardSync Panel"
                        wifiEngine.sendFullState(title, st.activePageIndex, st.pages)
                    }
                    is SyncEvent.FullState -> {
                        _uiState.update { st ->
                            val newBoard = (st.activeBoard ?: BoardEntity(title = event.boardTitle)).copy(
                                title = event.boardTitle,
                                pageCount = event.pages.size,
                                activePageIndex = event.activePageIndex.coerceIn(0, event.pages.lastIndex),
                            )
                            st.copy(
                                activeBoard = newBoard,
                                pages = event.pages,
                                activePageIndex = event.activePageIndex.coerceIn(0, event.pages.lastIndex),
                                currentScreen = if (st.currentScreen == AppScreen.HOME) AppScreen.CANVAS else st.currentScreen,
                                toastMessage = "Synced \"${event.boardTitle}\"",
                            )
                        }
                        refreshUndoRedoFlags()
                    }
                    is SyncEvent.AddStroke -> applyPageMutation(event.pageIndex, broadcast = false) {
                        it.copy(strokes = it.strokes + event.stroke)
                    }
                    is SyncEvent.AddShape -> applyPageMutation(event.pageIndex, broadcast = false) {
                        it.copy(shapes = it.shapes + event.shape)
                    }
                    is SyncEvent.AddNote -> applyPageMutation(event.pageIndex, broadcast = false) {
                        it.copy(stickyNotes = it.stickyNotes + event.note)
                    }
                    is SyncEvent.AddText -> applyPageMutation(event.pageIndex, broadcast = false) {
                        it.copy(texts = it.texts + event.text)
                    }
                    is SyncEvent.AddStamp -> applyPageMutation(event.pageIndex, broadcast = false) {
                        it.copy(stamps = it.stamps + event.stamp)
                    }
                    is SyncEvent.DeleteElement -> deleteElementById(event.pageIndex, event.elementId, broadcast = false)
                    is SyncEvent.ClearPage -> applyPageMutation(event.pageIndex, broadcast = false) {
                        it.copy(
                            strokes = emptyList(),
                            shapes = emptyList(),
                            stickyNotes = emptyList(),
                            texts = emptyList(),
                            stamps = emptyList(),
                            images = emptyList(),
                            tables = emptyList(),
                        )
                    }
                    is SyncEvent.SetBackground -> updatePageDirect(event.pageIndex) { it.copy(background = event.bg) }
                    is SyncEvent.SetGrid -> updatePageDirect(event.pageIndex) { it.copy(gridPattern = event.grid) }
                    is SyncEvent.Undo -> undo(broadcast = false)
                    is SyncEvent.Redo -> redo(broadcast = false)
                    is SyncEvent.SwitchPage -> switchPage(event.pageIndex, broadcast = false)
                    SyncEvent.AddPage -> addPage(broadcast = false)
                    is SyncEvent.Laser -> appendLaserPoint(event.x, event.y, event.color, broadcast = false)
                    is SyncEvent.Spotlight -> _uiState.update {
                        it.copy(spotlightEnabled = event.enabled, spotlightX = event.x, spotlightY = event.y)
                    }
                    is SyncEvent.PushImage -> applyPageMutation(event.pageIndex, broadcast = false) {
                        it.copy(
                            images = it.images + ImageElement(
                                localPath = event.localPath,
                                x = 140f,
                                y = 140f,
                                width = event.width,
                                height = event.height,
                            )
                        )
                    }
                }
            }
        }
    }

    private fun startLaserCleaner() {
        viewModelScope.launch {
            while (true) {
                delay(120L)
                val current = _uiState.value.laserPoints
                if (current.isNotEmpty()) {
                    val cutoff = System.currentTimeMillis() - 1150L
                    val filtered = current.filter { it.createdAtMs >= cutoff }
                    if (filtered.size != current.size) {
                        _uiState.update { it.copy(laserPoints = filtered) }
                    }
                }
            }
        }
    }

    // --- Navigation ---
    fun navigate(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
        if (screen == AppScreen.WIFI_HUB) {
            wifiEngine.refreshLocalIp()
            if (wifiEngine.state.value.role == WifiSyncRole.IDLE) {
                wifiEngine.startDiscovery()
            }
        } else {
            wifiEngine.stopDiscovery()
        }
    }

    fun openBoard(board: BoardEntity) {
        viewModelScope.launch {
            val pages = repository.loadBoardPages(board.id)
            undoStacks.clear()
            redoStacks.clear()
            val idx = board.activePageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            val bg = pages[idx].background
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.CANVAS,
                    activeBoard = board,
                    pages = pages,
                    activePageIndex = idx,
                    splitBoardEnabled = board.splitBoard,
                    inkColor = autoContrastInk(it.inkColor, bg),
                    selectedElementId = null,
                    zoomResetSignal = it.zoomResetSignal + 1,
                )
            }
            refreshUndoRedoFlags()
            refreshMemoryStats()
        }
    }

    fun createAndOpenBoard(title: String, template: BoardTemplate) {
        viewModelScope.launch {
            val (board, pages) = repository.createBoard(
                title = title.trim().ifEmpty { template.title },
                background = template.background,
                gridPattern = template.gridPattern,
                splitBoard = template.splitBoard,
            )
            undoStacks.clear()
            redoStacks.clear()
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.CANVAS,
                    activeBoard = board,
                    pages = pages,
                    activePageIndex = 0,
                    splitBoardEnabled = template.splitBoard,
                    inkColor = if (template.background.isDark) 0xFFFFFFFF else 0xFF0B63CE,
                    selectedElementId = null,
                    zoomResetSignal = it.zoomResetSignal + 1,
                )
            }
            refreshUndoRedoFlags()
            refreshMemoryStats()
        }
    }

    fun renameBoard(boardId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameBoard(boardId, newTitle)
            _uiState.update {
                if (it.activeBoard?.id == boardId) {
                    it.copy(activeBoard = it.activeBoard.copy(title = newTitle.trim()))
                } else it
            }
        }
    }

    fun duplicateBoard(boardId: String) {
        viewModelScope.launch {
            repository.duplicateBoard(boardId)
            showToast("Board duplicated")
        }
    }

    fun deleteBoard(boardId: String) {
        viewModelScope.launch {
            repository.deleteBoard(boardId)
            if (_uiState.value.activeBoard?.id == boardId) {
                _uiState.update { it.copy(activeBoard = null, currentScreen = AppScreen.HOME) }
            }
            showToast("Board deleted")
        }
    }

    // --- Drawing & Tools ---
    fun selectTool(tool: DrawingTool) {
        _uiState.update { it.copy(selectedTool = tool, selectedElementId = null) }
    }

    fun selectShapeKind(kind: ShapeKind) {
        _uiState.update {
            it.copy(
                selectedShapeKind = kind,
                selectedTool = DrawingTool.SHAPE,
                showShapeDimensions = if (kind.is3D) true else it.showShapeDimensions,
            )
        }
    }

    fun setMeasureUnit(unit: MeasureUnit) {
        _uiState.update { it.copy(selectedUnit = unit) }
    }

    fun toggleShowShapeDimensions() {
        _uiState.update { it.copy(showShapeDimensions = !it.showShapeDimensions) }
    }

    fun toggleShapeFilled() {
        _uiState.update { it.copy(shapeFilled = !it.shapeFilled) }
    }

    fun setEraserMode(mode: EraserMode) {
        _uiState.update { it.copy(eraserMode = mode, selectedTool = DrawingTool.ERASER) }
    }

    fun setInkColor(color: Long) {
        _uiState.update { it.copy(inkColor = color) }
    }

    fun setSplitSecondColor(color: Long) {
        _uiState.update { it.copy(splitSecondColor = color) }
    }

    fun setStrokeWidth(width: Float) {
        _uiState.update { it.copy(strokeWidth = width.coerceIn(2f, 36f)) }
    }

    fun toggleSplitBoard() {
        _uiState.update { it.copy(splitBoardEnabled = !it.splitBoardEnabled) }
    }

    fun selectElement(id: String?) {
        _uiState.update { it.copy(selectedElementId = id) }
    }

    fun requestZoomReset() {
        _uiState.update { it.copy(zoomResetSignal = it.zoomResetSignal + 1) }
    }

    fun commitStroke(
        points: List<StrokePoint>,
        toolOverride: DrawingTool? = null,
        colorOverride: Long? = null,
    ) {
        if (points.isEmpty()) return
        val st = _uiState.value
        val tool = toolOverride ?: st.selectedTool
        val color = colorOverride ?: st.inkColor

        // Magic shape recognition!
        if (tool == DrawingTool.MAGIC_SHAPE) {
            val recognized = ShapeRecognizer.recognize(points, color, st.strokeWidth)
            if (recognized != null) {
                addShape(recognized)
                showToast("Snapped to ${recognized.kind.label}")
                return
            }
        }

        val stroke = StrokeElement(
            tool = if (tool == DrawingTool.MAGIC_SHAPE) DrawingTool.PEN else tool,
            color = color,
            strokeWidth = st.strokeWidth,
            points = simplifyPointsIfEco(points, st.ecoRamMode),
        )
        applyPageMutation(st.activePageIndex, broadcast = true) {
            it.copy(strokes = it.strokes + stroke)
        }
        wifiEngine.sendStroke(st.activePageIndex, stroke)
    }

    private fun simplifyPointsIfEco(points: List<StrokePoint>, eco: Boolean): List<StrokePoint> {
        if (!eco || points.size < 16) return points
        val out = ArrayList<StrokePoint>(points.size / 2 + 2)
        out.add(points.first())
        var last = points.first()
        for (i in 1 until points.lastIndex) {
            val p = points[i]
            val dx = p.x - last.x
            val dy = p.y - last.y
            if (dx * dx + dy * dy >= 18f) {
                out.add(p)
                last = p
            }
        }
        out.add(points.last())
        return out
    }

    fun addShape(shape: ShapeElement) {
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = true) { it.copy(shapes = it.shapes + shape) }
        wifiEngine.sendShape(idx, shape)
    }

    fun addStickyNote(text: String, color: Long, x: Float = 120f, y: Float = 140f) {
        val clean = text.trim().ifEmpty { "Note" }
        val note = StickyNoteElement(x = x, y = y, text = clean, color = color)
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = true) { it.copy(stickyNotes = it.stickyNotes + note) }
        wifiEngine.sendNote(idx, note)
        checkDiagramSuggestions(clean)
    }

    fun addTextElement(text: String, x: Float = 140f, y: Float = 180f, fontSize: Float = 32f) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val el = TextElement(x = x, y = y, text = clean, color = _uiState.value.inkColor, fontSize = fontSize)
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = true) { it.copy(texts = it.texts + el) }
        wifiEngine.sendText(idx, el)
        checkDiagramSuggestions(clean)
    }

    private fun checkDiagramSuggestions(text: String) {
        val matches = TextbookDiagramCatalog.suggestForText(text, limit = 3)
        if (matches.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    suggestedDiagrams = matches,
                    suggestionQueryLabel = text.trim().take(28),
                )
            }
        }
    }

    fun dismissDiagramSuggestions() {
        _uiState.update { it.copy(suggestedDiagrams = emptyList(), suggestionQueryLabel = "") }
    }

    fun insertTextbookDiagram(diagram: TextbookDiagram) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = TextbookDiagramCatalog.materializeDiagramToCache(getApplication(), diagram)
            if (res == null) {
                showToast("Could not load diagram")
                return@launch
            }
            val (path, dims) = res
            val idx = _uiState.value.activePageIndex
            val offsetCount = (_uiState.value.activePage.images.size % 5) * 28f
            val el = ImageElement(
                localPath = path,
                x = 130f + offsetCount,
                y = 130f + offsetCount,
                width = dims.first,
                height = dims.second,
            )
            withContext(Dispatchers.Main) {
                applyPageMutation(idx, broadcast = false) { it.copy(images = it.images + el) }
                _uiState.update {
                    it.copy(
                        selectedElementId = el.id,
                        suggestedDiagrams = emptyList(),
                        suggestionQueryLabel = "",
                        toastMessage = "Added ${diagram.titleEn}",
                    )
                }
            }
        }
    }

    fun addStamp(stamp: StampElement) {
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = true) { it.copy(stamps = it.stamps + stamp) }
        wifiEngine.sendStamp(idx, stamp)
        showToast("Inserted ${stamp.label}")
    }

    fun importAndInsertImage(uri: Uri, pushToWifi: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = ExportHelper.importImageFromUri(getApplication(), uri)
            if (res == null) {
                showToast("Could not load image")
                return@launch
            }
            val (path, dims) = res
            val idx = _uiState.value.activePageIndex
            val el = ImageElement(localPath = path, x = 140f, y = 140f, width = dims.first, height = dims.second)
            withContext(Dispatchers.Main) {
                applyPageMutation(idx, broadcast = true) { it.copy(images = it.images + el) }
                showToast("Image placed on board")
            }
            if (pushToWifi && wifiEngine.state.value.role != WifiSyncRole.IDLE) {
                ExportHelper.loadCompactJpegBytesForSync(path)?.let { bytes ->
                    wifiEngine.sendImageBytes(idx, bytes, dims.first, dims.second)
                }
            }
        }
    }

    fun insertSearchedImage(result: SearchImageResult, pushToWifi: Boolean = true) {
        showToast("Downloading \"${result.title.take(24)}\"...")
        viewModelScope.launch(Dispatchers.IO) {
            val res = SearchPenService.downloadImageToCache(getApplication(), result.imageUrl)
            if (res == null) {
                showToast("Could not download image")
                return@launch
            }
            val (path, dims) = res
            val idx = _uiState.value.activePageIndex
            val el = ImageElement(localPath = path, x = 150f, y = 150f, width = dims.first, height = dims.second)
            withContext(Dispatchers.Main) {
                applyPageMutation(idx, broadcast = true) { it.copy(images = it.images + el) }
                showToast("Added \"${result.title.take(24)}\"")
            }
            if (pushToWifi && wifiEngine.state.value.role != WifiSyncRole.IDLE) {
                ExportHelper.loadCompactJpegBytesForSync(path)?.let { bytes ->
                    wifiEngine.sendImageBytes(idx, bytes, dims.first, dims.second)
                }
            }
        }
    }

    fun moveElement(elementId: String, dx: Float, dy: Float) {
        val idx = _uiState.value.activePageIndex
        updatePageDirect(idx) { page ->
            page.copy(
                stickyNotes = page.stickyNotes.map { if (it.id == elementId) it.copy(x = it.x + dx, y = it.y + dy) else it },
                texts = page.texts.map { if (it.id == elementId) it.copy(x = it.x + dx, y = it.y + dy) else it },
                stamps = page.stamps.map { if (it.id == elementId) it.copy(x = it.x + dx, y = it.y + dy) else it },
                images = page.images.map { if (it.id == elementId) it.copy(x = it.x + dx, y = it.y + dy) else it },
                tables = page.tables.map { if (it.id == elementId) it.copy(x = it.x + dx, y = it.y + dy) else it },
                shapes = page.shapes.map {
                    if (it.id == elementId) it.copy(startX = it.startX + dx, startY = it.startY + dy, endX = it.endX + dx, endY = it.endY + dy)
                    else it
                },
                strokes = page.strokes.map { s ->
                    if (s.id == elementId) s.copy(points = s.points.map { p -> p.copy(x = p.x + dx, y = p.y + dy) })
                    else s
                },
            )
        }
    }

    fun formatTextElementAsEquation(elementId: String) {
        val idx = _uiState.value.activePageIndex
        var changed = false
        applyPageMutation(idx, broadcast = false) { page ->
            page.copy(
                texts = page.texts.map { t ->
                    if (t.id == elementId) {
                        val fmt = EquationFormatter.format(t.text, onlyIfEquation = false)
                        if (fmt != t.text) changed = true
                        t.copy(text = fmt)
                    } else t
                },
            )
        }
        if (changed) showToast("Formatted as equation")
    }

    // --- Smart Auto-Sizing Tables ---
    fun addTable(rows: Int, cols: Int, headerRow: Boolean = true, borderColor: Long = _uiState.value.inkColor) {
        val safeR = rows.coerceIn(1, 12)
        val safeC = cols.coerceIn(1, 8)
        val table = TableElement(
            x = 120f,
            y = 170f,
            rows = safeR,
            cols = safeC,
            colWidths = List(safeC) { 126f },
            rowHeights = List(safeR) { 48f },
            cells = List(safeR) { List(safeC) { "" } },
            headerRow = headerRow,
            borderColor = borderColor,
        )
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = true) { it.copy(tables = it.tables + table) }
        _uiState.update { it.copy(selectedElementId = table.id) }
        showToast("Inserted ${safeR}×$safeC table")
    }

    fun updateTableCell(tableId: String, row: Int, col: Int, value: String) {
        val idx = _uiState.value.activePageIndex
        updatePageDirect(idx) { page ->
            page.copy(
                tables = page.tables.map { t ->
                    if (t.id != tableId) t else {
                        val nextCells = t.cells.mapIndexed { r, rowList ->
                            if (r != row) rowList else rowList.mapIndexed { c, old ->
                                if (c == col) value else old
                            }
                        }
                        t.copy(cells = nextCells)
                    }
                },
            )
        }
    }

    fun resizeTableScale(tableId: String, scale: Float) {
        val idx = _uiState.value.activePageIndex
        updatePageDirect(idx) { page ->
            page.copy(
                tables = page.tables.map { t ->
                    if (t.id == tableId) t.copy(scaleFactor = scale.coerceIn(0.65f, 2.2f)) else t
                },
            )
        }
    }

    fun addTableRow(tableId: String) {
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = false) { page ->
            page.copy(
                tables = page.tables.map { t ->
                    if (t.id == tableId && t.rows < 16) {
                        t.copy(
                            rows = t.rows + 1,
                            rowHeights = t.rowHeights + 48f,
                            cells = t.cells + listOf(List(t.cols) { "" }),
                        )
                    } else t
                },
            )
        }
    }

    fun addTableCol(tableId: String) {
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = false) { page ->
            page.copy(
                tables = page.tables.map { t ->
                    if (t.id == tableId && t.cols < 10) {
                        t.copy(
                            cols = t.cols + 1,
                            colWidths = t.colWidths + 126f,
                            cells = t.cells.map { it + "" },
                        )
                    } else t
                },
            )
        }
    }

    fun removeTableRow(tableId: String) {
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = false) { page ->
            page.copy(
                tables = page.tables.map { t ->
                    if (t.id == tableId && t.rows > 1) {
                        t.copy(
                            rows = t.rows - 1,
                            rowHeights = t.rowHeights.dropLast(1),
                            cells = t.cells.dropLast(1),
                        )
                    } else t
                },
            )
        }
    }

    fun removeTableCol(tableId: String) {
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = false) { page ->
            page.copy(
                tables = page.tables.map { t ->
                    if (t.id == tableId && t.cols > 1) {
                        t.copy(
                            cols = t.cols - 1,
                            colWidths = t.colWidths.dropLast(1),
                            cells = t.cells.map { it.dropLast(1) },
                        )
                    } else t
                },
            )
        }
    }

    fun formatTableEquations(tableId: String) {
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = false) { page ->
            page.copy(
                tables = page.tables.map { t ->
                    if (t.id == tableId) {
                        t.copy(
                            cells = t.cells.map { row ->
                                row.map { cell -> EquationFormatter.format(cell, onlyIfEquation = true) }
                            },
                        )
                    } else t
                },
            )
        }
        showToast("Formatted equations in table")
    }

    fun deleteElementById(pageIndex: Int = _uiState.value.activePageIndex, elementId: String, broadcast: Boolean = true) {
        applyPageMutation(pageIndex, broadcast = broadcast) { p ->
            p.copy(
                strokes = p.strokes.filterNot { it.id == elementId },
                shapes = p.shapes.filterNot { it.id == elementId },
                stickyNotes = p.stickyNotes.filterNot { it.id == elementId },
                texts = p.texts.filterNot { it.id == elementId },
                stamps = p.stamps.filterNot { it.id == elementId },
                images = p.images.filterNot { it.id == elementId },
                tables = p.tables.filterNot { it.id == elementId },
            )
        }
        _uiState.update { if (it.selectedElementId == elementId) it.copy(selectedElementId = null) else it }
        if (broadcast) wifiEngine.sendDeleteElement(pageIndex, elementId)
    }

    fun appendLaserPoint(x: Float, y: Float, color: Long = 0xFFEF4444, broadcast: Boolean = true) {
        val pt = LaserPoint(x, y, color, System.currentTimeMillis())
        _uiState.update { st ->
            val capped = if (st.laserPoints.size > 48) st.laserPoints.takeLast(48) else st.laserPoints
            st.copy(laserPoints = capped + pt)
        }
        if (broadcast) wifiEngine.sendLaser(x, y, color)
    }

    fun setBackground(bg: BoardBackground) {
        val idx = _uiState.value.activePageIndex
        updatePageDirect(idx) { it.copy(background = bg) }
        _uiState.update { it.copy(inkColor = autoContrastInk(it.inkColor, bg)) }
        wifiEngine.sendSetBackground(idx, bg)
    }

    fun setGridPattern(grid: GridPattern) {
        val idx = _uiState.value.activePageIndex
        updatePageDirect(idx) { it.copy(gridPattern = grid) }
        wifiEngine.sendSetGrid(idx, grid)
    }

    fun clearActivePage() {
        val idx = _uiState.value.activePageIndex
        applyPageMutation(idx, broadcast = true) {
            it.copy(
                strokes = emptyList(),
                shapes = emptyList(),
                stickyNotes = emptyList(),
                texts = emptyList(),
                stamps = emptyList(),
                images = emptyList(),
                tables = emptyList(),
            )
        }
        wifiEngine.sendClearPage(idx)
        showToast("Page cleared")
    }

    // --- Undo / Redo ---
    fun undo(broadcast: Boolean = true) {
        val st = _uiState.value
        val page = st.activePage
        val stack = undoStacks[page.pageId] ?: return
        if (stack.isEmpty()) return
        val prev = stack.removeLast()
        redoStacks.getOrPut(page.pageId) { ArrayDeque() }.addLast(page)
        replacePageAt(st.activePageIndex, prev)
        refreshUndoRedoFlags()
        if (broadcast) wifiEngine.sendUndo(st.activePageIndex)
    }

    fun redo(broadcast: Boolean = true) {
        val st = _uiState.value
        val page = st.activePage
        val stack = redoStacks[page.pageId] ?: return
        if (stack.isEmpty()) return
        val next = stack.removeLast()
        undoStacks.getOrPut(page.pageId) { ArrayDeque() }.addLast(page)
        replacePageAt(st.activePageIndex, next)
        refreshUndoRedoFlags()
        if (broadcast) wifiEngine.sendRedo(st.activePageIndex)
    }

    // --- Multi-Page Deck ---
    fun switchPage(index: Int, broadcast: Boolean = true) {
        val pages = _uiState.value.pages
        if (pages.isEmpty()) return
        val target = index.coerceIn(0, pages.lastIndex)
        _uiState.update {
            it.copy(
                activePageIndex = target,
                selectedElementId = null,
                inkColor = autoContrastInk(it.inkColor, pages[target].background),
            )
        }
        refreshUndoRedoFlags()
        refreshMemoryStats()
        if (broadcast) wifiEngine.sendSwitchPage(target)
    }

    fun addPage(broadcast: Boolean = true) {
        val current = _uiState.value.activePage
        val newPage = BoardPageData(
            pageId = UUID.randomUUID().toString(),
            pageIndex = _uiState.value.pages.size,
            background = current.background,
            gridPattern = current.gridPattern,
        )
        _uiState.update {
            val updated = it.pages + newPage
            it.copy(pages = updated, activePageIndex = updated.lastIndex, selectedElementId = null)
        }
        scheduleAutoSave()
        refreshUndoRedoFlags()
        if (broadcast) wifiEngine.sendAddPage()
    }

    fun deleteActivePage() {
        val st = _uiState.value
        if (st.pages.size <= 1) {
            clearActivePage()
            return
        }
        val removed = st.pages[st.activePageIndex]
        val remaining = st.pages.filterIndexed { i, _ -> i != st.activePageIndex }
            .mapIndexed { idx, p -> p.copy(pageIndex = idx) }
        val newIdx = st.activePageIndex.coerceAtMost(remaining.lastIndex)
        _uiState.update { it.copy(pages = remaining, activePageIndex = newIdx, selectedElementId = null) }
        viewModelScope.launch { repository.deletePage(removed.pageId) }
        scheduleAutoSave()
        refreshUndoRedoFlags()
    }

    // --- Instrument Overlays ---
    fun toggleRuler() = _uiState.update { it.copy(showRuler = !it.showRuler) }
    fun toggleProtractor() = _uiState.update { it.copy(showProtractor = !it.showProtractor) }
    fun toggleCompass() = _uiState.update { it.copy(showCompass = !it.showCompass) }
    fun toggleSetSquare() = _uiState.update { it.copy(showSetSquare = !it.showSetSquare) }
    fun toggleCurtain() = _uiState.update { it.copy(curtainEnabled = !it.curtainEnabled) }
    fun toggleMagnifier() = _uiState.update { it.copy(magnifierEnabled = !it.magnifierEnabled) }
    fun toggleScoreboard() = _uiState.update { it.copy(scoreboardEnabled = !it.scoreboardEnabled) }
    fun toggleFloatingTimer() = _uiState.update { it.copy(floatingTimerEnabled = !it.floatingTimerEnabled) }

    fun togglePalmErase() {
        val next = !_uiState.value.palmEraseEnabled
        prefs.edit().putBoolean("palm_erase_enabled", next).apply()
        _uiState.update { it.copy(palmEraseEnabled = next) }
        showToast(if (next) "Palm Erase enabled" else "Palm Erase disabled")
    }

    fun setPalmSensitivity(level: PalmSensitivity) {
        prefs.edit().putString("palm_sensitivity", level.name).apply()
        _uiState.update { it.copy(palmSensitivity = level) }
    }

    fun toggleStylusOnlyMode() {
        val next = !_uiState.value.stylusOnlyMode
        prefs.edit().putBoolean("stylus_only_mode", next).apply()
        _uiState.update { it.copy(stylusOnlyMode = next) }
        showToast(if (next) "S Pen / Stylus Only enabled" else "Auto Palm Rejection enabled")
    }
    fun toggleSpotlight(broadcast: Boolean = true) {
        val next = !_uiState.value.spotlightEnabled
        _uiState.update { it.copy(spotlightEnabled = next) }
        if (broadcast) wifiEngine.sendSpotlight(next, _uiState.value.spotlightX, _uiState.value.spotlightY)
    }

    fun updateSpotlightPos(x: Float, y: Float) {
        _uiState.update { it.copy(spotlightX = x, spotlightY = y) }
        wifiEngine.sendSpotlight(_uiState.value.spotlightEnabled, x, y)
    }

    // --- Settings ---
    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setEcoRamMode(enabled: Boolean) {
        prefs.edit().putBoolean("eco_ram_mode", enabled).apply()
        _uiState.update { it.copy(ecoRamMode = enabled) }
        if (enabled) {
            // Trim undo stacks immediately to free heap on older panels
            undoStacks.values.forEach { q -> while (q.size > 12) q.removeFirst() }
            redoStacks.values.forEach { q -> while (q.size > 8) q.removeFirst() }
        }
        refreshMemoryStats()
        showToast(if (enabled) "Eco-RAM Mode enabled" else "Eco-RAM Mode disabled")
    }

    // --- Classroom Timer ---
    fun setTimerPreset(seconds: Int) {
        timerJob?.cancel()
        _uiState.update { it.copy(timer = TimerState(seconds, seconds, false)) }
    }

    fun toggleTimer() {
        val cur = _uiState.value.timer
        if (cur.running) {
            timerJob?.cancel()
            _uiState.update { it.copy(timer = cur.copy(running = false)) }
        } else {
            val startSecs = if (cur.secondsRemaining <= 0) cur.totalSeconds else cur.secondsRemaining
            _uiState.update { it.copy(timer = cur.copy(secondsRemaining = startSecs, running = true)) }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_uiState.value.timer.running && _uiState.value.timer.secondsRemaining > 0) {
                    delay(1000L)
                    _uiState.update {
                        val rem = (it.timer.secondsRemaining - 1).coerceAtLeast(0)
                        it.copy(timer = it.timer.copy(secondsRemaining = rem, running = rem > 0))
                    }
                }
                if (_uiState.value.timer.secondsRemaining == 0) {
                    showToast("Timer finished!")
                }
            }
        }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun refreshMemoryStats() {
        val rt = Runtime.getRuntime()
        val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)).toInt().coerceAtLeast(1)
        val maxMb = (rt.maxMemory() / (1024 * 1024)).toInt().coerceAtLeast(64)
        val strokes = _uiState.value.activePage.strokes.size
        _uiState.update { it.copy(memoryStats = BoardMemoryStats(usedMb, maxMb, strokes)) }
    }

    private fun autoContrastInk(currentInk: Long, bg: BoardBackground): Long {
        if (bg.isDark && currentInk == 0xFF111827L) return 0xFFFFFFFFL
        if (!bg.isDark && currentInk == 0xFFFFFFFFL) return 0xFF111827L
        return currentInk
    }

    private fun applyPageMutation(
        pageIndex: Int,
        broadcast: Boolean,
        transform: (BoardPageData) -> BoardPageData,
    ) {
        val st = _uiState.value
        val safeIdx = pageIndex.coerceIn(0, (st.pages.size - 1).coerceAtLeast(0))
        val prev = st.pages[safeIdx]
        val stack = undoStacks.getOrPut(prev.pageId) { ArrayDeque() }
        val maxDepth = if (st.ecoRamMode) 12 else 36
        stack.addLast(prev)
        while (stack.size > maxDepth) stack.removeFirst()
        redoStacks[prev.pageId]?.clear()

        val updated = transform(prev)
        replacePageAt(safeIdx, updated)
        refreshUndoRedoFlags()
    }

    private fun updatePageDirect(pageIndex: Int, transform: (BoardPageData) -> BoardPageData) {
        val st = _uiState.value
        val safeIdx = pageIndex.coerceIn(0, (st.pages.size - 1).coerceAtLeast(0))
        replacePageAt(safeIdx, transform(st.pages[safeIdx]))
    }

    private fun replacePageAt(index: Int, page: BoardPageData) {
        _uiState.update { st ->
            val list = st.pages.toMutableList()
            if (index in list.indices) {
                list[index] = page
            }
            st.copy(pages = list)
        }
        scheduleAutoSave()
        refreshMemoryStats()
    }

    private fun refreshUndoRedoFlags() {
        val p = _uiState.value.activePage
        val canUndo = undoStacks[p.pageId]?.isNotEmpty() == true
        val canRedo = redoStacks[p.pageId]?.isNotEmpty() == true
        _uiState.update { it.copy(canUndo = canUndo, canRedo = canRedo) }
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch(Dispatchers.IO) {
            delay(450L)
            val st = _uiState.value
            val board = st.activeBoard ?: return@launch
            repository.saveSinglePage(
                boardId = board.id,
                page = st.activePage.copy(pageIndex = st.activePageIndex),
                totalPages = st.pages.size,
                activeIndex = st.activePageIndex,
            )
        }
    }

    // --- In-App GitHub Latest APK Updates ---
    fun checkForUpdates(silentIfUnconfigured: Boolean = false) {
        viewModelScope.launch {
            updateManager.checkForUpdates(silentIfUnconfigured = silentIfUnconfigured)
        }
    }

    fun setUpdateRepository(repo: String): Boolean {
        val ok = updateManager.setRepository(repo)
        if (ok) showToast("Update repo saved")
        return ok
    }

    fun setUpdateToken(token: String) {
        updateManager.setGitHubToken(token)
        showToast(if (token.isBlank()) "Token cleared" else "Private repo token saved")
    }

    fun downloadAndOpenUpdate(info: AppUpdateInfo) {
        viewModelScope.launch {
            updateManager.downloadAndOpenUpdate(info)
        }
    }

    fun dismissUpdateBanner() = updateManager.dismissUpdateBanner()

    fun openInstallPermissionSettings() = updateManager.openInstallPermissionSettings()

    fun retryInstallAfterPermission() = updateManager.retryInstallAfterPermission()

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        wifiEngine.stopAll()
    }
}
