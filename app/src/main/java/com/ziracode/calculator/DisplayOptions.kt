package com.ziracode.calculator

import com.ziracode.calculator.engine.FormatOptions
import com.ziracode.calculator.engine.NumberFormatter
import com.ziracode.calculator.engine.ResultFormat
import com.ziracode.calculator.engine.Symbols
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * How numbers are shown, shared by the main screen and the history.
 * For now it follows the language; the settings screen (phase 5) will
 * choose here.
 */
object DisplayOptions {

    fun decimalSeparator(): Char {
        val separator = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator
        return if (separator == ',') ',' else '.'
    }

    fun format(value: Double, decimalSeparator: Char = decimalSeparator()): String =
        NumberFormatter.format(
            value,
            FormatOptions(ResultFormat.AUTO, decimalSeparator, grouping = true)
        )

    /** Internal expression text with the chosen decimal separator (1 char for 1 char). */
    fun expression(text: String, decimalSeparator: Char = decimalSeparator()): String =
        text.replace(Symbols.DECIMAL_POINT, decimalSeparator)
}
