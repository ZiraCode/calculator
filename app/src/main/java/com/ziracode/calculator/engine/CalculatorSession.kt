package com.ziracode.calculator.engine

enum class DisplayMode { EDITING, RESULT, ERROR }

sealed class PressOutcome {
    object None : PressOutcome()

    /** A calculation finished: the caller may save it in the history. */
    data class Evaluated(val expression: String, val value: Double) : PressOutcome()

    /** FRACTION pressed but the result has no exact fraction. */
    object NoFraction : PressOutcome()
}

/**
 * State machine of the calculator. It knows nothing about Android: the
 * Activity only draws this state and forwards the keys.
 */
class CalculatorSession(
    angleUnit: AngleUnit = AngleUnit.DEG,
    ans: Double = 0.0,
    memory: Double = 0.0,
    private val random: () -> Double = { kotlin.random.Random.nextDouble() }
) {
    var text: String = ""
        private set
    var cursor: Int = 0
        private set
    var mode: DisplayMode = DisplayMode.EDITING
        private set
    var preview: Double? = null
        private set
    var result: Double? = null
        private set
    var error: CalcError? = null
        private set
    var fractionShown: Boolean = false
        private set
    var second: Boolean = false
        private set
    var hyp: Boolean = false
        private set
    var angleUnit: AngleUnit = angleUnit
        private set
    var ans: Double = ans
        private set
    var memory: Double = memory
        private set

    private enum class Kind {
        DIGIT, DECIMAL, EXP, CONSTANT, FUNCTION, PAREN_OPEN, PAREN_CLOSE, PAREN_SMART,
        BINARY, MINUS, POSTFIX
    }

    private class Input(val kind: Kind, val text: String = "")

    fun press(key: Key): PressOutcome {
        val outcome = handle(key)
        // 2nd and hyp are single-use: any other key switches them off.
        if (key != Key.SECOND && key != Key.HYP && key != Key.ANGLE) {
            second = false
            hyp = false
        }
        refreshPreview()
        return outcome
    }

    /** The user tapped the display: [position] is a cursor offset in [text]. */
    fun moveCursor(position: Int) {
        val target = ExpressionEditor.snapCursor(text, position)
        startEditing()
        cursor = target
        refreshPreview()
    }

    fun loadExpression(expression: String) {
        text = expression.take(Symbols.MAX_LENGTH)
        cursor = text.length
        startEditing()
        refreshPreview()
    }

    /** Switches 2nd and hyp off (the layout changed to basic). */
    fun clearModifiers() {
        second = false
        hyp = false
    }

    fun restore(
        text: String,
        cursor: Int,
        mode: DisplayMode,
        result: Double?,
        error: CalcError?,
        fractionShown: Boolean
    ) {
        this.text = text.take(Symbols.MAX_LENGTH)
        this.cursor = cursor.coerceIn(0, this.text.length)
        val valid = when (mode) {
            DisplayMode.RESULT -> result != null
            DisplayMode.ERROR -> error != null
            DisplayMode.EDITING -> true
        }
        this.mode = if (valid) mode else DisplayMode.EDITING
        this.result = if (this.mode == DisplayMode.RESULT) result else null
        this.error = if (this.mode == DisplayMode.ERROR) error else null
        this.fractionShown = this.mode == DisplayMode.RESULT && fractionShown
        refreshPreview()
    }

    // ---------------------------------------------------------------- keys

    private fun handle(key: Key): PressOutcome {
        when (key) {
            Key.SECOND -> second = !second
            Key.HYP -> hyp = !hyp
            Key.ANGLE -> angleUnit = if (angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG
            Key.MEMORY_CLEAR -> memory = 0.0
            Key.CLEAR_ALL -> clearAll()
            Key.FRACTION -> return fraction()
            Key.EQUALS -> return pressEquals()
            Key.MEMORY_ADD -> return accumulateMemory(1.0)
            Key.MEMORY_SUBTRACT -> return accumulateMemory(-1.0)
            Key.BACKSPACE -> backspace()
            else -> edit(inputFor(key))
        }
        return PressOutcome.None
    }

    private fun inputFor(key: Key): Input = when (key) {
        Key.DIGIT_0 -> Input(Kind.DIGIT, "0")
        Key.DIGIT_1 -> Input(Kind.DIGIT, "1")
        Key.DIGIT_2 -> Input(Kind.DIGIT, "2")
        Key.DIGIT_3 -> Input(Kind.DIGIT, "3")
        Key.DIGIT_4 -> Input(Kind.DIGIT, "4")
        Key.DIGIT_5 -> Input(Kind.DIGIT, "5")
        Key.DIGIT_6 -> Input(Kind.DIGIT, "6")
        Key.DIGIT_7 -> Input(Kind.DIGIT, "7")
        Key.DIGIT_8 -> Input(Kind.DIGIT, "8")
        Key.DIGIT_9 -> Input(Kind.DIGIT, "9")
        Key.DECIMAL -> Input(Kind.DECIMAL)
        Key.ADD -> Input(Kind.BINARY, Symbols.PLUS.toString())
        Key.SUBTRACT -> Input(Kind.MINUS)
        Key.MULTIPLY -> Input(Kind.BINARY, Symbols.TIMES.toString())
        Key.DIVIDE -> Input(Kind.BINARY, Symbols.DIVIDE.toString())
        Key.PERCENT -> Input(Kind.POSTFIX, Symbols.PERCENT.toString())
        Key.PAREN_SMART -> Input(Kind.PAREN_SMART)
        Key.PAREN_OPEN -> Input(Kind.PAREN_OPEN, Symbols.OPEN_PAREN.toString())
        Key.PAREN_CLOSE -> Input(Kind.PAREN_CLOSE, Symbols.CLOSE_PAREN.toString())
        Key.SIN -> Input(Kind.FUNCTION, trigFunction(Symbols.SIN, Symbols.ASIN, Symbols.SINH, Symbols.ASINH))
        Key.COS -> Input(Kind.FUNCTION, trigFunction(Symbols.COS, Symbols.ACOS, Symbols.COSH, Symbols.ACOSH))
        Key.TAN -> Input(Kind.FUNCTION, trigFunction(Symbols.TAN, Symbols.ATAN, Symbols.TANH, Symbols.ATANH))
        Key.LN -> Input(Kind.FUNCTION, if (second) Symbols.EXP_E else Symbols.LN)
        Key.LOG -> Input(Kind.FUNCTION, if (second) Symbols.EXP_TEN else Symbols.LOG)
        Key.SQUARE -> Input(Kind.POSTFIX, (if (second) Symbols.CUBE else Symbols.SQUARE).toString())
        Key.POWER -> Input(Kind.BINARY, if (second) Symbols.ROOT else Symbols.POWER.toString())
        Key.SQRT -> Input(Kind.FUNCTION, if (second) Symbols.CBRT else Symbols.SQRT)
        Key.RECIPROCAL ->
            if (second) Input(Kind.FUNCTION, Symbols.ABS) else Input(Kind.POSTFIX, Symbols.RECIPROCAL)
        Key.FACTORIAL -> Input(Kind.POSTFIX, Symbols.FACTORIAL.toString())
        Key.PI -> Input(Kind.CONSTANT, if (second) Symbols.RANDOM else Symbols.PI.toString())
        Key.EULER -> Input(Kind.CONSTANT, Symbols.EULER.toString())
        Key.EXP -> Input(Kind.EXP)
        Key.ANS -> Input(Kind.CONSTANT, Symbols.ANS)
        Key.NCR ->
            Input(Kind.BINARY, (if (second) Symbols.PERMUTATIONS else Symbols.COMBINATIONS).toString())
        Key.MEMORY_RECALL -> Input(Kind.CONSTANT, Symbols.MEMORY)
        else -> throw IllegalArgumentException("Not an editing key: $key")
    }

    private fun trigFunction(normal: String, inverse: String, hyperbolic: String, inverseHyp: String) =
        when {
            hyp && second -> inverseHyp
            hyp -> hyperbolic
            second -> inverse
            else -> normal
        }

    private fun edit(input: Input) {
        if (mode == DisplayMode.RESULT) {
            when (input.kind) {
                Kind.EXP -> return
                Kind.BINARY, Kind.MINUS, Kind.POSTFIX -> {
                    startEditing()
                    text = Symbols.ANS
                    cursor = text.length
                }
                else -> {
                    startEditing()
                    text = ""
                    cursor = 0
                }
            }
        } else if (mode == DisplayMode.ERROR) {
            leaveError()
        }

        when (input.kind) {
            Kind.DIGIT, Kind.CONSTANT, Kind.FUNCTION, Kind.PAREN_OPEN, Kind.PAREN_CLOSE -> insert(input.text)
            Kind.DECIMAL -> insertDecimal()
            Kind.EXP -> insertExponent()
            Kind.PAREN_SMART -> insertSmartParen()
            Kind.BINARY -> insertBinary(input.text)
            Kind.MINUS -> insertMinus()
            Kind.POSTFIX -> insertPostfix(input.text)
        }
    }

    private fun insert(s: String) {
        if (text.length + s.length > Symbols.MAX_LENGTH) return
        text = text.substring(0, cursor) + s + text.substring(cursor)
        cursor += s.length
    }

    private fun insertDecimal() {
        val number = ExpressionEditor.currentNumberBefore(text, cursor)
        if (number.contains(Symbols.DECIMAL_POINT) || number.contains(Symbols.EXPONENT)) return
        val afterDigit = cursor > 0 && text[cursor - 1] in '0'..'9'
        insert(if (afterDigit) "." else "0.")
    }

    private fun insertExponent() {
        if (cursor == 0) return
        val before = text[cursor - 1]
        if (before !in '0'..'9' && before != Symbols.DECIMAL_POINT) return
        if (ExpressionEditor.currentNumberBefore(text, cursor).contains(Symbols.EXPONENT)) return
        insert(Symbols.EXPONENT.toString())
    }

    private fun insertSmartParen() {
        val open = ExpressionEditor.openParenCount(text, cursor) > 0
        insert(if (open && endsOperand(cursor)) ")" else "(")
    }

    /** True if the text before [index] ends with something a ')' can close. */
    private fun endsOperand(index: Int): Boolean {
        if (index == 0) return false
        val c = text[index - 1]
        if (c in '0'..'9' || c == Symbols.DECIMAL_POINT || c == Symbols.CLOSE_PAREN ||
            c == Symbols.PI || c == Symbols.EULER || c == Symbols.FACTORIAL ||
            c == Symbols.PERCENT || c == Symbols.SQUARE || c == Symbols.CUBE
        ) {
            return true
        }
        val before = text.substring(0, index)
        return before.endsWith(Symbols.ANS) || before.endsWith(Symbols.MEMORY) ||
            before.endsWith(Symbols.RANDOM) || before.endsWith(Symbols.RECIPROCAL)
    }

    /** Length of the binary operator that ends at [index] (0 if none). */
    private fun binaryOperatorLength(index: Int): Int {
        if (index >= 2 && text.startsWith(Symbols.ROOT, index - 2)) return 2
        if (index >= 1) {
            when (text[index - 1]) {
                Symbols.PLUS, Symbols.MINUS, Symbols.TIMES, Symbols.DIVIDE, Symbols.POWER,
                Symbols.COMBINATIONS, Symbols.PERMUTATIONS -> return 1
            }
        }
        return 0
    }

    private fun insertBinary(op: String) {
        if (cursor == 0) {
            insert(Symbols.ANS + op)
            return
        }
        // Replace the operator(s) right before the cursor ("x-" counts as two).
        var start = cursor
        var removed = 0
        while (removed < 2) {
            val length = binaryOperatorLength(start)
            if (length == 0) break
            start -= length
            removed++
        }
        if (removed > 0) {
            if (start == 0 || text[start - 1] == Symbols.OPEN_PAREN || text[start - 1] == Symbols.EXPONENT) return
            val replaced = text.substring(0, start) + op + text.substring(cursor)
            if (replaced.length > Symbols.MAX_LENGTH) return
            text = replaced
            cursor = start + op.length
            return
        }
        val before = text[cursor - 1]
        if (before == Symbols.OPEN_PAREN || before == Symbols.EXPONENT) return
        insert(op)
    }

    private fun insertMinus() {
        val minus = Symbols.MINUS.toString()
        if (cursor == 0) {
            insert(minus)
            return
        }
        val before = text[cursor - 1]
        if (before == Symbols.PLUS) {
            text = text.substring(0, cursor - 1) + minus + text.substring(cursor)
            return
        }
        if (before == Symbols.MINUS) return
        insert(minus)
    }

    private fun insertPostfix(s: String) {
        if (cursor == 0) {
            insert(Symbols.ANS + s)
            return
        }
        val before = text[cursor - 1]
        if (binaryOperatorLength(cursor) > 0 || before == Symbols.OPEN_PAREN || before == Symbols.EXPONENT) return
        insert(s)
    }

    private fun backspace() {
        if (mode == DisplayMode.RESULT) {
            startEditing()
            cursor = text.length
            return
        }
        if (mode == DisplayMode.ERROR) leaveError()
        if (cursor == 0) return
        val length = ExpressionEditor.tokenEndingAt(text, cursor)?.length ?: 1
        text = text.removeRange(cursor - length, cursor)
        cursor -= length
    }

    private fun clearAll() {
        text = ""
        cursor = 0
        startEditing()
    }

    private fun pressEquals(): PressOutcome {
        if (mode == DisplayMode.RESULT) return PressOutcome.None
        if (mode == DisplayMode.ERROR) leaveError()
        if (text.isEmpty()) return PressOutcome.None

        text += ")".repeat(ExpressionEditor.missingClosingParens(text))
        cursor = text.length
        return when (val outcome = Evaluator.evaluate(text, context())) {
            is EvalResult.Value -> {
                mode = DisplayMode.RESULT
                result = outcome.value
                error = null
                ans = outcome.value
                fractionShown = false
                PressOutcome.Evaluated(text, outcome.value)
            }
            is EvalResult.Error -> {
                mode = DisplayMode.ERROR
                error = outcome.error
                result = null
                PressOutcome.None
            }
        }
    }

    private fun accumulateMemory(sign: Double): PressOutcome {
        if (mode == DisplayMode.RESULT) {
            memory += sign * (result ?: 0.0)
            return PressOutcome.None
        }
        if (mode == DisplayMode.ERROR) leaveError()
        if (text.isEmpty()) return PressOutcome.None
        val outcome = pressEquals()
        if (mode == DisplayMode.RESULT) memory += sign * (result ?: 0.0)
        return outcome
    }

    private fun fraction(): PressOutcome {
        val value = result
        if (mode != DisplayMode.RESULT || value == null) return PressOutcome.None
        if (FractionConverter.toFraction(value) == null) return PressOutcome.NoFraction
        fractionShown = !fractionShown
        return PressOutcome.None
    }

    // -------------------------------------------------------------- helpers

    /** Back to editing the current text (drops result, error and fraction view). */
    private fun startEditing() {
        mode = DisplayMode.EDITING
        result = null
        error = null
        fractionShown = false
    }

    private fun leaveError() {
        startEditing()
        cursor = text.length
    }

    private fun context() = EvalContext(angleUnit, ans, memory, random)

    private fun refreshPreview() {
        preview = null
        if (mode != DisplayMode.EDITING || text.isEmpty()) return
        if (text.contains(Symbols.RANDOM) || PLAIN_NUMBER.matches(text)) return
        val outcome = Evaluator.evaluate(text, context())
        if (outcome is EvalResult.Value) preview = outcome.value
    }

    private companion object {
        // A lone number (optionally signed, with exponent): nothing to preview.
        val PLAIN_NUMBER = Regex("^[\\u2212+]?[0-9]*\\.?[0-9]*(E[\\u2212+]?[0-9]*)?$")
    }
}
