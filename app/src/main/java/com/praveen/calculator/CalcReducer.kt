package com.praveen.calculator

data class HistoryItem(val expression: String, val result: String)

data class CalcState(
    val expression: String = "",
    val preview: String = "",
    val error: String? = null,
    /** True right after "=" — the expression then holds the result. */
    val finished: Boolean = false,
    val finishedExpression: String = "",
    val degrees: Boolean = true,
    val inverse: Boolean = false,
    val history: List<HistoryItem> = emptyList(),
)

/** All keypad behaviour as pure functions, so it can be unit-tested without Android. */
object CalcReducer {

    private const val OPS = "+−×÷^"
    private const val MAX_HISTORY = 50
    private val FUNCTION_TOKENS = listOf("sin⁻¹(", "cos⁻¹(", "tan⁻¹(", "sin(", "cos(", "tan(", "ln(", "log(", "√(")
    private val PLAIN_NUMBER = Regex("^−?[0-9.]*$")

    // ---- helpers ---------------------------------------------------------

    private fun trailingNumber(e: String): String = e.takeLastWhile { it in '0'..'9' || it == '.' }

    private fun fresh(s: CalcState): CalcState =
        if (s.finished) s.copy(expression = "", finished = false, finishedExpression = "", error = null)
        else s.copy(error = null)

    private fun canEndOperand(c: Char?): Boolean =
        c != null && (c in '0'..'9' || c == ')' || c == '%' || c == '!' || c == 'π' || c == 'e')

    private fun previewFor(s: CalcState): String {
        val e = s.expression
        if (s.finished || e.isBlank() || PLAIN_NUMBER.matches(e)) return ""
        return try {
            Evaluator.format(Evaluator(s.degrees).evaluate(e))
        } catch (_: CalcException) {
            ""
        }
    }

    private fun CalcState.refreshed() = copy(preview = previewFor(this))

    // ---- keys ------------------------------------------------------------

    fun digit(s: CalcState, d: Char): CalcState {
        val st = fresh(s)
        val e = st.expression
        val next = if (trailingNumber(e) == "0") e.dropLast(1) + d else e + d
        return st.copy(expression = next).refreshed()
    }

    fun dot(s: CalcState): CalcState {
        val st = fresh(s)
        val e = st.expression
        val t = trailingNumber(e)
        if (t.contains('.')) return st
        return st.copy(expression = if (t.isEmpty()) "$e" + "0." else "$e.").refreshed()
    }

    fun operator(s: CalcState, op: Char): CalcState {
        // After "=" the result is kept and the operator continues from it.
        val st = if (s.finished) s.copy(finished = false, finishedExpression = "", error = null) else s.copy(error = null)
        val e = st.expression
        if (e.isEmpty()) return if (op == '−') st.copy(expression = "−").refreshed() else st
        val last = e.last()
        if (last == '(') return if (op == '−') st.copy(expression = e + op).refreshed() else st
        if (last in OPS) {
            if (op == '−' && last in "×÷^") return st.copy(expression = e + op).refreshed()
            val base = e.trimEnd { it in OPS }
            if (base.isEmpty() || base.last() == '(') {
                return if (op == '−') st.copy(expression = base + op).refreshed() else st.copy(expression = base).refreshed()
            }
            return st.copy(expression = base + op).refreshed()
        }
        return st.copy(expression = e + op).refreshed()
    }

    fun parens(s: CalcState): CalcState {
        val st = fresh(s)
        val e = st.expression
        val open = e.count { it == '(' } - e.count { it == ')' }
        val close = open > 0 && canEndOperand(e.lastOrNull())
        return st.copy(expression = e + if (close) ")" else "(").refreshed()
    }

    /** "%", "!" and "^2" — only valid after an operand; they continue from a result. */
    fun postfix(s: CalcState, text: String): CalcState {
        val st = if (s.finished) s.copy(finished = false, finishedExpression = "", error = null) else s.copy(error = null)
        if (!canEndOperand(st.expression.lastOrNull())) return st
        return st.copy(expression = st.expression + text).refreshed()
    }

    fun percent(s: CalcState) = postfix(s, "%")

    /** Functions and constants such as "sin(", "√(", "π", "e", "10^(". */
    fun insert(s: CalcState, text: String): CalcState {
        val st = fresh(s)
        val e = st.expression
        val needsTimes = text.first() in '0'..'9' && (e.lastOrNull()?.let { it in '0'..'9' || it == '.' } == true)
        return st.copy(expression = e + (if (needsTimes) "×" else "") + text).refreshed()
    }

    fun backspace(s: CalcState): CalcState {
        val st = s.copy(finished = false, finishedExpression = "", error = null)
        val e = st.expression
        if (e.isEmpty()) return st
        val token = FUNCTION_TOKENS.firstOrNull { e.endsWith(it) }
        val next = if (token != null) e.dropLast(token.length) else e.dropLast(1)
        return st.copy(expression = next).refreshed()
    }

    fun clear(s: CalcState): CalcState =
        s.copy(expression = "", preview = "", error = null, finished = false, finishedExpression = "")

    fun evaluate(s: CalcState): CalcState {
        if (s.finished || s.expression.isBlank()) return s
        return try {
            val text = Evaluator.format(Evaluator(s.degrees).evaluate(s.expression))
            if (text == s.expression) return s.copy(preview = "", error = null)
            val item = HistoryItem(s.expression, text)
            val history = (listOf(item) + s.history.filterNot { it == item }).take(MAX_HISTORY)
            s.copy(
                expression = text,
                preview = "",
                error = null,
                finished = true,
                finishedExpression = s.expression,
                history = history,
            )
        } catch (e: CalcException) {
            s.copy(preview = "", error = e.message)
        }
    }

    fun toggleDegrees(s: CalcState) = s.copy(degrees = !s.degrees).refreshed()

    fun toggleInverse(s: CalcState) = s.copy(inverse = !s.inverse)

    fun loadHistory(s: CalcState, item: HistoryItem) =
        s.copy(expression = item.result, preview = "", error = null, finished = true, finishedExpression = item.expression)

    fun clearHistory(s: CalcState) = s.copy(history = emptyList())
}
