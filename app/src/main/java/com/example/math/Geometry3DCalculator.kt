package com.example.math

import com.example.data.MeasureUnit
import com.example.data.ShapeElement
import com.example.data.ShapeKind
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

data class ShapeMetrics(
    val title: String,
    val primaryDimensions: String,
    val volumeOrArea: String,
    val surfaceOrPerimeter: String,
    val formulaHint: String,
)

data class QuadraticSolution(
    val equationText: String,
    val discriminant: Double,
    val summary: String,
    val rootsLine: String,
    val vertexLine: String,
    val plotExpression: String,
)

/**
 * Pure-Kotlin geometry measurement engine for both 3D solids drawn in 2D and 2D plane shapes,
 * automatically scaled to any chosen measurement unit (mm, cm, m, in, ft), plus a Quadratic Equation Solver.
 */
object Geometry3DCalculator {

    private fun fmt(v: Double): String {
        val absV = abs(v)
        return when {
            absV >= 1000 -> String.format(Locale.US, "%.0f", v)
            absV >= 100 -> String.format(Locale.US, "%.1f", v)
            absV >= 10 -> String.format(Locale.US, "%.1f", v)
            absV >= 1 -> String.format(Locale.US, "%.2f", v)
            else -> String.format(Locale.US, "%.3f", v)
        }.trimEnd('0').trimEnd('.')
            .ifEmpty { "0" }
    }

