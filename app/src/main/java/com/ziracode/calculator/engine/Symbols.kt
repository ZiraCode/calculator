package com.ziracode.calculator.engine

/**
 * Canonical characters and tokens of the expression text. Pure Kotlin: this
 * package must never import anything from android.* or androidx.*.
 *
 * Mind the code points: the minus is U+2212 (not the ASCII hyphen).
 */
object Symbols {
    const val MAX_LENGTH = 200

    const val DECIMAL_POINT = '.'
    const val EXPONENT = 'E'

    const val PLUS = '+'
    const val MINUS = '−'
    const val TIMES = '×'
    const val DIVIDE = '÷'
    const val POWER = '^'
    const val ROOT = "ˣ√"
    const val COMBINATIONS = 'C'
    const val PERMUTATIONS = 'P'

    const val FACTORIAL = '!'
    const val PERCENT = '%'
    const val SQUARE = '²'
    const val CUBE = '³'
    const val RECIPROCAL = "⁻¹"

    const val OPEN_PAREN = '('
    const val CLOSE_PAREN = ')'

    const val PI = 'π'
    const val EULER = 'e'
    const val ANS = "Ans"
    const val MEMORY = "M"
    const val RANDOM = "Ran#"

    // Functions: they always carry their opening parenthesis.
    const val SIN = "sin("
    const val COS = "cos("
    const val TAN = "tan("
    const val ASIN = "sin⁻¹("
    const val ACOS = "cos⁻¹("
    const val ATAN = "tan⁻¹("
    const val SINH = "sinh("
    const val COSH = "cosh("
    const val TANH = "tanh("
    const val ASINH = "sinh⁻¹("
    const val ACOSH = "cosh⁻¹("
    const val ATANH = "tanh⁻¹("
    const val LN = "ln("
    const val LOG = "log("
    const val SQRT = "√("
    const val CBRT = "∛("
    const val ABS = "abs("

    // Not functions: constant/number + power + parenthesis.
    const val EXP_E = "e^("
    const val EXP_TEN = "10^("

    val FUNCTIONS: List<String> = listOf(
        SIN, COS, TAN, ASIN, ACOS, ATAN,
        SINH, COSH, TANH, ASINH, ACOSH, ATANH,
        LN, LOG, SQRT, CBRT, ABS
    )
}
