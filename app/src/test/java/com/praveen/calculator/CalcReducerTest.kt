package com.praveen.calculator

import org.junit.Assert.assertEquals
import org.junit.Test

class CalcReducerTest {

    /** Types a sequence: digits, '.', operators, 'C'=clear, '='=evaluate, '('=parens, '%'=percent, '<'=backspace. */
    private fun type(keys: String, from: CalcState = CalcState()): CalcState {
        var s = from
        for (k in keys) {
            s = when (k) {
                in '0'..'9' -> CalcReducer.digit(s, k)
                '.' -> CalcReducer.dot(s)
                '+', '−', '×', '÷', '^' -> CalcReducer.operator(s, k)
                '(' -> CalcReducer.parens(s)
                '%' -> CalcReducer.percent(s)
                '<' -> CalcReducer.backspace(s)
                'C' -> CalcReducer.clear(s)
                '=' -> CalcReducer.evaluate(s)
                else -> error("unknown key $k")
            }
        }
        return s
    }

    @Test
    fun livePreviewWhileTyping() {
        val s = type("12+3")
        assertEquals("12+3", s.expression)
        assertEquals("15", s.preview)
        assertEquals("", type("12").preview)
    }

    @Test
    fun equalsShowsResultAndStoresHistory() {
        val s = type("12+3=")
        assertEquals("15", s.expression)
        assertEquals(true, s.finished)
        assertEquals("12+3", s.finishedExpression)
        assertEquals(1, s.history.size)
        assertEquals(HistoryItem("12+3", "15"), s.history[0])
    }

    @Test
    fun digitAfterResultStartsNewCalculationButOperatorContinues() {
        val done = type("12+3=")
        assertEquals("7", type("7", done).expression)
        assertEquals("15×", type("×", done).expression)
        assertEquals("15×2", type("×2", done).expression)
    }

    @Test
    fun inputRules() {
        assertEquals("5", type("05").expression)
        assertEquals("1.5", type("1.5.").expression)
        assertEquals("0.5", type(".5").expression)
        assertEquals("5×", type("5+×").expression)
        assertEquals("5×−", type("5×−").expression)
        assertEquals("5+", type("5×−+").expression)
        assertEquals("−", type("−").expression)
        assertEquals("", type("+").expression)
    }

    @Test
    fun parenthesesAreSmart() {
        assertEquals("(", type("(").expression)
        assertEquals("(5)", type("(5(").expression)
        assertEquals("(5)(", type("(5((").expression)
        assertEquals("(2+3)×4", type("(2+3(×4").expression)
        assertEquals("20", type("(2+3(×4").preview)
    }

    @Test
    fun percentAndBackspaceAndClear() {
        assertEquals("220", type("200+10%").preview)
        assertEquals("", type("%").expression)
        assertEquals("12", type("123<").expression)
        assertEquals("", type("5C").expression)
    }

    @Test
    fun functionTokensAreRemovedWhole() {
        val s = CalcReducer.insert(CalcState(), "sin(")
        assertEquals("sin(", s.expression)
        assertEquals("", CalcReducer.backspace(s).expression)
        val inv = CalcReducer.insert(CalcState(), "sin⁻¹(")
        assertEquals("", CalcReducer.backspace(inv).expression)
    }

    @Test
    fun insertingTenPowerAfterNumberAddsMultiplication() {
        val s = type("5")
        assertEquals("5×10^(", CalcReducer.insert(s, "10^(").expression)
    }

    @Test
    fun errorsKeepTheExpression() {
        val s = type("1÷0=")
        assertEquals("Can't divide by 0", s.error)
        assertEquals("1÷0", s.expression)
        assertEquals(0, s.history.size)
        assertEquals(null, type("5", s).error)
    }

    @Test
    fun degreeToggleAndInverseToggle() {
        assertEquals(false, CalcReducer.toggleDegrees(CalcState()).degrees)
        assertEquals(true, CalcReducer.toggleInverse(CalcState()).inverse)
    }
}