    fun calculateShapeMetrics(shape: ShapeElement): ShapeMetrics {
        val scale = shape.unit.unitsPer100Px * 4.0 // 100px = 4cm default visual ruler scale
        val u = shape.unit.symbol
        val rawW = abs(shape.endX - shape.startX).toDouble().coerceAtLeast(1.0)
        val rawH = abs(shape.endY - shape.startY).toDouble().coerceAtLeast(1.0)
        val w = (rawW / 100.0) * scale
        val h = (rawH / 100.0) * scale
        val r = w / 2.0
        val d = (w * shape.depthRatio.toDouble().coerceIn(0.25, 0.75))

        return when (shape.kind) {
            ShapeKind.CONE -> {
                val slant = sqrt(r * r + h * h)
                val vol = (1.0 / 3.0) * PI * r * r * h
                val sa = PI * r * (r + slant)
                ShapeMetrics(
                    title = "Cone",
                    primaryDimensions = "r=${fmt(r)}$u  h=${fmt(h)}$u  l=${fmt(slant)}$u",
                    volumeOrArea = "V = ${fmt(vol)} $u³",
                    surfaceOrPerimeter = "SA = ${fmt(sa)} $u²",
                    formulaHint = "V = ⅓πr²h",
                )
            }
            ShapeKind.CYLINDER -> {
                val vol = PI * r * r * h
                val sa = 2.0 * PI * r * (r + h)
                ShapeMetrics(
                    title = "Cylinder",
                    primaryDimensions = "r=${fmt(r)}$u  h=${fmt(h)}$u",
                    volumeOrArea = "V = ${fmt(vol)} $u³",
                    surfaceOrPerimeter = "SA = ${fmt(sa)} $u²",
                    formulaHint = "V = πr²h",
                )
            }
            ShapeKind.SPHERE -> {
                val sr = min(w, h) / 2.0
                val vol = (4.0 / 3.0) * PI * sr.pow(3)
                val sa = 4.0 * PI * sr * sr
                ShapeMetrics(
                    title = "Sphere",
                    primaryDimensions = "r=${fmt(sr)}$u  d=${fmt(sr * 2)}$u",
                    volumeOrArea = "V = ${fmt(vol)} $u³",
                    surfaceOrPerimeter = "SA = ${fmt(sa)} $u²",
                    formulaHint = "V = ⁴⁄₃πr³",
                )
            }
            ShapeKind.HEMISPHERE -> {
                val hr = min(w / 2.0, h)
                val vol = (2.0 / 3.0) * PI * hr.pow(3)
                val sa = 3.0 * PI * hr * hr
                ShapeMetrics(
                    title = "Hemisphere",
                    primaryDimensions = "r=${fmt(hr)}$u",
                    volumeOrArea = "V = ${fmt(vol)} $u³",
                    surfaceOrPerimeter = "TSA = ${fmt(sa)} $u²",
                    formulaHint = "V = ⅔πr³",
                )
            }
            ShapeKind.CUBE -> {
                val a = min(w, h) * 0.72
                val vol = a.pow(3)
                val sa = 6.0 * a * a
                ShapeMetrics(
                    title = "Cube",
                    primaryDimensions = "a=${fmt(a)}$u",
                    volumeOrArea = "V = ${fmt(vol)} $u³",
                    surfaceOrPerimeter = "SA = ${fmt(sa)} $u²",
                    formulaHint = "V = a³",
                )
            }
            ShapeKind.CUBOID -> {
                val vol = w * d * h
                val sa = 2.0 * (w * d + w * h + d * h)
                ShapeMetrics(
                    title = "Cuboid",
                    primaryDimensions = "l=${fmt(w)}$u  w=${fmt(d)}$u  h=${fmt(h)}$u",
                    volumeOrArea = "V = ${fmt(vol)} $u³",
                    surfaceOrPerimeter = "SA = ${fmt(sa)} $u²",
                    formulaHint = "V = l·w·h",
                )
            }
            ShapeKind.PYRAMID -> {
                val base = w * 0.85
                val slant = sqrt((base / 2.0).pow(2) + h * h)
                val vol = (1.0 / 3.0) * base * base * h
                val sa = base * base + 2.0 * base * slant
                ShapeMetrics(
                    title = "Square Pyramid",
                    primaryDimensions = "a=${fmt(base)}$u  h=${fmt(h)}$u  l=${fmt(slant)}$u",
                    volumeOrArea = "V = ${fmt(vol)} $u³",
                    surfaceOrPerimeter = "SA = ${fmt(sa)} $u²",
                    formulaHint = "V = ⅓a²h",
                )
            }
            ShapeKind.PRISM -> {
                val triArea = 0.5 * w * h
                val side = sqrt((w / 2.0).pow(2) + h * h)
                val perim = w + 2.0 * side
                val vol = triArea * d
                val sa = 2.0 * triArea + perim * d
                ShapeMetrics(
                    title = "Triangular Prism",
                    primaryDimensions = "b=${fmt(w)}$u  h=${fmt(h)}$u  L=${fmt(d)}$u",
                    volumeOrArea = "V = ${fmt(vol)} $u³",
                    surfaceOrPerimeter = "SA = ${fmt(sa)} $u²",
                    formulaHint = "V = ½b·h·L",
                )
            }
            ShapeKind.CIRCLE -> {
                val cr = min(w, h) / 2.0
                ShapeMetrics(
                    title = "Circle",
                    primaryDimensions = "r=${fmt(cr)}$u  d=${fmt(cr * 2)}$u",
                    volumeOrArea = "A = ${fmt(PI * cr * cr)} $u²",
                    surfaceOrPerimeter = "C = ${fmt(2 * PI * cr)} $u",
                    formulaHint = "A = πr²",
                )
            }
            ShapeKind.RECT, ShapeKind.ROUNDED_RECT -> {
                ShapeMetrics(
                    title = "Rectangle",
                    primaryDimensions = "${fmt(w)}$u × ${fmt(h)}$u",
                    volumeOrArea = "A = ${fmt(w * h)} $u²",
                    surfaceOrPerimeter = "P = ${fmt(2 * (w + h))} $u",
                    formulaHint = "A = w·h",
                )
            }
            ShapeKind.TRIANGLE -> {
                val side = sqrt((w / 2.0).pow(2) + h * h)
                ShapeMetrics(
                    title = "Triangle",
                    primaryDimensions = "b=${fmt(w)}$u  h=${fmt(h)}$u",
                    volumeOrArea = "A = ${fmt(0.5 * w * h)} $u²",
                    surfaceOrPerimeter = "P = ${fmt(w + 2 * side)} $u",
                    formulaHint = "A = ½b·h",
                )
            }
            ShapeKind.RIGHT_TRIANGLE -> {
                val hyp = sqrt(w * w + h * h)
                ShapeMetrics(
                    title = "Right Triangle",
                    primaryDimensions = "a=${fmt(h)}$u  b=${fmt(w)}$u  c=${fmt(hyp)}$u",
                    volumeOrArea = "A = ${fmt(0.5 * w * h)} $u²",
                    surfaceOrPerimeter = "P = ${fmt(w + h + hyp)} $u",
                    formulaHint = "a² + b² = c²",
                )
            }
            ShapeKind.LINE, ShapeKind.ARROW, ShapeKind.DOUBLE_ARROW, ShapeKind.DASHED_LINE -> {
                val len = sqrt(w * w + h * h)
                ShapeMetrics(
                    title = "Segment",
                    primaryDimensions = "L = ${fmt(len)} $u",
                    volumeOrArea = "Δx=${fmt(w)}$u  Δy=${fmt(h)}$u",
                    surfaceOrPerimeter = "",
                    formulaHint = "d = √(Δx²+Δy²)",
                )
            }
            else -> {
                ShapeMetrics(
                    title = shape.kind.label,
                    primaryDimensions = "${fmt(w)}$u × ${fmt(h)}$u",
                    volumeOrArea = "",
                    surfaceOrPerimeter = "",
                    formulaHint = "",
                )
            }
        }
    }

