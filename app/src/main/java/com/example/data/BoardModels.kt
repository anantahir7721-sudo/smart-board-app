package com.example.data

import androidx.compose.ui.geometry.Offset
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AppScreen {
    HOME,
    CANVAS,
    WIFI_HUB,
    SETTINGS,
}

enum class DrawingTool(val label: String) {
    PEN("Pen"),
    FOUNTAIN("Fountain"),
    CALLIGRAPHY("Brush"),
    HIGHLIGHTER("Marker"),
    CHALK("Chalk"),
    NEON("Neon"),
    RAINBOW("Rainbow"),
    DASHED("Dashed"),
    ARROW_PEN("Arrow"),
    MAGIC_SHAPE("Magic"),
    SEARCH_PEN("Search"),
    LASER("Laser"),
    ERASER("Eraser"),
    SELECT("Select"),
    HAND_PAN("Pan"),
    SHAPE("Shape"),
    TEXT("Text"),
    STICKY("Note"),
}

enum class MeasureUnit(val symbol: String, val label: String, val unitsPer100Px: Double) {
    MM("mm", "Millimeters", 10.0),
    CM("cm", "Centimeters", 1.0),
    M("m", "Meters", 0.1),
    IN("in", "Inches", 0.3937),
    FT("ft", "Feet", 0.0328),
}

enum class ShapeKind(val label: String, val is3D: Boolean = false) {
    LINE("Line"),
    ARROW("Arrow"),
    DOUBLE_ARROW("2-Way"),
    DASHED_LINE("Dashed"),
    RECT("Rect"),
    ROUNDED_RECT("Rounded"),
    CIRCLE("Circle"),
    TRIANGLE("Triangle"),
    RIGHT_TRIANGLE("Rt Tri"),
    AXES("Axes"),
    STAR("Star"),
    DIAMOND("Diamond"),
    // 3D-in-2D geometric solids with auto-calculated dimensions, volume & surface area
    CONE("Cone", is3D = true),
    CYLINDER("Cylinder", is3D = true),
    SPHERE("Sphere", is3D = true),
    HEMISPHERE("Hemisphere", is3D = true),
    CUBE("Cube", is3D = true),
    CUBOID("Cuboid", is3D = true),
    PYRAMID("Pyramid", is3D = true),
    PRISM("Tri Prism", is3D = true),
}

enum class EraserMode(val label: String) {
    STROKE("Stroke"),
    AREA("Area"),
}

enum class BoardBackground(
    val label: String,
    val colorLong: Long,
    val isDark: Boolean,
    val lineColorLong: Long,
) {
    WHITE("Studio White", 0xFFFFFFFF, false, 0xFFCBD5E1),
    WARM_PAPER("Warm Paper", 0xFFFAF6EE, false, 0xFFD9CFBE),
    CHALK_GREEN("Chalkboard", 0xFF1D3B2F, true, 0xFF335C4C),
    DARK_SLATE("Dark Slate", 0xFF161B22, true, 0xFF2D3748),
    MIDNIGHT_NAVY("Night Navy", 0xFF0F172A, true, 0xFF26354D),
    SOFT_BLUE("Blueprint", 0xFF0E3A66, true, 0xFF245E96),
}

enum class GridPattern(val label: String) {
    PLAIN("Blank"),
    RULED("Ruled"),
    GRID("Grid"),
    DOTS("Dots"),
    ISOMETRIC("Isometric"),
    MUSIC("Staff"),
}

enum class StampCategory(val label: String) {
    MATH("Math"),
    PHYSICS("Physics"),
    CHEMISTRY("Chemistry"),
    BIOLOGY("Biology"),
}

data class StrokePoint(
    val x: Float,
    val y: Float,
    val p: Float = 1f, // normalized pressure or velocity factor 0.3..1.4
)

data class StrokeElement(
    val id: String = UUID.randomUUID().toString(),
    val tool: DrawingTool = DrawingTool.PEN,
    val color: Long = 0xFF111827,
    val strokeWidth: Float = 6f,
    val points: List<StrokePoint> = emptyList(),
    val alpha: Float = 1f,
)

