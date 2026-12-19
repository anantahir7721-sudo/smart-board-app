package com.example.math

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure-Kotlin recursive descent math expression parser & evaluator.
 * Safe (no eval/WebView), blazing fast, tiny RAM footprint for older smart panels.
 * Supports: + - * / ^ % ( ) constants: pi, e, variable: x
 * Functions: sin, cos, tan, asin, acos, atan, sqrt, abs, ln, log, exp, floor, ceil, round
 */
object MathEngine {

    fun evaluate(expression: String, xValue: Double = 0.0): Double {
        val cleaned = expression
            .lowercase()
            .replace("π", "pi")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(" ", "")
        if (cleaned.isEmpty()) return Double.NaN
        return Parser(cleaned, xValue).parse()
    }

    fun formatResult(value: Double): String {
        if (value.isNaN()) return "Error"
        if (value.isInfinite()) return if (value > 0) "∞" else "-∞"
        val rounded = round(value)
        return if (abs(value - rounded) < 1e-9 && abs(value) < 1e12) {
            rounded.toLong().toString()
        } else {
            val str = String.format(java.util.Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
            if (str == "-0") "0" else str
        }
    }

    fun sampleFunction(
        expression: String,
        xMin: Double,
        xMax: Double,
        steps: Int = 180,
    ): List<Pair<Double, Double>> {
        val pts = ArrayList<Pair<Double, Double>>(steps + 1)
        val dx = (xMax - xMin) / steps.toDouble()
        for (i in 0..steps) {
            val x = xMin + i * dx
            val y = runCatching { evaluate(expression, x) }.getOrDefault(Double.NaN)
            pts.add(x to y)
        }
        return pts
    }

    private class Parser(private val src: String, private val xValue: Double) {
        private var pos = 0

        fun parse(): Double {
            val v = parseExpression()
            return if (pos < src.length) Double.NaN else v
        }

        private fun peek(): Char = if (pos < src.length) src[pos] else '\u0000'
        private fun consume(): Char = src[pos++]

        private fun parseExpression(): Double {
            var v = parseTerm()
            while (pos < src.length) {
                when (peek()) {
                    '+' -> { consume(); v += parseTerm() }
                    '-' -> { consume(); v -= parseTerm() }
                    else -> break
                }
            }
            return v
        }

        private fun parseTerm(): Double {
            var v = parseUnary()
            while (pos < src.length) {
                when (peek()) {
                    '*' -> { consume(); v *= parseUnary() }
                    '/' -> {
                        consume()
                        val d = parseUnary()
                        v = if (abs(d) < 1e-12) Double.NaN else v / d
                    }
                    '%' -> { consume(); v %= parseUnary() }
                    else -> break
                }
            }
            return v
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                '+' -> { consume(); parseUnary() }
                '-' -> { consume(); -parseUnary() }
                else -> parsePower()
            }
        }

        private fun parsePower(): Double {
            var base = parseFactor()
            if (peek() == '^') {
                consume()
                val expVal = parseUnary()
                base = base.pow(expVal)
            }
            return base
        }

        private fun parseFactor(): Double {
            val c = peek()
            if (c == '(') {
                consume()
                val v = parseExpression()
                if (peek() == ')') consume()
                return v
            }
            if (c.isDigit() || c == '.') {
                val start = pos
                while (peek().isDigit() || peek() == '.') consume()
                return src.substring(start, pos).toDoubleOrNull() ?: Double.NaN
            }
            if (c.isLetter()) {
                val start = pos
                while (peek().isLetter()) consume()
                val ident = src.substring(start, pos)
                val value = when (ident) {
                    "x" -> xValue
                    "pi" -> PI
                    "e" -> Math.E
                    else -> {
                        val arg = if (peek() == '(') {
                            consume()
                            val inner = parseExpression()
                            if (peek() == ')') consume()
                            inner
                        } else {
                            parseUnary()
                        }
                        when (ident) {
                            "sin" -> sin(arg)
                            "cos" -> cos(arg)
                            "tan" -> tan(arg)
                            "asin" -> asin(arg)
                            "acos" -> acos(arg)
                            "atan" -> atan(arg)
                            "sqrt" -> if (arg < 0) Double.NaN else sqrt(arg)
                            "abs" -> abs(arg)
                            "ln" -> if (arg <= 0) Double.NaN else ln(arg)
                            "log" -> if (arg <= 0) Double.NaN else log10(arg)
                            "exp" -> exp(arg)
                            "floor" -> floor(arg)
                            "ceil" -> ceil(arg)
                            "round" -> round(arg)
                            else -> Double.NaN
                        }
                    }
                }
                // Support implicit multiplication like 2x or x(x+1)
                return if (peek() == '(' || peek().isLetter() || peek().isDigit()) {
                    if (peek().isLetter() && ident == "x") value * parseFactor() else value
                } else value
            }
            return Double.NaN
        }
    }

    // Science Unit Converter helper
    enum class UnitCategory(val label: String, val units: List<String>) {
        LENGTH("Length", listOf("m", "cm", "mm", "km", "in", "ft")),
        MASS("Mass", listOf("kg", "g", "mg", "lb", "oz")),
        TEMP("Temp", listOf("°C", "°F", "K")),
        ENERGY("Energy", listOf("J", "kJ", "cal", "kcal", "eV")),
    }

    fun convertUnit(value: Double, from: String, to: String, category: UnitCategory): Double {
        if (from == to) return value
        return when (category) {
            UnitCategory.LENGTH -> {
                val meters = when (from) {
                    "m" -> value; "cm" -> value / 100.0; "mm" -> value / 1000.0
                    "km" -> value * 1000.0; "in" -> value * 0.0254; "ft" -> value * 0.3048
                    else -> value
                }
                when (to) {
                    "m" -> meters; "cm" -> meters * 100.0; "mm" -> meters * 1000.0
                    "km" -> meters / 1000.0; "in" -> meters / 0.0254; "ft" -> meters / 0.3048
                    else -> meters
                }
            }
            UnitCategory.MASS -> {
                val kg = when (from) {
                    "kg" -> value; "g" -> value / 1000.0; "mg" -> value / 1_000_000.0
                    "lb" -> value * 0.45359237; "oz" -> value * 0.02834952
                    else -> value
                }
                when (to) {
                    "kg" -> kg; "g" -> kg * 1000.0; "mg" -> kg * 1_000_000.0
                    "lb" -> kg / 0.45359237; "oz" -> kg / 0.02834952
                    else -> kg
                }
            }
            UnitCategory.TEMP -> {
                val c = when (from) {
                    "°C" -> value; "°F" -> (value - 32.0) * 5.0 / 9.0; "K" -> value - 273.15
                    else -> value
                }
                when (to) {
                    "°C" -> c; "°F" -> c * 9.0 / 5.0 + 32.0; "K" -> c + 273.15
                    else -> c
                }
            }
            UnitCategory.ENERGY -> {
                val j = when (from) {
                    "J" -> value; "kJ" -> value * 1000.0; "cal" -> value * 4.184
                    "kcal" -> value * 4184.0; "eV" -> value * 1.602176634e-19
                    else -> value
                }
                when (to) {
                    "J" -> j; "kJ" -> j / 1000.0; "cal" -> j / 4.184
                    "kcal" -> j / 4184.0; "eV" -> j / 1.602176634e-19
                    else -> j
                }
            }
        }
    }
}
