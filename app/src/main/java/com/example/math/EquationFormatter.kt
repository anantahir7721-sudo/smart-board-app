package com.example.math

/**
 * Deterministic, offline-ready math & science equation recognizer and formatter.
 * Turns plain typed expressions like "x^2 + 2*x + 1 = 0", "sqrt(a^2+b^2)",
 * or "2H2 + O2 -> 2H2O" into crisp textbook Unicode notation.
 */
object EquationFormatter {

    private val superDigits = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
        'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', 'y' to 'ʸ',
    )

    private val subDigits = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
    )

    private val commonFractions = listOf(
        "1/2" to "½", "1/3" to "⅓", "2/3" to "⅔",
        "1/4" to "¼", "3/4" to "¾",
        "1/5" to "⅕", "2/5" to "⅖", "3/5" to "⅗", "4/5" to "⅘",
        "1/6" to "⅙", "5/6" to "⅚",
        "1/8" to "⅛", "3/8" to "⅜", "5/8" to "⅝", "7/8" to "⅞",
    )

    private val greekWords = listOf(
        "alpha" to "α",
        "beta" to "β",
        "gamma" to "γ",
        "delta" to "Δ",
        "theta" to "θ",
        "lambda" to "λ",
        "omega" to "ω",
        "sigma" to "σ",
        "pi" to "π",
        "mu" to "μ",
        "phi" to "φ",
        "inf" to "∞",
        "infinity" to "∞",
        "sum" to "∑",
        "int" to "∫",
    )

    private val knownElements = setOf(
        "H", "He", "Li", "Be", "B", "C", "N", "O", "F", "Ne",
        "Na", "Mg", "Al", "Si", "P", "S", "Cl", "Ar", "K", "Ca",
        "Fe", "Cu", "Zn", "Ag", "Au", "Hg", "Pb", "Sn", "I", "Br",
        "Mn", "Cr", "Ni", "Co", "Ba", "Sr", "Pt", "Al", "U", "Xe",
    )

    val quickSymbols = listOf(
        "²", "³", "ⁿ", "₂", "₃", "√", "π", "θ", "Δ", "α", "β",
        "→", "⇌", "±", "≤", "≥", "≠", "≈", "×", "÷", "°", "∞", "∑", "∫",
    )

    val sampleEquations = listOf(
        "x^2 + 2x + 1 = 0",
        "a^2 + b^2 = c^2",
        "E = mc^2",
        "sqrt(b^2 - 4ac)",
        "2H2 + O2 -> 2H2O",
        "CO2 + H2O <-> H2CO3",
        "F = G * (m1*m2)/r^2",
    )

    /**
     * Returns true when [raw] resembles a mathematics or science expression/equation.
     */
    fun looksLikeEquation(raw: String): Boolean {
        val t = raw.trim()
        if (t.length < 2) return false
        if (t.contains('=') || t.contains('^') || t.contains("->") || t.contains("<->") || t.contains("=>")) return true
        if (t.contains("sqrt(") || t.contains("cbrt(") || t.contains("+-") || t.contains("!=") || t.contains("<=") || t.contains(">=")) return true
        val lower = t.lowercase()
        if (greekWords.any { (w, _) -> Regex("\\b$w\\b").containsMatchIn(lower) }) return true
        // Common chemical formula pattern like H2O, CO2, H2SO4, Ca(OH)2
        if (Regex("([A-Z][a-z]?)(\\d+)").containsMatchIn(t)) {
            val match = Regex("([A-Z][a-z]?)(\\d+)").find(t)
            val sym = match?.groupValues?.getOrNull(1)
            if (sym != null && sym in knownElements) return true
        }
        // Simple arithmetic expression like 1/2 + 3/4 or 2*x + 5
        if (Regex("\\d\\s*[+\\-*/]\\s*[\\da-zA-Z(]").containsMatchIn(t)) return true
        return false
    }

    /**
     * Formats math or science text into clean textbook Unicode style.
     * Leaves normal prose unchanged when [onlyIfEquation] is true.
     */
    fun format(raw: String, onlyIfEquation: Boolean = false): String {
        if (raw.isBlank()) return raw
        if (onlyIfEquation && !looksLikeEquation(raw)) return raw

        var s = raw

        // 1. Reaction / implication arrows and comparisons
        s = s.replace("<->", "⇌")
            .replace("<-", "←")
            .replace("->", "→")
            .replace("=>", "⇒")
            .replace("<=", "≤")
            .replace(">=", "≥")
            .replace("!=", "≠")
            .replace("~=", "≈")
            .replace("+-", "±")
            .replace("...", "…")

        // 2. Roots
        s = Regex("sqrt\\s*\\(([^()]+)\\)", RegexOption.IGNORE_CASE).replace(s) { m ->
            "√(${m.groupValues[1]})"
        }
        s = Regex("cbrt\\s*\\(([^()]+)\\)", RegexOption.IGNORE_CASE).replace(s) { m ->
            "∛(${m.groupValues[1]})"
        }
        s = Regex("\\bsqrt\\s+([a-zA-Z0-9]+)", RegexOption.IGNORE_CASE).replace(s) { m ->
            "√${m.groupValues[1]}"
        }

        // 3. Greek & calculus words (word-bounded so normal words stay intact)
        for ((word, glyph) in greekWords) {
            s = Regex("\\b$word\\b", RegexOption.IGNORE_CASE).replace(s, glyph)
        }
        s = Regex("(\\d+)\\s*deg\\b", RegexOption.IGNORE_CASE).replace(s) { m ->
            "${m.groupValues[1]}°"
        }

        // 4. Exponents: x^(2n), x^-3, x^2, e^x
        s = Regex("\\^\\(([^()]+)\\)").replace(s) { m ->
            val inner = m.groupValues[1]
            if (inner.all { it in superDigits }) toSuperscript(inner) else "^($inner)"
        }
        s = Regex("\\^([+-]?[0-9nxyi]+)").replace(s) { m ->
            val exp = m.groupValues[1]
            if (exp.all { it in superDigits }) toSuperscript(exp) else "^$exp"
        }

        // 5. Chemical subscripts: H2O, CO2, Ca(OH)2, H2SO4, C6H12O6
        // Also handle physics index like m1, m2 when clearly inside a formula (e.g. F = G * m1*m2/r^2)
        s = formatChemicalSubscripts(s)

        // 6. Common standalone fractions
        for ((ascii, frac) in commonFractions) {
            s = Regex("(?<![\\w/])" + Regex.escape(ascii) + "(?![\\w/])").replace(s, frac)
        }

        // 7. Multiplication sign between numbers, variables, or closing paren (avoid messing with "x" letter)
        s = Regex("(?<=[\\da-zA-Z²³ⁿ¹⁴⁵⁶⁷⁸⁹⁰)])\\s*\\*\\s*(?=[\\da-zA-Z√(πθΔαβγλμωσ])")
            .replace(s, " × ")

        // Normalize extra spaces around '=' and '→'
        s = s.replace(Regex(" {2,}"), " ")
        return s
    }

    private fun formatChemicalSubscripts(input: String): String {
        var s = input
        // Subscript after closing paren in chemical groups like Ca(OH)2 -> Ca(OH)₂
        s = Regex("\\)(\\d+)(?!\\s*[a-zA-Z])").replace(s) { m ->
            ")${toSubscript(m.groupValues[1])}"
        }
        // Subscript after element symbol (1-2 letters starting uppercase) followed by digits
        s = Regex("(?<![a-z])([A-Z][a-z]?)(\\d+)").replace(s) { m ->
            val sym = m.groupValues[1]
            val digits = m.groupValues[2]
            if (sym in knownElements) sym + toSubscript(digits) else m.value
        }
        return s
    }

    private fun toSuperscript(text: String): String =
        buildString(text.length) { for (ch in text) append(superDigits[ch] ?: ch) }

    private fun toSubscript(text: String): String =
        buildString(text.length) { for (ch in text) append(subDigits[ch] ?: ch) }
}
