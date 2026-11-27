package com.ziracode.calculator.engine

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

data class Fraction(val numerator: Long, val denominator: Long) // denominator > 1

object FractionConverter {

    private const val MAX_DENOMINATOR = 10000L
    private const val TOLERANCE = 1E-12
    // Above this, a non-integer double has no useful fraction and Long could overflow.
    private const val MAX_VALUE = 1E12

    /** Exact fraction with denominator <= 10000 (continued fractions), or null. */
    fun toFraction(value: Double): Fraction? {
        if (value.isNaN() || value.isInfinite() || value == floor(value)) return null
        val x = abs(value)
        if (x > MAX_VALUE) return null
        val tolerance = TOLERANCE * max(1.0, x)

        // Convergents h/k: h(-1)=1, k(-1)=0, h(-2)=0, k(-2)=1.
        var hPrev = 1L
        var kPrev = 0L
        var hPrev2 = 0L
        var kPrev2 = 1L
        var rest = x
        repeat(64) {
            val a = floor(rest).toLong()
            val h = a * hPrev + hPrev2
            val k = a * kPrev + kPrev2
            if (k > MAX_DENOMINATOR) return null
            hPrev2 = hPrev
            kPrev2 = kPrev
            hPrev = h
            kPrev = k
            if (abs(x - h.toDouble() / k.toDouble()) <= tolerance) {
                if (k <= 1L) return null
                return Fraction(if (value < 0) -h else h, k)
            }
            val fractional = rest - a
            if (fractional < 1E-15) return null
            rest = 1.0 / fractional
        }
        return null
    }
}
