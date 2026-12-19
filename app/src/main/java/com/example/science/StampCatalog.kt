package com.example.science

import com.example.data.StampCategory

data class StampDefinition(
    val key: String,
    val title: String,
    val formulaOrNote: String,
    val category: StampCategory,
    val defaultWidth: Float = 260f,
    val defaultHeight: Float = 190f,
)

object StampCatalog {
    val allStamps: List<StampDefinition> = listOf(
        // Math
        StampDefinition("axes_xy", "Coordinate Plane", "f(x) vs x", StampCategory.MATH, 280f, 240f),
        StampDefinition("unit_circle", "Unit Circle", "sin²θ + cos²θ = 1", StampCategory.MATH, 240f, 240f),
        StampDefinition("pythagoras", "Right Triangle", "a² + b² = c²", StampCategory.MATH, 260f, 190f),
        StampDefinition("venn_2", "Venn Diagram (2)", "A ∩ B", StampCategory.MATH, 270f, 175f),
        StampDefinition("venn_3", "Venn Diagram (3)", "A ∩ B ∩ C", StampCategory.MATH, 240f, 230f),
        StampDefinition("number_line", "Number Line", "-4 to +4", StampCategory.MATH, 320f, 95f),
        StampDefinition("fraction_bar", "Fraction Bars", "1/2, 1/3, 1/4", StampCategory.MATH, 280f, 160f),

        // Physics
        StampDefinition("resistor", "Resistor Symbol", "V = I · R", StampCategory.PHYSICS, 220f, 100f),
        StampDefinition("capacitor", "Capacitor", "Q = C · V", StampCategory.PHYSICS, 200f, 120f),
        StampDefinition("battery", "DC Battery", "EMF (ε)", StampCategory.PHYSICS, 200f, 120f),
        StampDefinition("bulb", "Lamp / Load", "P = V · I", StampCategory.PHYSICS, 190f, 130f),
        StampDefinition("inclined_plane", "Inclined Plane", "mg sinθ", StampCategory.PHYSICS, 280f, 190f),
        StampDefinition("convex_lens", "Convex Lens", "1/f = 1/v - 1/u", StampCategory.PHYSICS, 260f, 180f),
        StampDefinition("sine_wave", "Transverse Wave", "v = f · λ", StampCategory.PHYSICS, 290f, 150f),
        StampDefinition("free_body", "Force Vectors", "ΣF = m · a", StampCategory.PHYSICS, 240f, 220f),

        // Chemistry
        StampDefinition("benzene", "Benzene Ring", "C₆H₆", StampCategory.CHEMISTRY, 190f, 200f),
        StampDefinition("bohr_atom", "Bohr Atom Model", "e⁻ shells", StampCategory.CHEMISTRY, 220f, 220f),
        StampDefinition("beaker", "Lab Beaker", "mL / Solution", StampCategory.CHEMISTRY, 180f, 210f),
        StampDefinition("flask", "Erlenmeyer Flask", "Titration", StampCategory.CHEMISTRY, 180f, 210f),
        StampDefinition("test_tube", "Test Tube", "Sample", StampCategory.CHEMISTRY, 120f, 220f),

        // Biology
        StampDefinition("dna_helix", "DNA Double Helix", "A-T / G-C", StampCategory.BIOLOGY, 180f, 250f),
        StampDefinition("animal_cell", "Cell Diagram", "Nucleus & Organelles", StampCategory.BIOLOGY, 250f, 210f),
    )

    val quickFormulas: List<Pair<String, String>> = listOf(
        "Quadratic" to "x = (-b ± √(b² - 4ac)) / 2a",
        "Pythagoras" to "a² + b² = c²",
        "Euler" to "e^(iπ) + 1 = 0",
        "Newton II" to "F = m · a",
        "Kinetic E" to "KE = ½ m v²",
        "Ohm's Law" to "V = I · R",
        "Ideal Gas" to "P V = n R T",
        "Einstein" to "E = m c²",
        "Snell's Law" to "n₁ sinθ₁ = n₂ sinθ₂",
        "Wave Speed" to "v = f · λ",
        "pH Formula" to "pH = -log₁₀[H⁺]",
        "Derivative" to "d/dx (xⁿ) = n · x^(n-1)",
    )
}
