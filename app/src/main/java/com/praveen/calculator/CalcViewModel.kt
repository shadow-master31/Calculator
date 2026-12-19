package com.praveen.calculator

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

class CalcViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("calculator", Context.MODE_PRIVATE)

    var state by mutableStateOf(
        CalcState(
            history = loadHistory(),
            degrees = prefs.getBoolean(KEY_DEGREES, true),
        )
    )
        private set

    var haptics by mutableStateOf(prefs.getBoolean(KEY_HAPTICS, true))
        private set

    private fun update(block: (CalcState) -> CalcState) {
        val old = state
        val new = block(old)
        state = new
        if (new.history != old.history) saveHistory(new.history)
        if (new.degrees != old.degrees) prefs.edit().putBoolean(KEY_DEGREES, new.degrees).apply()
    }

    fun digit(c: Char) = update { CalcReducer.digit(it, c) }
    fun dot() = update { CalcReducer.dot(it) }
    fun operator(op: Char) = update { CalcReducer.operator(it, op) }
    fun parens() = update { CalcReducer.parens(it) }
    fun percent() = update { CalcReducer.percent(it) }
    fun postfix(text: String) = update { CalcReducer.postfix(it, text) }
    fun insert(text: String) = update { CalcReducer.insert(it, text) }
    fun backspace() = update { CalcReducer.backspace(it) }
    fun clear() = update { CalcReducer.clear(it) }
    fun evaluate() = update { CalcReducer.evaluate(it) }
    fun toggleDegrees() = update { CalcReducer.toggleDegrees(it) }
    fun toggleInverse() = update { CalcReducer.toggleInverse(it) }
    fun loadHistory(item: HistoryItem) = update { CalcReducer.loadHistory(it, item) }
    fun clearHistory() = update { CalcReducer.clearHistory(it) }

    fun toggleHaptics() {
        haptics = !haptics
        prefs.edit().putBoolean(KEY_HAPTICS, haptics).apply()
    }

    // ---- history persistence ---------------------------------------------

    private fun saveHistory(items: List<HistoryItem>) {
        val text = items.joinToString("\n") { it.expression + "\t" + it.result }
        prefs.edit().putString(KEY_HISTORY, text).apply()
    }

    private fun loadHistory(): List<HistoryItem> =
        prefs.getString(KEY_HISTORY, "").orEmpty()
            .lines()
            .mapNotNull { line ->
                val parts = line.split("\t")
                if (parts.size == 2 && parts[0].isNotEmpty()) HistoryItem(parts[0], parts[1]) else null
            }

    private companion object {
        const val KEY_DEGREES = "degrees"
        const val KEY_HAPTICS = "haptics"
        const val KEY_HISTORY = "history"
    }
}