data class ShapeElement(
    val id: String = UUID.randomUUID().toString(),
    val kind: ShapeKind = ShapeKind.RECT,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val color: Long = 0xFF0B63CE,
    val strokeWidth: Float = 5f,
    val filled: Boolean = false,
    val showDimensions: Boolean = false,
    val unit: MeasureUnit = MeasureUnit.CM,
    val depthRatio: Float = 0.45f,
)

data class StickyNoteElement(
    val id: String = UUID.randomUUID().toString(),
    val x: Float,
    val y: Float,
    val width: Float = 240f,
    val height: Float = 180f,
    val text: String,
    val color: Long = 0xFFFEF08A,
)

data class TextElement(
    val id: String = UUID.randomUUID().toString(),
    val x: Float,
    val y: Float,
    val text: String,
    val color: Long = 0xFF111827,
    val fontSize: Float = 28f,
)

data class StampElement(
    val id: String = UUID.randomUUID().toString(),
    val stampKey: String,
    val label: String,
    val x: Float,
    val y: Float,
    val width: Float = 240f,
    val height: Float = 180f,
    val color: Long = 0xFF0B63CE,
    val extraData: String = "", // e.g., equation string for graph stamps or element JSON
)

data class ImageElement(
    val id: String = UUID.randomUUID().toString(),
    val localPath: String,
    val x: Float,
    val y: Float,
    val width: Float = 320f,
    val height: Float = 240f,
)

data class TableElement(
    val id: String = UUID.randomUUID().toString(),
    val x: Float = 120f,
    val y: Float = 160f,
    val rows: Int = 3,
    val cols: Int = 3,
    val colWidths: List<Float> = List(3) { 126f },
    val rowHeights: List<Float> = List(3) { 48f },
    val cells: List<List<String>> = List(3) { List(3) { "" } },
    val headerRow: Boolean = true,
    val borderColor: Long = 0xFF0B63CE,
    val scaleFactor: Float = 1f,
)

data class BoardPageData(
    val pageId: String = UUID.randomUUID().toString(),
    val pageIndex: Int = 0,
    val background: BoardBackground = BoardBackground.WHITE,
    val gridPattern: GridPattern = GridPattern.GRID,
    val strokes: List<StrokeElement> = emptyList(),
    val shapes: List<ShapeElement> = emptyList(),
    val stickyNotes: List<StickyNoteElement> = emptyList(),
    val texts: List<TextElement> = emptyList(),
    val stamps: List<StampElement> = emptyList(),
    val images: List<ImageElement> = emptyList(),
    val tables: List<TableElement> = emptyList(),
)

data class LaserPoint(
    val x: Float,
    val y: Float,
    val color: Long = 0xFFEF4444,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class BoardTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val background: BoardBackground,
    val gridPattern: GridPattern,
    val splitBoard: Boolean = false,
)

val BuiltInTemplates = listOf(
    BoardTemplate(
        id = "studio_blank",
        title = "Studio Blank",
        subtitle = "Crisp whiteboard",
        background = BoardBackground.WHITE,
        gridPattern = GridPattern.PLAIN,
    ),
    BoardTemplate(
        id = "math_grid",
        title = "Math Grid",
        subtitle = "Graphs & geometry",
        background = BoardBackground.WARM_PAPER,
        gridPattern = GridPattern.GRID,
    ),
    BoardTemplate(
        id = "chalkboard",
        title = "Chalkboard",
        subtitle = "Classic green slate",
        background = BoardBackground.CHALK_GREEN,
        gridPattern = GridPattern.PLAIN,
    ),
    BoardTemplate(
        id = "physics_iso",
        title = "3D Isometric",
        subtitle = "Vectors & diagrams",
        background = BoardBackground.MIDNIGHT_NAVY,
        gridPattern = GridPattern.ISOMETRIC,
    ),
    BoardTemplate(
        id = "blueprint",
        title = "Blueprint",
        subtitle = "Engineering lab",
        background = BoardBackground.SOFT_BLUE,
        gridPattern = GridPattern.GRID,
    ),
    BoardTemplate(
        id = "split_class",
        title = "Split Duel",
        subtitle = "2-student board",
        background = BoardBackground.DARK_SLATE,
        gridPattern = GridPattern.DOTS,
        splitBoard = true,
    ),
)

