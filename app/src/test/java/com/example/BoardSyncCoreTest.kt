package com.example

import androidx.compose.ui.geometry.Offset
import com.example.data.BoardPageData
import com.example.data.MeasureUnit
import com.example.data.PageSerializer
import com.example.data.ShapeKind
import com.example.data.StrokePoint
import com.example.data.TableElement
import com.example.data.TextbookDiagramCatalog
import com.example.math.EquationFormatter
import com.example.math.Geometry3DCalculator
import com.example.math.MathEngine
import com.example.math.ShapeRecognizer
import com.example.science.PeriodicTableData
import com.example.ui.canvas.InstrumentSnapping
import com.example.ui.canvas.RulerInstrumentState
import com.example.ui.canvas.StylusInputHelper
import com.example.update.ApkCompatibilityResult
import com.example.update.evaluateApkCompatibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class BoardSyncCoreTest {

    @Test
    fun `math engine evaluates arithmetic and trig expressions`() {
        assertEquals(14.0, MathEngine.evaluate("2 + 3 * 4"), 1e-6)
        assertEquals(1.0, MathEngine.evaluate("sin(pi/2)"), 1e-6)
        assertEquals(4.0, MathEngine.evaluate("sqrt(16)"), 1e-6)
        assertEquals(2.0, MathEngine.evaluate("log(100)"), 1e-6)
        assertEquals(9.0, MathEngine.evaluate("x^2", xValue = 3.0), 1e-6)
        assertEquals("42", MathEngine.formatResult(42.0))
    }

    @Test
    fun `unit converter handles length and temperature`() {
        assertEquals(250.0, MathEngine.convertUnit(2.5, "m", "cm", MathEngine.UnitCategory.LENGTH), 1e-6)
        assertEquals(212.0, MathEngine.convertUnit(100.0, "°C", "°F", MathEngine.UnitCategory.TEMP), 1e-6)
        assertEquals(273.15, MathEngine.convertUnit(0.0, "°C", "K", MathEngine.UnitCategory.TEMP), 1e-6)
    }

    @Test
    fun `periodic table contains all 118 elements`() {
        assertEquals(118, PeriodicTableData.elements.size)
        assertEquals("H", PeriodicTableData.elements.first().symbol)
        assertEquals("Og", PeriodicTableData.elements.last().symbol)
        assertTrue(PeriodicTableData.elements.any { it.symbol == "Au" && it.number == 79 })
    }

    @Test
    fun `shape recognizer detects line and circle`() {
        val linePts = (0..12).map { i -> StrokePoint(i * 20f, 100f + (i % 2) * 1.5f) }
        val line = ShapeRecognizer.recognize(linePts, 0xFF0B63CE, 5f)
        assertNotNull(line)
        assertEquals(ShapeKind.LINE, line?.kind)

        val circlePts = (0..24).map { i ->
            val a = (i / 24.0) * 2.0 * PI
            StrokePoint(200f + (80f * cos(a)).toFloat(), 200f + (80f * sin(a)).toFloat())
        }
        val circle = ShapeRecognizer.recognize(circlePts, 0xFF0F766E, 5f)
        assertNotNull(circle)
        assertEquals(ShapeKind.CIRCLE, circle?.kind)
    }

    @Test
    fun `3d geometry calculator computes cone cylinder and cube metrics in chosen units`() {
        val coneCm = Geometry3DCalculator.buildShapeMetricsFromValues(ShapeKind.CONE, 3.0, 4.0, MeasureUnit.CM)
        assertEquals("Cone", coneCm.title)
        assertTrue(coneCm.primaryDimensions.contains("l=5cm"))
        assertTrue(coneCm.volumeOrArea.contains("cm³"))
        assertTrue(coneCm.surfaceOrPerimeter.contains("cm²"))

        val cylM = Geometry3DCalculator.buildShapeMetricsFromValues(ShapeKind.CYLINDER, 2.0, 5.0, MeasureUnit.M)
        assertTrue(cylM.volumeOrArea.contains("62.8"))
        assertTrue(cylM.volumeOrArea.contains("m³"))

        val cubeIn = Geometry3DCalculator.buildShapeMetricsFromValues(ShapeKind.CUBE, 3.0, 3.0, MeasureUnit.IN)
        assertEquals("V = 27 in³", cubeIn.volumeOrArea)
        assertEquals("SA = 54 in²", cubeIn.surfaceOrPerimeter)
    }

    @Test
    fun `quadratic solver handles real repeated complex and linear cases`() {
        val realTwo = Geometry3DCalculator.solveQuadratic(1.0, -5.0, 6.0)
        assertEquals("2 real roots", realTwo.summary)
        assertTrue(realTwo.rootsLine.contains("3") && realTwo.rootsLine.contains("2"))

        val repeated = Geometry3DCalculator.solveQuadratic(1.0, 2.0, 1.0)
        assertEquals("1 repeated real root", repeated.summary)
        assertTrue(repeated.rootsLine.contains("-1"))

        val complex = Geometry3DCalculator.solveQuadratic(1.0, 0.0, 4.0)
        assertEquals("2 complex roots", complex.summary)
        assertTrue(complex.rootsLine.contains("2i"))

        val linear = Geometry3DCalculator.solveQuadratic(0.0, 2.0, -8.0)
        assertEquals("Linear equation", linear.summary)
        assertEquals("x = 4", linear.rootsLine)
    }

    @Test
    fun `equation formatter recognizes and styles math and science equations`() {
        assertTrue(EquationFormatter.looksLikeEquation("x^2 + 2x + 1 = 0"))
        assertTrue(EquationFormatter.looksLikeEquation("2H2 + O2 -> 2H2O"))
        assertEquals("x² + 2x + 1 = 0", EquationFormatter.format("x^2 + 2x + 1 = 0", onlyIfEquation = true))
        assertEquals("2H₂ + O₂ → 2H₂O", EquationFormatter.format("2H2 + O2 -> 2H2O", onlyIfEquation = true))
        assertEquals("√(a² + b²)", EquationFormatter.format("sqrt(a^2 + b^2)", onlyIfEquation = true))
        assertEquals("Ca(OH)₂", EquationFormatter.format("Ca(OH)2"))
        // Plain prose stays untouched when onlyIfEquation = true
        assertEquals("Hello world", EquationFormatter.format("Hello world", onlyIfEquation = true))
    }

    @Test
    fun `ruler snapping locks start near zero and measures exact line length`() {
        val ruler = RulerInstrumentState(initialX = 100f, initialY = 200f, initialAngleDeg = 0f).apply {
            widthPx = 600f
            heightPx = 100f
        }
        val snap = InstrumentSnapping.trySnapToRuler(
            rawStartScreen = Offset(112f, 208f), // close to 0 mark on top edge
            rawEndScreen = Offset(300f, 224f),   // 200px from 0 mark = 5 cm on 15cm/600px ruler
            ruler = ruler,
            unit = MeasureUnit.CM,
            rulerTotalCm = 15.0,
        )
        assertNotNull(snap)
        assertEquals(100f, snap!!.start.x, 0.5f)
        assertEquals(200f, snap.start.y, 0.5f)
        assertEquals(300f, snap.end.x, 0.5f)
        assertEquals(200f, snap.end.y, 0.5f)
        assertTrue(snap.label.contains("0 → 5 cm"))
    }

    @Test
    fun `textbook diagram catalog matches english gujarati transliteration and typos offline`() {
        assertEquals(44, TextbookDiagramCatalog.allDiagrams.size)
        assertEquals("food_web", TextbookDiagramCatalog.search("Foodweb").firstOrNull()?.id)
        assertEquals("food_web", TextbookDiagramCatalog.search("આહારજાળ").firstOrNull()?.id)
        assertEquals("food_web", TextbookDiagramCatalog.search("અહરજાળ").firstOrNull()?.id)
        assertEquals("food_web", TextbookDiagramCatalog.search("aharjal").firstOrNull()?.id)
        assertEquals("male_reproductive", TextbookDiagramCatalog.search("Male reproductive system").firstOrNull()?.id)
        assertEquals("male_reproductive", TextbookDiagramCatalog.search("નર પ્રજનનતંત્ર").firstOrNull()?.id)
        assertEquals("female_reproductive", TextbookDiagramCatalog.search("Female reproductive system").firstOrNull()?.id)
        assertTrue(TextbookDiagramCatalog.suggestForText("Today we learn Foodweb").any { it.id == "food_web" })
        assertTrue(TextbookDiagramCatalog.suggestForText("અહરજાળ વિશે સમજાવો").any { it.id == "food_web" })
        assertTrue(TextbookDiagramCatalog.suggestForText("Draw human heart").any { it.id == "human_heart" })
    }

    @Test
    fun `apk compatibility checker catches package downgrade and signature conflicts`() {
        val pkg = "com.aistudio.boardsync.kptvxm"
        val certA = "1E799DD63DEC69575489324A4F06A11549ABFF18B303F67EA9A362706C008968"
        val certB = "AABBCCDDEEFF00112233445566778899AABBCCDDEEFF00112233445566778899"

        // Matching package, newer build, matching signature (case-insensitive)
        assertEquals(
            ApkCompatibilityResult.Compatible,
            evaluateApkCompatibility(pkg, 3L, setOf(certA), pkg, 4L, setOf(certA.lowercase())),
        )

        // Key rotation overlap stays compatible
        assertEquals(
            ApkCompatibilityResult.Compatible,
            evaluateApkCompatibility(pkg, 3L, setOf(certA), pkg, 4L, setOf(certA, certB)),
        )

        // Missing cert info does not falsely block legitimate updates
        assertEquals(
            ApkCompatibilityResult.Compatible,
            evaluateApkCompatibility(pkg, 3L, emptySet(), pkg, 4L, setOf(certA)),
        )

        // Package mismatch blocked
        val pkgMismatch = evaluateApkCompatibility(pkg, 3L, setOf(certA), "com.other.app", 4L, setOf(certA))
        assertTrue(pkgMismatch is ApkCompatibilityResult.Incompatible)
        assertTrue((pkgMismatch as ApkCompatibilityResult.Incompatible).message.contains("Package mismatch"))

        // Downgrade blocked
        val downgrade = evaluateApkCompatibility(pkg, 5L, setOf(certA), pkg, 4L, setOf(certA))
        assertTrue(downgrade is ApkCompatibilityResult.Incompatible)
        assertTrue((downgrade as ApkCompatibilityResult.Incompatible).message.contains("older"))

        // Different signing key blocked with actionable reinstall message
        val sigConflict = evaluateApkCompatibility(pkg, 3L, setOf(certA), pkg, 4L, setOf(certB))
        assertTrue(sigConflict is ApkCompatibilityResult.Incompatible)
        assertTrue((sigConflict as ApkCompatibilityResult.Incompatible).message.contains("different key"))
        assertTrue(sigConflict.message.contains("Uninstall"))
    }

    @Test
    fun `stylus helper normalizes pressure tilt and smart palm rejection`() {
        val light = StylusInputHelper.normalizeStylusPressure(0.05f)
        val medium = StylusInputHelper.normalizeStylusPressure(0.5f)
        val heavy = StylusInputHelper.normalizeStylusPressure(1.0f)
        assertTrue(light < medium && medium < heavy)
        assertTrue(light >= 0.32f && heavy <= 1.55f)
        assertEquals(0.35f, StylusInputHelper.normalizeStylusPressure(Float.NaN), 1e-4f)

        val upright = StylusInputHelper.normalizeStylusPressure(0.6f, tiltRad = 0.0f, useTiltBoost = true)
        val tilted = StylusInputHelper.normalizeStylusPressure(0.6f, tiltRad = 1.0f, useTiltBoost = true)
        assertTrue(tilted > upright)

        // Palm rejection while stylus is down, hovering, or within cooldown
        assertTrue(StylusInputHelper.shouldRejectFingerTouch(1000L, 900L, isStylusHovering = false, isStylusDown = false, stylusOnlyMode = false))
        assertTrue(StylusInputHelper.shouldRejectFingerTouch(5000L, 100L, isStylusHovering = true, isStylusDown = false, stylusOnlyMode = false))
        assertTrue(StylusInputHelper.shouldRejectFingerTouch(5000L, 100L, isStylusHovering = false, isStylusDown = true, stylusOnlyMode = false))
        assertTrue(StylusInputHelper.shouldRejectFingerTouch(5000L, 0L, isStylusHovering = false, isStylusDown = false, stylusOnlyMode = true))
        // After cooldown expires in auto mode, finger input works again
        assertTrue(!StylusInputHelper.shouldRejectFingerTouch(2000L, 900L, isStylusHovering = false, isStylusDown = false, stylusOnlyMode = false))

        // Pressure variation detection
        val uniformFinger = listOf(StrokePoint(0f, 0f, 1f), StrokePoint(10f, 10f, 1f))
        val stylusRamp = listOf(StrokePoint(0f, 0f, 0.35f), StrokePoint(10f, 10f, 1.15f))
        assertTrue(!StylusInputHelper.hasPressureVariation(uniformFinger))
        assertTrue(StylusInputHelper.hasPressureVariation(stylusRamp))
        val wLight = StylusInputHelper.computeSegmentWidth(10f, 0.4f, 0.4f, hasRealPressure = true)
        val wHeavy = StylusInputHelper.computeSegmentWidth(10f, 1.2f, 1.2f, hasRealPressure = true)
        assertTrue(wHeavy > wLight)
    }
}
