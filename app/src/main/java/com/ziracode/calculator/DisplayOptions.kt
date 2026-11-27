package com.ziracode.calculator

import android.content.Context
import com.ziracode.calculator.engine.FormatOptions
import com.ziracode.calculator.engine.NumberFormatter
import com.ziracode.calculator.engine.Symbols
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * How numbers are shown, shared by the main screen and the history.
 * It is the only place that turns the settings into a decimal separator
 * and a number format.
 */
object DisplayOptions {

    /** Separator that follows the phone's language (comma, or point otherwise). */
    private fun languageSeparator(): Char {
        val separator = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator
        return if (separator == ',') ',' else '.'
    }

    fun decimalSeparator(context: Context): Char =
        when (Settings.separatorChoice(context)) {
            SeparatorChoice.POINT -> '.'
            SeparatorChoice.COMMA -> ','
            SeparatorChoice.AUTO -> languageSeparator()
        }

    fun format(context: Context, value: Double, decimalSeparator: Char = decimalSeparator(context)): String =
        NumberFormatter.format(
            value,
            FormatOptions(Settings.resultFormat(context), decimalSeparator, Settings.grouping(context))
        )

    /** Internal expression text with the chosen decimal separator (1 char for 1 char). */
    fun expression(context: Context, text: String, decimalSeparator: Char = decimalSeparator(context)): String =
        text.replace(Symbols.DECIMAL_POINT, decimalSeparator)
}