/**
 * Lightweight zero-dependency JSON serializer optimized for low-RAM Android smart panels.
 * Uses compact float precision (1 decimal place) to cut storage & Wi-Fi packet sizes by ~50%.
 */
object PageSerializer {
    private fun round1(v: Float): Double = Math.round(v * 10.0) / 10.0

    fun strokeToJson(s: StrokeElement): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("t", s.tool.name)
        put("c", s.color)
        put("w", round1(s.strokeWidth))
        put("a", Math.round(s.alpha * 100.0) / 100.0)
        val pts = JSONArray()
        for (p in s.points) {
            pts.put(round1(p.x))
            pts.put(round1(p.y))
            pts.put(Math.round(p.p * 100.0) / 100.0)
        }
        put("p", pts)
    }

    fun strokeFromJson(o: JSONObject): StrokeElement {
        val ptsArr = o.optJSONArray("p") ?: JSONArray()
        val pts = ArrayList<StrokePoint>(ptsArr.length() / 3)
        var i = 0
        while (i + 2 < ptsArr.length()) {
            pts.add(
                StrokePoint(
                    x = ptsArr.optDouble(i, 0.0).toFloat(),
                    y = ptsArr.optDouble(i + 1, 0.0).toFloat(),
                    p = ptsArr.optDouble(i + 2, 1.0).toFloat(),
                )
            )
            i += 3
        }
        val tool = runCatching { DrawingTool.valueOf(o.optString("t", "PEN")) }
            .getOrDefault(DrawingTool.PEN)
        return StrokeElement(
            id = o.optString("id", UUID.randomUUID().toString()),
            tool = tool,
            color = o.optLong("c", 0xFF111827),
            strokeWidth = o.optDouble("w", 6.0).toFloat(),
            alpha = o.optDouble("a", 1.0).toFloat(),
            points = pts,
        )
    }

    fun shapeToJson(s: ShapeElement): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("k", s.kind.name)
        put("sx", round1(s.startX))
        put("sy", round1(s.startY))
        put("ex", round1(s.endX))
        put("ey", round1(s.endY))
        put("c", s.color)
        put("w", round1(s.strokeWidth))
        put("f", s.filled)
        put("sd", s.showDimensions)
        put("u", s.unit.name)
        put("dr", round1(s.depthRatio))
    }

    fun shapeFromJson(o: JSONObject): ShapeElement {
        val kind = runCatching { ShapeKind.valueOf(o.optString("k", "RECT")) }
            .getOrDefault(ShapeKind.RECT)
        val unit = runCatching { MeasureUnit.valueOf(o.optString("u", "CM")) }
            .getOrDefault(MeasureUnit.CM)
        return ShapeElement(
            id = o.optString("id", UUID.randomUUID().toString()),
            kind = kind,
            startX = o.optDouble("sx", 0.0).toFloat(),
            startY = o.optDouble("sy", 0.0).toFloat(),
            endX = o.optDouble("ex", 100.0).toFloat(),
            endY = o.optDouble("ey", 100.0).toFloat(),
            color = o.optLong("c", 0xFF0B63CE),
            strokeWidth = o.optDouble("w", 5.0).toFloat(),
            filled = o.optBoolean("f", false),
            showDimensions = o.optBoolean("sd", kind.is3D),
            unit = unit,
            depthRatio = o.optDouble("dr", 0.45).toFloat(),
        )
    }

    fun noteToJson(n: StickyNoteElement): JSONObject = JSONObject().apply {
        put("id", n.id)
        put("x", round1(n.x))
        put("y", round1(n.y))
        put("w", round1(n.width))
        put("h", round1(n.height))
        put("tx", n.text)
        put("c", n.color)
    }

    fun noteFromJson(o: JSONObject): StickyNoteElement = StickyNoteElement(
        id = o.optString("id", UUID.randomUUID().toString()),
        x = o.optDouble("x", 0.0).toFloat(),
        y = o.optDouble("y", 0.0).toFloat(),
        width = o.optDouble("w", 240.0).toFloat(),
        height = o.optDouble("h", 180.0).toFloat(),
        text = o.optString("tx", ""),
        color = o.optLong("c", 0xFFFEF08A),
    )

    fun textToJson(t: TextElement): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("x", round1(t.x))
        put("y", round1(t.y))
        put("tx", t.text)
        put("c", t.color)
        put("fs", round1(t.fontSize))
    }

    fun textFromJson(o: JSONObject): TextElement = TextElement(
        id = o.optString("id", UUID.randomUUID().toString()),
        x = o.optDouble("x", 0.0).toFloat(),
        y = o.optDouble("y", 0.0).toFloat(),
        text = o.optString("tx", ""),
        color = o.optLong("c", 0xFF111827),
        fontSize = o.optDouble("fs", 28.0).toFloat(),
    )

    fun stampToJson(s: StampElement): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("k", s.stampKey)
        put("lb", s.label)
        put("x", round1(s.x))
        put("y", round1(s.y))
        put("w", round1(s.width))
        put("h", round1(s.height))
        put("c", s.color)
        put("ex", s.extraData)
    }

    fun stampFromJson(o: JSONObject): StampElement = StampElement(
        id = o.optString("id", UUID.randomUUID().toString()),
        stampKey = o.optString("k", "axes"),
        label = o.optString("lb", "Diagram"),
        x = o.optDouble("x", 0.0).toFloat(),
        y = o.optDouble("y", 0.0).toFloat(),
        width = o.optDouble("w", 240.0).toFloat(),
        height = o.optDouble("h", 180.0).toFloat(),
        color = o.optLong("c", 0xFF0B63CE),
        extraData = o.optString("ex", ""),
    )

    fun imageToJson(img: ImageElement): JSONObject = JSONObject().apply {
        put("id", img.id)
        put("lp", img.localPath)
        put("x", round1(img.x))
        put("y", round1(img.y))
        put("w", round1(img.width))
        put("h", round1(img.height))
    }

    fun imageFromJson(o: JSONObject): ImageElement = ImageElement(
        id = o.optString("id", UUID.randomUUID().toString()),
        localPath = o.optString("lp", ""),
        x = o.optDouble("x", 0.0).toFloat(),
        y = o.optDouble("y", 0.0).toFloat(),
        width = o.optDouble("w", 320.0).toFloat(),
        height = o.optDouble("h", 240.0).toFloat(),
    )

    fun tableToJson(t: TableElement): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("x", round1(t.x))
        put("y", round1(t.y))
        put("r", t.rows)
        put("c", t.cols)
        put("hr", t.headerRow)
        put("bc", t.borderColor)
        put("sf", round1(t.scaleFactor))
        put("cw", JSONArray().apply { t.colWidths.forEach { put(round1(it)) } })
        put("rh", JSONArray().apply { t.rowHeights.forEach { put(round1(it)) } })
        put("cells", JSONArray().apply {
            t.cells.forEach { row ->
                put(JSONArray().apply { row.forEach { put(it) } })
            }
        })
    }

    fun tableFromJson(o: JSONObject): TableElement {
        val rows = o.optInt("r", 3).coerceIn(1, 20)
        val cols = o.optInt("c", 3).coerceIn(1, 12)
        val cwArr = o.optJSONArray("cw")
        val colWidths = List(cols) { i ->
            cwArr?.optDouble(i, 126.0)?.toFloat()?.coerceIn(60f, 500f) ?: 126f
        }
        val rhArr = o.optJSONArray("rh")
        val rowHeights = List(rows) { i ->
            rhArr?.optDouble(i, 48.0)?.toFloat()?.coerceIn(36f, 400f) ?: 48f
        }
        val cellsArr = o.optJSONArray("cells")
        val cells = List(rows) { r ->
            val rowArr = cellsArr?.optJSONArray(r)
            List(cols) { c -> rowArr?.optString(c, "") ?: "" }
        }
        return TableElement(
            id = o.optString("id", UUID.randomUUID().toString()),
            x = o.optDouble("x", 120.0).toFloat(),
            y = o.optDouble("y", 160.0).toFloat(),
            rows = rows,
            cols = cols,
            colWidths = colWidths,
            rowHeights = rowHeights,
            cells = cells,
            headerRow = o.optBoolean("hr", true),
            borderColor = o.optLong("bc", 0xFF0B63CE),
            scaleFactor = o.optDouble("sf", 1.0).toFloat().coerceIn(0.6f, 2.5f),
        )
    }

    fun serializePage(page: BoardPageData): String = JSONObject().apply {
        put("bg", page.background.name)
        put("gp", page.gridPattern.name)
        put("strokes", JSONArray().apply { page.strokes.forEach { put(strokeToJson(it)) } })
        put("shapes", JSONArray().apply { page.shapes.forEach { put(shapeToJson(it)) } })
        put("notes", JSONArray().apply { page.stickyNotes.forEach { put(noteToJson(it)) } })
        put("texts", JSONArray().apply { page.texts.forEach { put(textToJson(it)) } })
        put("stamps", JSONArray().apply { page.stamps.forEach { put(stampToJson(it)) } })
        put("images", JSONArray().apply { page.images.forEach { put(imageToJson(it)) } })
        put("tables", JSONArray().apply { page.tables.forEach { put(tableToJson(it)) } })
    }.toString()

    fun deserializePage(pageId: String, pageIndex: Int, json: String): BoardPageData {
        if (json.isBlank()) return BoardPageData(pageId = pageId, pageIndex = pageIndex)
        return runCatching {
            val o = JSONObject(json)
            val bg = runCatching { BoardBackground.valueOf(o.optString("bg", "WHITE")) }
                .getOrDefault(BoardBackground.WHITE)
            val gp = runCatching { GridPattern.valueOf(o.optString("gp", "GRID")) }
                .getOrDefault(GridPattern.GRID)

            val strokes = mutableListOf<StrokeElement>()
            o.optJSONArray("strokes")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { strokes.add(strokeFromJson(it)) }
            }
            val shapes = mutableListOf<ShapeElement>()
            o.optJSONArray("shapes")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { shapes.add(shapeFromJson(it)) }
            }
            val notes = mutableListOf<StickyNoteElement>()
            o.optJSONArray("notes")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { notes.add(noteFromJson(it)) }
            }
            val texts = mutableListOf<TextElement>()
            o.optJSONArray("texts")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { texts.add(textFromJson(it)) }
            }
            val stamps = mutableListOf<StampElement>()
            o.optJSONArray("stamps")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { stamps.add(stampFromJson(it)) }
            }
            val images = mutableListOf<ImageElement>()
            o.optJSONArray("images")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { images.add(imageFromJson(it)) }
            }
            val tables = mutableListOf<TableElement>()
            o.optJSONArray("tables")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { tables.add(tableFromJson(it)) }
            }
            BoardPageData(
                pageId = pageId,
                pageIndex = pageIndex,
                background = bg,
                gridPattern = gp,
                strokes = strokes,
                shapes = shapes,
                stickyNotes = notes,
                texts = texts,
                stamps = stamps,
                images = images,
                tables = tables,
            )
        }.getOrDefault(BoardPageData(pageId = pageId, pageIndex = pageIndex))
    }
}

fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq < 0.001f) return (p - a).getDistance()
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * dx
    val projY = a.y + t * dy
    val rx = p.x - projX
    val ry = p.y - projY
    return kotlin.math.sqrt(rx * rx + ry * ry)
}
