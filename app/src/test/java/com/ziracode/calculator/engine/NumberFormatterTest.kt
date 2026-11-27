package com.ziracode.calculator.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class NumberFormatterTest {

    private val m = "−"

    private fun fmt(
        value: Double,
        format: ResultFormat = ResultFormat.AUTO,
        separator: Char = '.',
        grouping: Boolean = false
    ) = NumberFormatter.format(value, FormatOptions(format, separator, grouping))

    @Test fun autoFormat() {
        assertEquals("0.3", fmt(0.30000000000000004))
        assertEquals("0.666666666667", fmt(2.0 / 3.0))
        assertEquals("${m}5", fmt(-5.0))
        assertEquals("0", fmt(-0.0))
        assertEquals("999999999999", fmt(999999999999.0))
        assertEquals("1E12", fmt(1e12))
        assertEquals("0.000000001", fmt(1e-9))
        assertEquals("1.23E${m}10", fmt(1.23e-10))
    }

    @Test fun separators() {
        assertEquals("1,234,567.89", fmt(1234567.89, grouping = true))
        assertEquals("1.234.567,89", fmt(1234567.89, separator = ',', grouping = true))
        assertEquals("1234567,89", fmt(1234567.89, separator = ','))
    }

    @Test fun fixedDecimals() {
        assertEquals("3.14", fmt(3.14159, ResultFormat.FIXED_2))
        assertEquals("2.00", fmt(2.0, ResultFormat.FIXED_2))
        assertEquals("1,234.50", fmt(1234.5, ResultFormat.FIXED_2, grouping = true))
        assertEquals("3.33", fmt(10.0 / 3.0, ResultFormat.FIXED_2))
        assertEquals("3.1416", fmt(Math.PI, ResultFormat.FIXED_4))
        assertEquals("3.141593", fmt(Math.PI, ResultFormat.FIXED_6))
        assertEquals("2.68", fmt(2.675, ResultFormat.FIXED_2))
        assertEquals("0.00", fmt(-0.001, ResultFormat.FIXED_2))
        assertEquals("1.5E12", fmt(1.5e12, ResultFormat.FIXED_2))
    }

    @Test fun scientific() {
        assertEquals("1.2345E4", fmt(12345.0, ResultFormat.SCIENTIFIC))
        assertEquals("0", fmt(0.0, ResultFormat.SCIENTIFIC))
        assertEquals("${m}1.5E${m}3", fmt(-0.0015, ResultFormat.SCIENTIFIC))
        assertEquals("1,5E4", fmt(15000.0, ResultFormat.SCIENTIFIC, separator = ','))
    }

    @Test fun trailingZerosOfWholeNumbersAreKept() {
        // BigDecimal.stripTrailingZeros() turns 30 into 3E+1: the formatter must not leak that.
        assertEquals("30", fmt(30.0))
        assertEquals("1200", fmt(1200.0))
        assertEquals("1,200", fmt(1200.0, grouping = true))
    }
}
