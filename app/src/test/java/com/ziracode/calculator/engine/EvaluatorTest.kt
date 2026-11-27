package com.ziracode.calculator.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class EvaluatorTest {

    // The minus sign is U+2212, not the ASCII hyphen.
    private val m = "−"

    private fun ev(
        expression: String,
        angle: AngleUnit = AngleUnit.DEG,
        ans: Double = 0.0,
        memory: Double = 0.0,
        random: () -> Double = { 0.0 }
    ): String {
        val context = EvalContext(angle, ans, memory, random)
        return when (val r = Evaluator.evaluate(expression, context)) {
            is EvalResult.Value -> NumberFormatter.format(r.value, FormatOptions())
            is EvalResult.Error -> r.error.name
        }
    }

    private fun check(expected: String, expression: String) = assertEquals(expression, expected, ev(expression))

    @Test fun arithmetic() {
        check("14", "2+3×4")
        check("20", "(2+3)×4")
        check("2.5", "10÷4")
        check("0.3", "0.1+0.2")
        check("0.1", "1${m}0.9")
        check("1", "1÷3×3")
    }

    @Test fun unaryMinusAndPowers() {
        check("${m}4", "${m}2²")
        check("4", "(${m}2)²")
        check("${m}4", "${m}2^2")
        check("512", "2^3^2")
        check("0.125", "2^${m}3")
        check("${m}6", "3×${m}2")
    }

    @Test fun implicitMultiplication() {
        check("6.28318530718", "2π")
        check("15", "3(4+1)")
        check("21", "(1+2)(3+4)")
        check("1", "2sin(30)")
        check(NumberFormatter.format(Math.PI / 2, FormatOptions()), "1÷2π")
    }

    @Test fun trigonometryInDegrees() {
        check("0.5", "sin(30)")
        check("0", "sin(180)")
        check("0", "cos(90)")
        check("1", "tan(45)")
        check("MATH", "tan(90)")
        check("${m}1", "sin(${m}90)")
        check("30", "sin${"⁻¹"}(0.5)")
        check("MATH", "cos${"⁻¹"}(2)")
    }

    @Test fun trigonometryInRadians() {
        assertEquals("0", ev("sin(π)", AngleUnit.RAD))
        assertEquals("${m}1", ev("cos(π)", AngleUnit.RAD))
        assertEquals("1.57079632679", ev("sin⁻¹(1)", AngleUnit.RAD))
    }

    @Test fun logarithmsAndExponentials() {
        check("1", "ln(e)")
        check("3", "log(1000)")
        check("MATH", "ln(0)")
        check("MATH", "log(${m}1)")
        check("2.71828182846", "e^(1)")
        check("100", "10^(2)")
    }

    @Test fun rootsAndFactorials() {
        check("4", "√(16)")
        check("1.41421356237", "√(2)")
        check("MATH", "√(${m}4)")
        check("${m}3", "∛(${m}27)")
        check("2", "3ˣ√8")
        check("${m}2", "3ˣ√(${m}8)")
        check("MATH", "2ˣ√(${m}4)")
        check("120", "5!")
        check("1", "0!")
        check("1.71122452428E98", "69!")
        check("OVERFLOW", "70!")
        check("MATH", "2.5!")
        check("MATH", "(${m}1)!")
    }

    @Test fun combinatorics() {
        check("10", "5C2")
        check("20", "5P2")
        check("4950", "100C2")
        check("MATH", "2C5")
    }

    @Test fun reciprocalAndDivision() {
        check("0.25", "4⁻¹")
        check("MATH", "0⁻¹")
        check("MATH", "1÷0")
    }

    @Test fun percent() {
        check("220", "200+10%")
        check("180", "200${m}10%")
        check("5", "50×10%")
        check("0.1", "10%")
        check("200.2", "200+10%×2")
    }

    @Test fun absoluteValueAndScientificNumbers() {
        check("5", "abs(${m}5)")
        check("1.2044E24", "6.022E23×2")
        check("0.001", "1E${m}3")
        check("OVERFLOW", "1E100")
        check("9.99E99", "9.99E99")
    }

    @Test fun unclosedParentheses() {
        check("14", "2×(3+4")
        check("0.5", "sin(30")
    }

    @Test fun hyperbolic() {
        check("0", "sinh(0)")
        check("1", "cosh(0)")
        check("0", "sinh⁻¹(0)")
        check("MATH", "cosh⁻¹(0.5)")
        check("MATH", "tanh⁻¹(1)")
    }

    @Test fun variables() {
        assertEquals("42", ev("Ans+1", ans = 41.0))
        assertEquals("6", ev("M×2", memory = 3.0))
        assertEquals("0.123", ev("Ran#", random = { 0.12345 }))
    }

    @Test fun syntaxErrors() {
        check("SYNTAX", "2×")
        check("SYNTAX", "()")
        check("SYNTAX", "5.5.5")
        check("SYNTAX", "E5")
        check("SYNTAX", "2)")
    }

    @Test fun moreSyntaxErrors() {
        check("SYNTAX", "5E")
        check("SYNTAX", "1E2E3")
        check("SYNTAX", "sin()")
        check("SYNTAX", "")
        check("SYNTAX", "2+*")
    }
}
