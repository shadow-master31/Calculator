package com.praveen.calculator

import org.junit.Assert.assertEquals
import org.junit.Test

class EvaluatorTest {

    private fun ev(expr: String, degrees: Boolean = true): String =
        Evaluator.format(Evaluator(degrees).evaluate(expr))

    private fun err(expr: String, degrees: Boolean = true): String? =
        try {
            ev(expr, degrees)
            null
        } catch (e: CalcException) {
            e.message
        }

    @Test
    fun basicArithmeticAndPrecedence() {
        assertEquals("14", ev("2+3×4"))
        assertEquals("20", ev("(2+3)×4"))
        assertEquals("2.5", ev("10÷4"))
        assertEquals("−2", ev("−5+3"))
        assertEquals("0.3", ev("0.1+0.2"))
    }

    @Test
    fun powersAreRightAssociativeAndBindTighterThanUnaryMinus() {
        assertEquals("512", ev("2^3^2"))
        assertEquals("−4", ev("−2^2"))
        assertEquals("0.5", ev("2^−1"))
    }

    @Test
    fun percentBehavesLikeAPhoneCalculator() {
        assertEquals("220", ev("200+10%"))
        assertEquals("180", ev("200−10%"))
        assertEquals("20", ev("200×10%"))
        assertEquals("0.5", ev("50%"))
    }

    @Test
    fun factorialAndRoots() {
        assertEquals("120", ev("5!"))
        assertEquals("1", ev("0!"))
        assertEquals("4", ev("√(16)"))
        assertEquals("3", ev("√9"))
    }

    @Test
    fun implicitMultiplicationAndAutoClosing() {
        assertEquals("14", ev("2(3+4)"))
        assertEquals("6.28318530718", ev("2π"))
        assertEquals("5", ev("(2+3"))
        assertEquals("5", ev("5+"))
    }

    @Test
    fun trigInDegrees() {
        assertEquals("0.5", ev("sin(30)"))
        assertEquals("0.5", ev("cos(60)"))
        assertEquals("0", ev("sin(180)"))
        assertEquals("1", ev("tan(45)"))
        assertEquals("30", ev("sin⁻¹(0.5)"))
    }

    @Test
    fun trigInRadians() {
        assertEquals("1", ev("sin(π÷2)", degrees = false))
    }

    @Test
    fun logarithms() {
        assertEquals("1", ev("ln(e)"))
        assertEquals("3", ev("log(1000)"))
    }

    @Test
    fun errors() {
        assertEquals("Can't divide by 0", err("1÷0"))
        assertEquals("Math error", err("√(−1)"))
        assertEquals("Math error", err("tan(90)"))
        assertEquals("Math error", err("ln(0)"))
        assertEquals("Format error", err("×3"))
        assertEquals("Format error", err("1.2.3"))
    }

    @Test
    fun formattingLargeAndSmallNumbers() {
        assertEquals("9.999999998E19", ev("9999999999×9999999999"))
        assertEquals("1E−10", Evaluator.format(1.0e-10))
        assertEquals("1.5E20", Evaluator.format(1.5e20))
        assertEquals("3E20", ev("1.5E20×2"))
        assertEquals("1000000", Evaluator.format(1000000.0))
    }

    @Test
    fun thousandsGrouping() {
        assertEquals("1,234,567+0.12345", Evaluator.group("1234567+0.12345"))
        assertEquals("999+12", Evaluator.group("999+12"))
    }
}