    fun buildShapeMetricsFromValues(
        kind: ShapeKind,
        primary: Double,
        secondary: Double,
        unit: MeasureUnit,
    ): ShapeMetrics {
        val u = unit.symbol
        val p = max(primary, 0.1)
        val s = max(secondary, 0.1)
        return when (kind) {
            ShapeKind.CONE -> {
                val slant = sqrt(p * p + s * s)
                ShapeMetrics(
                    "Cone",
                    "r=${fmt(p)}$u  h=${fmt(s)}$u  l=${fmt(slant)}$u",
                    "V = ${fmt((1.0 / 3.0) * PI * p * p * s)} $u³",
                    "SA = ${fmt(PI * p * (p + slant))} $u²",
                    "V = ⅓πr²h",
                )
            }
            ShapeKind.CYLINDER -> ShapeMetrics(
                "Cylinder",
                "r=${fmt(p)}$u  h=${fmt(s)}$u",
                "V = ${fmt(PI * p * p * s)} $u³",
                "SA = ${fmt(2 * PI * p * (p + s))} $u²",
                "V = πr²h",
            )
            ShapeKind.SPHERE -> ShapeMetrics(
                "Sphere",
                "r=${fmt(p)}$u  d=${fmt(p * 2)}$u",
                "V = ${fmt((4.0 / 3.0) * PI * p.pow(3))} $u³",
                "SA = ${fmt(4 * PI * p * p)} $u²",
                "V = ⁴⁄₃πr³",
            )
            ShapeKind.HEMISPHERE -> ShapeMetrics(
                "Hemisphere",
                "r=${fmt(p)}$u",
                "V = ${fmt((2.0 / 3.0) * PI * p.pow(3))} $u³",
                "TSA = ${fmt(3 * PI * p * p)} $u²",
                "V = ⅔πr³",
            )
            ShapeKind.CUBE -> ShapeMetrics(
                "Cube",
                "a=${fmt(p)}$u",
                "V = ${fmt(p.pow(3))} $u³",
                "SA = ${fmt(6 * p * p)} $u²",
                "V = a³",
            )
            ShapeKind.CUBOID -> {
                val d = p * 0.65
                ShapeMetrics(
                    "Cuboid",
                    "l=${fmt(p)}$u  w=${fmt(d)}$u  h=${fmt(s)}$u",
                    "V = ${fmt(p * d * s)} $u³",
                    "SA = ${fmt(2 * (p * d + p * s + d * s))} $u²",
                    "V = l·w·h",
                )
            }
            ShapeKind.PYRAMID -> {
                val slant = sqrt((p / 2.0).pow(2) + s * s)
                ShapeMetrics(
                    "Square Pyramid",
                    "a=${fmt(p)}$u  h=${fmt(s)}$u  l=${fmt(slant)}$u",
                    "V = ${fmt((1.0 / 3.0) * p * p * s)} $u³",
                    "SA = ${fmt(p * p + 2 * p * slant)} $u²",
                    "V = ⅓a²h",
                )
            }
            ShapeKind.PRISM -> {
                val triArea = 0.5 * p * s
                val side = sqrt((p / 2.0).pow(2) + s * s)
                val len = p * 0.8
                ShapeMetrics(
                    "Tri Prism",
                    "b=${fmt(p)}$u  h=${fmt(s)}$u  L=${fmt(len)}$u",
                    "V = ${fmt(triArea * len)} $u³",
                    "SA = ${fmt(2 * triArea + (p + 2 * side) * len)} $u²",
                    "V = ½b·h·L",
                )
            }
            else -> ShapeMetrics(kind.label, "${fmt(p)}$u × ${fmt(s)}$u", "A = ${fmt(p * s)} $u²", "P = ${fmt(2 * (p + s))} $u", "")
        }
    }

