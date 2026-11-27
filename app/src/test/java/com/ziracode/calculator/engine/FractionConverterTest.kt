package com.ziracode.calculator.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FractionConverterTest {

    private fun assertFraction(value: Double, numerator: Long, denominator: Long) {
        assertEquals(Fraction(numerator, denominator), FractionConverter.toFraction(value))
    }

    @Test fun simpleFractions() {
        assertFraction(0.75, 3, 4)
        assertFraction(0.1 + 0.2, 3, 10)
        assertFraction(1.0 / 3.0, 1, 3)
        assertFraction(1.0 / 7.0, 1, 7)
        assertFraction(-2.5, -5, 2)
        assertFraction(0.333, 333, 1000)
    }

    @Test fun improperFraction() {
        assertFraction(3.5, 7, 2)
    }

    @Test fun noFraction() {
        assertNull(FractionConverter.toFraction(5.0))
        assertNull(FractionConverter.toFraction(Math.PI))
        assertNull(FractionConverter.toFraction(Math.sqrt(2.0)))
        assertNull(FractionConverter.toFraction(Math.E))
        assertNull(FractionConverter.toFraction(1e-7))
        assertNull(FractionConverter.toFraction(0.9999999999999999))
    }
}
