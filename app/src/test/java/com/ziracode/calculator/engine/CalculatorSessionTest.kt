package com.ziracode.calculator.engine

import com.ziracode.calculator.engine.Key.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorSessionTest {

    private val m = "−"

    private fun session() = CalculatorSession(random = { 0.0 })

    /** Presses the keys and returns the outcome of the last one. */
    private fun CalculatorSession.keys(vararg keys: Key): PressOutcome {
        var outcome: PressOutcome = PressOutcome.None
        for (key in keys) outcome = press(key)
        return outcome
    }

    private fun shown(value: Double?) = NumberFormatter.format(value!!, FormatOptions())

    @Test fun additionGivesResultAndHistoryEntry() {
        val s = session()
        val outcome = s.keys(DIGIT_2, ADD, DIGIT_3, EQUALS)
        assertEquals(DisplayMode.RESULT, s.mode)
        assertEquals(5.0, s.result!!, 0.0)
        assertEquals(PressOutcome.Evaluated("2+3", 5.0), outcome)
    }

    @Test fun binaryOperatorsReplaceEachOther() {
        assertEquals("2×", session().apply { keys(DIGIT_2, ADD, MULTIPLY) }.text)
        assertEquals("2×$m", session().apply { keys(DIGIT_2, MULTIPLY, SUBTRACT) }.text)
        assertEquals("2+", session().apply { keys(DIGIT_2, MULTIPLY, SUBTRACT, ADD) }.text)
        assertEquals("2$m", session().apply { keys(DIGIT_2, ADD, SUBTRACT) }.text)
    }

    @Test fun operatorOnEmptyTextUsesAns() {
        assertEquals("Ans×", session().apply { keys(MULTIPLY) }.text)
        assertEquals("Ans²", session().apply { keys(SQUARE) }.text)
        assertEquals("$m", session().apply { keys(SUBTRACT) }.text)
    }

    @Test fun operatorsAfterOpenParenAreIgnored() {
        assertEquals("(", session().apply { keys(PAREN_OPEN, MULTIPLY) }.text)
        assertEquals("sin(", session().apply { keys(SIN, ADD, PERCENT, FACTORIAL) }.text)
        assertEquals("(${m}", session().apply { keys(PAREN_OPEN, SUBTRACT) }.text)
        assertEquals("(${m}", session().apply { keys(PAREN_OPEN, SUBTRACT, ADD) }.text)
    }

    @Test fun afterResultOperatorContinuesFromAns() {
        val s = session()
        s.keys(DIGIT_2, ADD, DIGIT_3, EQUALS, MULTIPLY, DIGIT_2, EQUALS)
        assertEquals("Ans×2", s.text)
        assertEquals(10.0, s.result!!, 0.0)
    }

    @Test fun afterResultDigitStartsNewExpression() {
        val s = session()
        s.keys(DIGIT_2, ADD, DIGIT_3, EQUALS, DIGIT_7)
        assertEquals("7", s.text)
        assertEquals(DisplayMode.EDITING, s.mode)
    }

    @Test fun afterResultBackspaceReturnsToEditing() {
        val s = session()
        s.keys(DIGIT_2, ADD, DIGIT_3, EQUALS, BACKSPACE)
        assertEquals("2+3", s.text)
        assertEquals(DisplayMode.EDITING, s.mode)
        assertEquals(3, s.cursor)
    }

    @Test fun equalsTwiceDoesNothing() {
        val s = session()
        s.keys(DIGIT_2, ADD, DIGIT_3, EQUALS)
        assertEquals(PressOutcome.None, s.press(EQUALS))
        assertEquals(DisplayMode.RESULT, s.mode)
    }

    @Test fun decimalPoint() {
        assertEquals("0.", session().apply { keys(DECIMAL) }.text)
        assertEquals("1.5", session().apply { keys(DIGIT_1, DECIMAL, DIGIT_5, DECIMAL) }.text)
        assertEquals("2+0.", session().apply { keys(DIGIT_2, ADD, DECIMAL) }.text)
    }

    @Test fun exponentKey() {
        assertEquals("6E23", session().apply { keys(DIGIT_6, EXP, DIGIT_2, DIGIT_3) }.text)
        assertEquals("2+", session().apply { keys(DIGIT_2, ADD, EXP) }.text)
        assertEquals("6E2", session().apply { keys(DIGIT_6, EXP, EXP, DIGIT_2) }.text)
        assertEquals("2E${m}3", session().apply { keys(DIGIT_2, EXP, SUBTRACT, DIGIT_3) }.text)
    }

    @Test fun zeroTimesMinusOneIsNotNegativeZero() {
        val s = session()
        s.keys(DIGIT_0, MULTIPLY, SUBTRACT, DIGIT_1, EQUALS)
        assertEquals(DisplayMode.RESULT, s.mode)
        assertEquals("0", shown(s.result))
    }

    @Test fun secondAndHypFunctions() {
        assertEquals("sin(", session().apply { keys(SIN) }.text)
        val second = session().apply { keys(SECOND, SIN) }
        assertEquals("sin⁻¹(", second.text)
        assertFalse(second.second)
        assertEquals("sinh(", session().apply { keys(HYP, SIN) }.text)
        assertEquals("sinh⁻¹(", session().apply { keys(SECOND, HYP, SIN) }.text)
        val digit = session().apply { keys(SECOND, DIGIT_5) }
        assertEquals("5", digit.text)
        assertFalse(digit.second)
    }

    @Test fun secondFunctionsOfOtherKeys() {
        assertEquals("e^(", session().apply { keys(SECOND, LN) }.text)
        assertEquals("10^(", session().apply { keys(SECOND, LOG) }.text)
        assertEquals("Ans³", session().apply { keys(SECOND, SQUARE) }.text)
        assertEquals("3ˣ√", session().apply { keys(DIGIT_3, SECOND, POWER) }.text)
        assertEquals("∛(", session().apply { keys(SECOND, SQRT) }.text)
        assertEquals("abs(", session().apply { keys(SECOND, RECIPROCAL) }.text)
        assertEquals("Ran#", session().apply { keys(SECOND, PI) }.text)
        assertEquals("5P", session().apply { keys(DIGIT_5, SECOND, NCR) }.text)
        assertEquals("5C", session().apply { keys(DIGIT_5, NCR) }.text)
    }

    @Test fun angleKeyKeepsSecondActive() {
        val s = session()
        s.keys(SECOND, ANGLE)
        assertTrue(s.second)
        assertEquals(AngleUnit.RAD, s.angleUnit)
        s.keys(ANGLE)
        assertEquals(AngleUnit.DEG, s.angleUnit)
    }

    @Test fun backspaceDeletesWholeTokens() {
        assertEquals("", session().apply { keys(SIN, BACKSPACE) }.text)
        assertEquals("", session().apply { keys(ANS, BACKSPACE) }.text)
        assertEquals("", session().apply { keys(SECOND, PI, BACKSPACE) }.text)
        assertEquals("4", session().apply { keys(DIGIT_4, RECIPROCAL, BACKSPACE) }.text)
        assertEquals("1", session().apply { keys(DIGIT_1, DIGIT_2, BACKSPACE) }.text)
    }

    @Test fun smartParenthesis() {
        assertEquals("(", session().apply { keys(PAREN_SMART) }.text)
        assertEquals("(2)", session().apply { keys(PAREN_SMART, DIGIT_2, PAREN_SMART) }.text)
        assertEquals("2(", session().apply { keys(DIGIT_2, PAREN_SMART) }.text)
        assertEquals("(2+(", session().apply { keys(PAREN_SMART, DIGIT_2, ADD, PAREN_SMART) }.text)
        assertEquals("sin(30)", session().apply { keys(SIN, DIGIT_3, DIGIT_0, PAREN_SMART) }.text)
    }

    @Test fun parenthesesAreClosedByEquals() {
        val s = session()
        s.keys(DIGIT_2, MULTIPLY, PAREN_SMART, DIGIT_3, ADD, DIGIT_4, EQUALS)
        assertEquals("2×(3+4)", s.text)
        assertEquals(14.0, s.result!!, 0.0)
    }

    @Test fun mathErrorAndRecovery() {
        val s = session()
        s.keys(DIGIT_1, DIVIDE, DIGIT_0, EQUALS)
        assertEquals(DisplayMode.ERROR, s.mode)
        assertEquals(CalcError.MATH, s.error)
        s.press(DIGIT_5)
        assertEquals("1÷05", s.text)
        assertEquals(DisplayMode.EDITING, s.mode)
        assertNull(s.error)
    }

    @Test fun clearAllKeepsAnsMemoryAndAngle() {
        val s = session()
        s.keys(DIGIT_5, MEMORY_ADD, ANGLE, CLEAR_ALL)
        assertEquals("", s.text)
        assertEquals(DisplayMode.EDITING, s.mode)
        assertEquals(5.0, s.memory, 0.0)
        assertEquals(5.0, s.ans, 0.0)
        assertEquals(AngleUnit.RAD, s.angleUnit)
    }

    @Test fun clearAllLeavesError() {
        val s = session()
        s.keys(DIGIT_1, DIVIDE, DIGIT_0, EQUALS, CLEAR_ALL)
        assertEquals(DisplayMode.EDITING, s.mode)
        assertNull(s.error)
        assertEquals("", s.text)
    }

    @Test fun memory() {
        val s = session()
        s.keys(DIGIT_5, MEMORY_ADD)
        assertEquals(5.0, s.memory, 0.0)
        assertEquals(DisplayMode.RESULT, s.mode)
        assertEquals(5.0, s.result!!, 0.0)
        s.press(MEMORY_RECALL)
        assertEquals("M", s.text)
        s.keys(MULTIPLY, DIGIT_2, EQUALS)
        assertEquals(10.0, s.result!!, 0.0)
        s.keys(MEMORY_SUBTRACT)
        assertEquals(-5.0, s.memory, 0.0)
        s.press(MEMORY_CLEAR)
        assertEquals(0.0, s.memory, 0.0)
    }

    @Test fun memoryAddThenClearAll() {
        val s = session()
        s.keys(DIGIT_5, MEMORY_ADD, CLEAR_ALL)
        assertEquals(5.0, s.memory, 0.0)
        assertEquals("", s.text)
    }

    @Test fun memoryAddWithErrorKeepsMemory() {
        val s = session()
        s.keys(DIGIT_1, DIVIDE, DIGIT_0, MEMORY_ADD)
        assertEquals(0.0, s.memory, 0.0)
        assertEquals(DisplayMode.ERROR, s.mode)
    }

    @Test fun livePreview() {
        val s = session()
        s.keys(DIGIT_3, ADD, DIGIT_4)
        assertEquals(7.0, s.preview!!, 0.0)
        val number = session().apply { keys(DIGIT_3, DIGIT_4) }
        assertNull(number.preview)
    }

    @Test fun previewHiddenForErrorsRandomAndOutsideEditing() {
        assertNull(session().apply { keys(DIGIT_1, DIVIDE, DIGIT_0) }.preview)
        assertNull(session().apply { keys(SECOND, PI, ADD, DIGIT_1) }.preview)
        assertNull(session().apply { keys(DIGIT_1, ADD, DIGIT_1, EQUALS) }.preview)
        assertNull(session().apply { keys(SUBTRACT, DIGIT_5) }.preview)
    }

    @Test fun fractionToggle() {
        val s = session()
        s.keys(DIGIT_1, DIVIDE, DIGIT_4, EQUALS)
        assertEquals(PressOutcome.None, s.press(FRACTION))
        assertTrue(s.fractionShown)
        s.press(FRACTION)
        assertFalse(s.fractionShown)
    }

    @Test fun fractionOfWholeNumberReportsNoFraction() {
        val s = session()
        s.keys(DIGIT_2, EQUALS)
        assertEquals(PressOutcome.NoFraction, s.press(FRACTION))
        assertFalse(s.fractionShown)
    }

    @Test fun fractionIsIgnoredWhileEditing() {
        val s = session().apply { keys(DIGIT_1, DIVIDE, DIGIT_4) }
        assertEquals(PressOutcome.None, s.press(FRACTION))
        assertFalse(s.fractionShown)
        assertEquals("1÷4", s.text)
    }

    @Test fun insertionHappensAtTheCursor() {
        val s = session().apply { keys(DIGIT_2, ADD, DIGIT_3) }
        s.moveCursor(1)
        s.press(DIGIT_5)
        assertEquals("25+3", s.text)
        assertEquals(2, s.cursor)
    }

    @Test fun movingCursorSnapsToTokenEnd() {
        val s = session().apply { keys(DIGIT_2, ADD, SIN, DIGIT_3, DIGIT_0, PAREN_CLOSE) }
        s.moveCursor(3)
        assertEquals(6, s.cursor)
        s.moveCursor(2)
        assertEquals(2, s.cursor)
    }

    @Test fun movingCursorAfterResultResumesEditing() {
        val s = session()
        s.keys(DIGIT_2, ADD, DIGIT_3, EQUALS)
        s.moveCursor(1)
        assertEquals(DisplayMode.EDITING, s.mode)
        assertEquals("2+3", s.text)
        assertNull(s.result)
    }

    @Test fun maximumLengthIs200() {
        val s = session()
        repeat(201) { s.press(DIGIT_1) }
        assertEquals(200, s.text.length)
    }

    @Test fun loadExpression() {
        val s = session()
        s.keys(DIGIT_2, EQUALS)
        s.loadExpression("3+4")
        assertEquals("3+4", s.text)
        assertEquals(3, s.cursor)
        assertEquals(DisplayMode.EDITING, s.mode)
        assertEquals(7.0, s.preview!!, 0.0)
    }

    @Test fun restoreRebuildsTheState() {
        val s = session()
        s.restore("2+3", 3, DisplayMode.RESULT, 5.0, null, true)
        assertEquals(DisplayMode.RESULT, s.mode)
        assertEquals(5.0, s.result!!, 0.0)
        assertTrue(s.fractionShown)
        s.restore("1÷0", 3, DisplayMode.ERROR, null, CalcError.MATH, false)
        assertEquals(CalcError.MATH, s.error)
        // A result mode without a result is not valid: falls back to editing.
        s.restore("7", 1, DisplayMode.RESULT, null, null, false)
        assertEquals(DisplayMode.EDITING, s.mode)
    }

    @Test fun ansIsUsedInTheNextCalculation() {
        val s = CalculatorSession(ans = 41.0, random = { 0.0 })
        s.keys(ANS, ADD, DIGIT_1, EQUALS)
        assertEquals(42.0, s.result!!, 0.0)
    }

    @Test fun anglesAffectEvaluation() {
        val s = session()
        s.keys(SIN, DIGIT_3, DIGIT_0, EQUALS)
        assertEquals("0.5", shown(s.result))
        val rad = CalculatorSession(angleUnit = AngleUnit.RAD)
        rad.keys(SIN, PI, EQUALS)
        assertEquals("0", shown(rad.result))
    }
}