    fun solveQuadratic(a: Double, b: Double, c: Double): QuadraticSolution {
        val eqText = "${fmt(a)}x² + ${fmt(b)}x + ${fmt(c)} = 0"
        val plot = "${fmt(a)}*x^2 + ${fmt(b)}*x + ${fmt(c)}"
        if (abs(a) < 1e-9) {
            if (abs(b) < 1e-9) {
                return QuadraticSolution(
                    equationText = "${fmt(c)} = 0",
                    discriminant = 0.0,
                    summary = if (abs(c) < 1e-9) "Infinite solutions" else "No solution",
                    rootsLine = "Constant equation",
                    vertexLine = "No vertex (linear/const)",
                    plotExpression = fmt(c),
                )
            }
            val x = -c / b
            return QuadraticSolution(
                equationText = "${fmt(b)}x + ${fmt(c)} = 0",
                discriminant = 0.0,
                summary = "Linear equation",
                rootsLine = "x = ${fmt(x)}",
                vertexLine = "Slope m = ${fmt(b)}",
                plotExpression = "${fmt(b)}*x + ${fmt(c)}",
            )
        }
        val disc = b * b - 4 * a * c
        val vx = -b / (2 * a)
        val vy = a * vx * vx + b * vx + c
        val (summary, roots) = when {
            disc > 1e-9 -> {
                val r1 = (-b + sqrt(disc)) / (2 * a)
                val r2 = (-b - sqrt(disc)) / (2 * a)
                "2 real roots" to "x₁ = ${fmt(r1)},  x₂ = ${fmt(r2)}"
            }
            abs(disc) <= 1e-9 -> {
                val r = -b / (2 * a)
                "1 repeated real root" to "x = ${fmt(r)}"
            }
            else -> {
                val real = -b / (2 * a)
                val imag = sqrt(-disc) / (2 * a)
                "2 complex roots" to "x = ${fmt(real)} ± ${fmt(abs(imag))}i"
            }
        }
        return QuadraticSolution(
            equationText = eqText,
            discriminant = disc,
            summary = summary,
            rootsLine = roots,
            vertexLine = "Vertex (${fmt(vx)}, ${fmt(vy)})",
            plotExpression = plot,
        )
    }
}
