package com.ziracode.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.TextViewCompat
import com.google.android.material.button.MaterialButton
import com.ziracode.calculator.databinding.ActivityMainBinding
import com.ziracode.calculator.engine.CalcError
import com.ziracode.calculator.engine.CalculatorSession
import com.ziracode.calculator.engine.DisplayMode
import com.ziracode.calculator.engine.FormatOptions
import com.ziracode.calculator.engine.FractionConverter
import com.ziracode.calculator.engine.Key
import com.ziracode.calculator.engine.NumberFormatter
import com.ziracode.calculator.engine.PressOutcome
import com.ziracode.calculator.engine.ResultFormat
import com.ziracode.calculator.engine.Symbols
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Main screen. It only draws the state of [CalculatorSession] and forwards
 * the keys to it: all the logic lives in the engine package.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var session: CalculatorSession
    private lateinit var keys: Map<MaterialButton, Key>

    private var decimalSeparator = '.'
    private var resultAutoSizing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = CalculatorSession(
            angleUnit = AppState.angleUnit(this),
            ans = AppState.ans(this),
            memory = AppState.memory(this)
        )
        restoreSession(savedInstanceState)

        keys = mapOf(
            binding.keyClearAll to Key.CLEAR_ALL,
            binding.keyParen to Key.PAREN_SMART,
            binding.keyPercent to Key.PERCENT,
            binding.keyDivide to Key.DIVIDE,
            binding.key7 to Key.DIGIT_7,
            binding.key8 to Key.DIGIT_8,
            binding.key9 to Key.DIGIT_9,
            binding.keyMultiply to Key.MULTIPLY,
            binding.key4 to Key.DIGIT_4,
            binding.key5 to Key.DIGIT_5,
            binding.key6 to Key.DIGIT_6,
            binding.keySubtract to Key.SUBTRACT,
            binding.key1 to Key.DIGIT_1,
            binding.key2 to Key.DIGIT_2,
            binding.key3 to Key.DIGIT_3,
            binding.keyAdd to Key.ADD,
            binding.key0 to Key.DIGIT_0,
            binding.keyDecimal to Key.DECIMAL,
            binding.keyBackspace to Key.BACKSPACE,
            binding.keyEquals to Key.EQUALS
        )
        for ((button, key) in keys) {
            button.setOnClickListener { onKey(it, key) }
        }
        // Long press on the backspace clears everything.
        binding.keyBackspace.setOnLongClickListener {
            onKey(it, Key.CLEAR_ALL)
            true
        }

        binding.expression.onCursorMoved = { position ->
            session.moveCursor(position)
            render()
        }
        binding.result.setOnLongClickListener {
            copyResult()
            true
        }

        loadSettings()
        render()
    }

    override fun onResume() {
        super.onResume()
        loadSettings()
        render()
    }

    override fun onPause() {
        super.onPause()
        AppState.save(
            this,
            scientific = false, // the layout selector arrives in phase 3
            angleUnit = session.angleUnit,
            memory = session.memory,
            ans = session.ans
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_TEXT, session.text)
        outState.putInt(STATE_CURSOR, session.cursor)
        outState.putString(STATE_MODE, session.mode.name)
        session.result?.let { outState.putLong(STATE_RESULT, it.toRawBits()) }
        session.error?.let { outState.putString(STATE_ERROR, it.name) }
        outState.putBoolean(STATE_FRACTION, session.fractionShown)
    }

    private fun restoreSession(state: Bundle?) {
        val text = state?.getString(STATE_TEXT) ?: return
        val mode = runCatching { DisplayMode.valueOf(state.getString(STATE_MODE).orEmpty()) }
            .getOrDefault(DisplayMode.EDITING)
        val result = if (state.containsKey(STATE_RESULT)) Double.fromBits(state.getLong(STATE_RESULT)) else null
        val error = runCatching { CalcError.valueOf(state.getString(STATE_ERROR).orEmpty()) }.getOrNull()
        session.restore(
            text = text,
            cursor = state.getInt(STATE_CURSOR, text.length),
            mode = mode,
            result = result,
            error = error,
            fractionShown = state.getBoolean(STATE_FRACTION)
        )
    }

    // ------------------------------------------------------------- input

    private fun onKey(view: View, key: Key) {
        // Haptic feedback needs no VIBRATE permission. The on/off setting arrives in phase 5.
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        when (session.press(key)) {
            is PressOutcome.Evaluated -> Unit // saved to the history in phase 4
            PressOutcome.NoFraction ->
                Toast.makeText(this, R.string.no_fraction, Toast.LENGTH_SHORT).show()
            PressOutcome.None -> Unit
        }
        render()
    }

    private fun copyResult() {
        if (session.mode != DisplayMode.RESULT) return
        val text = resultText() ?: return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.result_copied_label), text))
        // Android 13+ already shows its own confirmation.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }

    // ------------------------------------------------------------ drawing

    private fun loadSettings() {
        // Settings (phase 5) will choose this; for now it follows the language.
        val separator = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator
        decimalSeparator = if (separator == ',') ',' else '.'
        binding.keyDecimal.text = decimalSeparator.toString()
    }

    private fun formatNumber(value: Double): String =
        NumberFormatter.format(value, FormatOptions(ResultFormat.AUTO, decimalSeparator, grouping = true))

    /** Text of the result line for the current state (null when there is none). */
    private fun resultText(): String? = when (session.mode) {
        DisplayMode.RESULT -> session.result?.let { value ->
            val fraction = if (session.fractionShown) FractionConverter.toFraction(value) else null
            if (fraction != null) {
                val sign = if (fraction.numerator < 0) Symbols.MINUS.toString() else ""
                "$sign${kotlin.math.abs(fraction.numerator)}/${fraction.denominator}"
            } else {
                formatNumber(value)
            }
        }
        DisplayMode.ERROR -> getString(
            when (session.error) {
                CalcError.MATH -> R.string.error_math
                CalcError.OVERFLOW -> R.string.error_overflow
                else -> R.string.error_syntax
            }
        )
        DisplayMode.EDITING -> session.preview?.let { formatNumber(it) }
    }

    private fun render() {
        val expression = binding.expression
        val result = binding.result
        val mode = session.mode

        // The expression is shown with the chosen decimal separator: a 1-for-1
        // character swap, so cursor offsets are the same as in the session.
        val shown = session.text.replace(Symbols.DECIMAL_POINT, decimalSeparator)
        expression.suppressCursorEvents = true
        if (expression.text?.toString() != shown) expression.setText(shown)
        val cursor = session.cursor.coerceIn(0, shown.length)
        if (expression.selectionStart != cursor || expression.selectionEnd != cursor) {
            expression.setSelection(cursor)
        }
        expression.isCursorVisible = mode != DisplayMode.RESULT
        expression.suppressCursorEvents = false

        val big = mode != DisplayMode.RESULT
        expression.setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            when {
                !big -> 24f
                shown.length <= 12 -> 44f
                shown.length <= 18 -> 34f
                else -> 28f
            }
        )
        expression.setTextColor(
            colorOf(
                if (big) com.google.android.material.R.attr.colorOnSurface
                else com.google.android.material.R.attr.colorOnSurfaceVariant
            )
        )

        result.text = resultText().orEmpty()
        result.setTextColor(
            colorOf(
                when (mode) {
                    DisplayMode.RESULT -> com.google.android.material.R.attr.colorOnSurface
                    DisplayMode.ERROR -> androidx.appcompat.R.attr.colorError
                    DisplayMode.EDITING -> com.google.android.material.R.attr.colorOnSurfaceVariant
                }
            )
        )
        setResultSize(mode == DisplayMode.RESULT, result)

        // Only a finished result is announced; live previews stay silent.
        result.accessibilityLiveRegion =
            if (mode == DisplayMode.EDITING) View.ACCESSIBILITY_LIVE_REGION_NONE
            else View.ACCESSIBILITY_LIVE_REGION_POLITE
        result.isLongClickable = mode == DisplayMode.RESULT

        binding.indicators.text = buildIndicators()
    }

    private fun setResultSize(large: Boolean, view: TextView) {
        if (large) {
            if (!resultAutoSizing) {
                TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                    view, 24, 48, 1, TypedValue.COMPLEX_UNIT_SP
                )
                resultAutoSizing = true
            }
        } else {
            if (resultAutoSizing) {
                TextViewCompat.setAutoSizeTextTypeWithDefaults(view, TextViewCompat.AUTO_SIZE_TEXT_TYPE_NONE)
                resultAutoSizing = false
            }
            view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
        }
    }

    private fun buildIndicators(): String {
        val parts = mutableListOf<String>()
        if (session.memory != 0.0) parts += "M"
        if (session.second) parts += "2nd"
        if (session.hyp) parts += "hyp"
        // DEG/RAD are only shown in the scientific layout (phase 3).
        return parts.joinToString("  ")
    }

    private fun colorOf(attr: Int): Int {
        val tv = TypedValue()
        theme.resolveAttribute(attr, tv, true)
        return tv.data
    }

    private companion object {
        const val STATE_TEXT = "text"
        const val STATE_CURSOR = "cursor"
        const val STATE_MODE = "mode"
        const val STATE_RESULT = "result"
        const val STATE_ERROR = "error"
        const val STATE_FRACTION = "fraction"
    }
}
