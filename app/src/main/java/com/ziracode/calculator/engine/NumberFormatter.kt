package com.ziracode.calculator.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class ResultFormat { AUTO, FIXED_2, FIXED_4, FIXED_6, SCIENTIFIC }

data class FormatOptions(
    val format: ResultFormat = ResultFormat.AUTO,
    val decimalSeparator: Char = '.',
    val grouping: Boolean = false
)

/** Double -> display text, with 12 significant digits (like school calculators). */
object NumberFormatter {

    private const val SIGNIFICANT_DIGITS = 12
    private const val AUTO_MAX_EXPONENT = 12
    private const val AUTO_MIN_EXPONENT = -9

    fun format(value: Double, options: FormatOptions): String {
        if (value.isNaN() || value.isInfinite()) return "0"
        val rounded = BigDecimal(value).round(MathContext(SIGNIFICANT_DIGITS, RoundingMode.HALF_UP))
        if (rounded.signum() == 0) return "0"

        val negative = rounded.signum() < 0
        val stripped = rounded.abs().stripTrailingZeros()
        val exponent = stripped.precision() - stripped.scale() - 1

        val scientific = when (options.format) {
            ResultFormat.SCIENTIFIC -> true
            ResultFormat.AUTO -> exponent >= AUTO_MAX_EXPONENT || exponent < AUTO_MIN_EXPONENT
            else -> exponent >= AUTO_MAX_EXPONENT
        }
        if (scientific) {
            return sign(negative) + scientific(stripped, exponent, options.decimalSeparator)
        }

        val decimals = when (options.format) {
            ResultFormat.FIXED_2 -> 2
            ResultFormat.FIXED_4 -> 4
            ResultFormat.FIXED_6 -> 6
            else -> -1
        }
        val plainValue = if (decimals >= 0) {
            rounded.abs().setScale(decimals, RoundingMode.HALF_UP)
        } else {
            stripped
        }
        // "-0.001" in FIXED_2 is "0.00", never "-0.00".
        val showSign = negative && plainValue.signum() != 0
        return sign(showSign) + groupAndSeparate(plainValue.toPlainString(), options)
    }

    private fun sign(negative: Boolean) = if (negative) Symbols.MINUS.toString() else ""

    /** mantissa E exponent, with at most 12 digits and no trailing zeros. */
    private fun scientific(stripped: BigDecimal, exponent: Int, decimalSeparator: Char): String {
        val digits = stripped.unscaledValue().toString()
        val mantissa = if (digits.length > 1) {
            digits.substring(0, 1) + decimalSeparator + digits.substring(1)
        } else {
            digits
        }
        val exponentSign = if (exponent < 0) Symbols.MINUS.toString() else ""
        return mantissa + Symbols.EXPONENT + exponentSign + kotlin.math.abs(exponent)
    }

    private fun groupAndSeparate(plain: String, options: FormatOptions): String {
        val dot = plain.indexOf('.')
        val integerPart = if (dot >= 0) plain.substring(0, dot) else plain
        val fractionPart = if (dot >= 0) plain.substring(dot + 1) else null
        val groupSeparator = if (options.decimalSeparator == ',') '.' else ','

        val grouped = if (options.grouping) {
            val sb = StringBuilder()
            integerPart.forEachIndexed { index, c ->
                if (index > 0 && (integerPart.length - index) % 3 == 0) sb.append(groupSeparator)
                sb.append(c)
            }
            sb.toString()
        } else {
            integerPart
        }
        return if (fractionPart != null) grouped + options.decimalSeparator + fractionPart else grouped
    }
}
