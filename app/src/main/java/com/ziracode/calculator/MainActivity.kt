package com.ziracode.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.widget.TextViewCompat
import com.google.android.material.button.MaterialButton
import com.ziracode.calculator.databinding.ActivityMainBinding
import com.ziracode.calculator.engine.AngleUnit
import com.ziracode.calculator.engine.CalcError
import com.ziracode.calculator.engine.CalculatorSession
import com.ziracode.calculator.engine.DisplayMode
import com.ziracode.calculator.engine.FractionConverter
import com.ziracode.calculator.engine.Key
import com.ziracode.calculator.engine.PressOutcome
import com.ziracode.calculator.engine.Symbols

/**
 * Main screen. It only draws the state of [CalculatorSession] and forwards
 * the keys to it: all the logic lives in the engine package.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var session: CalculatorSession
    private lateinit var keys: Map<MaterialButton, Key>
    private lateinit var functionKeys: List<FunctionKey>

    private var scientific = false

    private var decimalSeparator = '.'
    private var resultAutoSizing = false

    /** Tapping a history entry brings its expression back to the display. */
    private val historyLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK) return@registerForActivityResult
            val expression = result.data?.getStringExtra(HistoryActivity.EXTRA_EXPRESSION)
                ?: return@registerForActivityResult
            session.loadExpression(expression)
            render()
        }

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
        scientific = AppState.isScientific(this)
        functionKeys = buildFunctionKeys()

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
        ) + functionKeys.associate { it.button to it.key }
        for ((button, key) in keys) {
            button.setOnClickListener { onKey(it, key) }
        }
        // Long press on the backspace clears everything.
        binding.keyBackspace.setOnLongClickListener {
            onKey(it, Key.CLEAR_ALL)
            true
        }

        binding.layoutToggle.check(if (scientific) R.id.modeScientific else R.id.modeBasic)
        binding.layoutToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            scientific = checkedId == R.id.modeScientific
            if (!scientific) session.clearModifiers()
            applyLayout()
            render()
        }
        applyLayout()

        binding.expression.onCursorMoved = { position ->
            session.moveCursor(position)
            render()
        }
        binding.result.setOnLongClickListener {
            copyResult()
            true
        }
        binding.historyButton.setOnClickListener {
            historyLauncher.launch(Intent(this, HistoryActivity::class.java))
        }
        binding.settingsButton.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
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
            scientific = scientific,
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
        // Haptic feedback needs no VIBRATE permission.
        if (Settings.hapticsEnabled(this)) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        when (val outcome = session.press(key)) {
            is PressOutcome.Evaluated ->
                if (Settings.saveHistory(this)) History.add(this, outcome.expression, outcome.value)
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
        decimalSeparator = DisplayOptions.decimalSeparator(this)
        binding.keyDecimal.text = decimalSeparator.toString()
    }

    private fun formatNumber(value: Double): String = DisplayOptions.format(this, value, decimalSeparator)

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
        val shown = DisplayOptions.expression(this, session.text, decimalSeparator)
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
        if (scientific) renderFunctionKeys()
    }

    // ------------------------------------------------- scientific layout

    /** A key of the scientific panel whose label and description may depend on 2nd/hyp/angle. */
    private class FunctionKey(
        val button: MaterialButton,
        val key: Key,
        val label: (CalculatorSession) -> String,
        val description: (CalculatorSession) -> String
    )

    private fun buildFunctionKeys(): List<FunctionKey> {
        fun fixed(button: MaterialButton, key: Key, label: Int, description: Int) =
            FunctionKey(button, key, { getString(label) }, { getString(description) })

        // Key with a second function (2nd).
        fun dual(
            button: MaterialButton, key: Key,
            label: Int, secondLabel: Int, description: Int, secondDescription: Int
        ) = FunctionKey(
            button, key,
            { getString(if (it.second) secondLabel else label) },
            { getString(if (it.second) secondDescription else description) }
        )

        // sin/cos/tan: the label gets "h" with hyp and the inverse sign with 2nd.
        fun trig(
            button: MaterialButton, key: Key, label: Int,
            normal: Int, inverse: Int, hyperbolic: Int, inverseHyperbolic: Int
        ) = FunctionKey(
            button, key,
            { getString(label) + (if (it.hyp) "h" else "") + (if (it.second) Symbols.RECIPROCAL else "") },
            {
                getString(
                    when {
                        it.hyp && it.second -> inverseHyperbolic
                        it.hyp -> hyperbolic
                        it.second -> inverse
                        else -> normal
                    }
                )
            }
        )

        val b = binding
        return listOf(
            fixed(b.keySecond, Key.SECOND, R.string.key_label_second, R.string.key_second),
            fixed(b.keyHyp, Key.HYP, R.string.key_label_hyp, R.string.key_hyp),
            FunctionKey(
                b.keyAngle, Key.ANGLE,
                { getString(if (it.angleUnit == AngleUnit.DEG) R.string.key_label_deg else R.string.key_label_rad) },
                {
                    getString(
                        R.string.key_angle,
                        getString(if (it.angleUnit == AngleUnit.DEG) R.string.angle_degrees else R.string.angle_radians)
                    )
                }
            ),
            fixed(b.keyOpenParen, Key.PAREN_OPEN, R.string.key_label_open_paren, R.string.key_open_paren),
            fixed(b.keyCloseParen, Key.PAREN_CLOSE, R.string.key_label_close_paren, R.string.key_close_paren),
            trig(b.keySin, Key.SIN, R.string.key_label_sin,
                R.string.key_sin, R.string.key_asin, R.string.key_sinh, R.string.key_asinh),
            trig(b.keyCos, Key.COS, R.string.key_label_cos,
                R.string.key_cos, R.string.key_acos, R.string.key_cosh, R.string.key_acosh),
            trig(b.keyTan, Key.TAN, R.string.key_label_tan,
                R.string.key_tan, R.string.key_atan, R.string.key_tanh, R.string.key_atanh),
            dual(b.keyLn, Key.LN, R.string.key_label_ln, R.string.key_label_exp_e, R.string.key_ln, R.string.key_exp_e),
            dual(b.keyLog, Key.LOG, R.string.key_label_log, R.string.key_label_ten_power, R.string.key_log, R.string.key_ten_power),
            dual(b.keySquare, Key.SQUARE, R.string.key_label_square, R.string.key_label_cube, R.string.key_square, R.string.key_cube),
            dual(b.keyPower, Key.POWER, R.string.key_label_power, R.string.key_label_root_n, R.string.key_power, R.string.key_root_n),
            dual(b.keySqrt, Key.SQRT, R.string.key_label_sqrt, R.string.key_label_cbrt, R.string.key_sqrt, R.string.key_cbrt),
            dual(b.keyReciprocal, Key.RECIPROCAL, R.string.key_label_reciprocal, R.string.key_label_abs, R.string.key_reciprocal, R.string.key_abs),
            fixed(b.keyFactorial, Key.FACTORIAL, R.string.key_label_factorial, R.string.key_factorial),
            dual(b.keyPi, Key.PI, R.string.key_label_pi, R.string.key_label_random, R.string.key_pi, R.string.key_random),
            fixed(b.keyEuler, Key.EULER, R.string.key_label_euler, R.string.key_euler),
            fixed(b.keyExp, Key.EXP, R.string.key_label_exp, R.string.key_exp),
            fixed(b.keyAns, Key.ANS, R.string.key_label_ans, R.string.key_ans),
            dual(b.keyNcr, Key.NCR, R.string.key_label_ncr, R.string.key_label_npr, R.string.key_ncr, R.string.key_npr),
            fixed(b.keyMc, Key.MEMORY_CLEAR, R.string.key_label_mc, R.string.key_mc),
            fixed(b.keyMr, Key.MEMORY_RECALL, R.string.key_label_mr, R.string.key_mr),
            fixed(b.keyMPlus, Key.MEMORY_ADD, R.string.key_label_m_plus, R.string.key_m_plus),
            fixed(b.keyMMinus, Key.MEMORY_SUBTRACT, R.string.key_label_m_minus, R.string.key_m_minus),
            fixed(b.keyFraction, Key.FRACTION, R.string.key_label_fraction, R.string.key_fraction)
        )
    }

    /** Shows or hides the scientific panel and shares the height as the plan says (5.1). */
    private fun applyLayout() {
        binding.scientificPanel.visibility = if (scientific) View.VISIBLE else View.GONE
        // Slightly smaller keys than the plan's 1.6/3.2/4 so the result line always fits.
        setWeight(binding.display, if (scientific) 2.1f else 2f)
        setWeight(binding.scientificPanel, if (scientific) 3f else 0f)
        setWeight(binding.basicKeypad, if (scientific) 3.6f else 5f)
        // Indicators + expression + result need about 120 dp: never go below it.
        binding.display.minimumHeight = dp(if (scientific) 124 else 110)
        if (scientific) renderFunctionKeys()
    }

    private fun setWeight(view: View, weight: Float) {
        val params = view.layoutParams as LinearLayout.LayoutParams
        params.weight = weight
        view.layoutParams = params
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    /** Updates label and description of every function key, and the active look of 2nd/hyp. */
    private fun renderFunctionKeys() {
        val onSurface = colorOf(com.google.android.material.R.attr.colorOnSurface)
        val container = colorOf(com.google.android.material.R.attr.colorSurfaceContainer)
        val primary = colorOf(androidx.appcompat.R.attr.colorPrimary)
        val onPrimary = colorOf(com.google.android.material.R.attr.colorOnPrimary)
        for (fk in functionKeys) {
            fk.button.text = fk.label(session)
            fk.button.contentDescription = fk.description(session)
            if (fk.key == Key.SECOND || fk.key == Key.HYP) {
                val active = if (fk.key == Key.SECOND) session.second else session.hyp
                fk.button.backgroundTintList = ColorStateList.valueOf(if (active) primary else container)
                fk.button.setTextColor(if (active) onPrimary else onSurface)
                // TalkBack: say whether the modifier is on, not just its name.
                ViewCompat.setStateDescription(
                    fk.button, getString(if (active) R.string.state_on else R.string.state_off)
                )
            }
        }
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
        if (scientific) parts += if (session.angleUnit == AngleUnit.DEG) "DEG" else "RAD"
        if (session.memory != 0.0) parts += "M"
        if (session.second) parts += "2nd"
        if (session.hyp) parts += "hyp"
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
