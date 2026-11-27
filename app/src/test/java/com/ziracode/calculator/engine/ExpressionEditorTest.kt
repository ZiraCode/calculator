package com.ziracode.calculator.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpressionEditorTest {

    private val m = "−"

    @Test fun snapCursorMovesToTokenEnd() {
        assertEquals(6, ExpressionEditor.snapCursor("2+sin(30)", 3))
        assertEquals(6, ExpressionEditor.snapCursor("2+sin(30)", 5))
    }

    @Test fun snapCursorLeavesOtherPositions() {
        assertEquals(2, ExpressionEditor.snapCursor("2+sin(30)", 2))
        assertEquals(6, ExpressionEditor.snapCursor("2+sin(30)", 6))
        assertEquals(9, ExpressionEditor.snapCursor("2+sin(30)", 99))
        assertEquals(0, ExpressionEditor.snapCursor("2+sin(30)", -4))
    }

    @Test fun snapCursorInsideAnsAndRandom() {
        assertEquals(3, ExpressionEditor.snapCursor("Ans+1", 1))
        assertEquals(4, ExpressionEditor.snapCursor("Ran#", 2))
    }

    @Test fun tokenEndingAtFindsLongestToken() {
        assertEquals("sinh⁻¹(", ExpressionEditor.tokenEndingAt("2+sinh⁻¹(", 9))
        assertEquals("sin(", ExpressionEditor.tokenEndingAt("2+sin(", 6))
        assertEquals("Ans", ExpressionEditor.tokenEndingAt("Ans", 3))
        assertEquals("Ran#", ExpressionEditor.tokenEndingAt("2Ran#", 5))
        assertEquals("⁻¹", ExpressionEditor.tokenEndingAt("4⁻¹", 3))
        assertEquals("ˣ√", ExpressionEditor.tokenEndingAt("3ˣ√", 3))
        assertNull(ExpressionEditor.tokenEndingAt("12", 2))
        assertNull(ExpressionEditor.tokenEndingAt("", 0))
    }

    @Test fun multiCharTokensAreSortedLongestFirst() {
        val lengths = ExpressionEditor.MULTI_CHAR_TOKENS.map { it.length }
        assertEquals(lengths.sortedDescending(), lengths)
    }

    @Test fun parenthesisCounting() {
        assertEquals(2, ExpressionEditor.openParenCount("2×(sin(3", 8))
        assertEquals(1, ExpressionEditor.openParenCount("2×(sin(3)", 9))
        assertEquals(0, ExpressionEditor.openParenCount("2×(sin(3", 0))
        assertEquals(0, ExpressionEditor.openParenCount("2)", 2))
        assertEquals(2, ExpressionEditor.missingClosingParens("2×(sin(3"))
        assertEquals(0, ExpressionEditor.missingClosingParens("(2)"))
    }

    @Test fun currentNumberBefore() {
        assertEquals("12.5", ExpressionEditor.currentNumberBefore("3+12.5", 6))
        assertEquals("6E23", ExpressionEditor.currentNumberBefore("1+6E23", 6))
        assertEquals("2E${m}3", ExpressionEditor.currentNumberBefore("2E${m}3", 4))
        assertEquals("2E${m}", ExpressionEditor.currentNumberBefore("2E${m}", 3))
        assertEquals("", ExpressionEditor.currentNumberBefore("3+", 2))
        assertEquals("", ExpressionEditor.currentNumberBefore("3${m}", 2))
        assertEquals("3", ExpressionEditor.currentNumberBefore("3${m}3", 3))
        assertEquals("", ExpressionEditor.currentNumberBefore("", 0))
    }
}
