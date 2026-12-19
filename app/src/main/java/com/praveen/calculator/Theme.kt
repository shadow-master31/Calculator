package com.praveen.calculator

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colours sampled from the reference design. */
object CalcColors {
    val Background = Color(0xFF0E0E13)
    val NumberKey = Color(0xFF23242F)
    val OperatorKey = Color(0xFF393D52)
    val ClearKey = Color(0xFF4E5280)
    val EqualsKey = Color(0xFFFBE3FF)
    val ScientificKey = Color(0xFF1B1C26)

    val OnNumber = Color(0xFFF2F2F8)
    val OnOperator = Color(0xFFD5D8EE)
    val OnClear = Color(0xFFFFFFFF)
    val OnEquals = Color(0xFF5D4366)
    val OnScientific = Color(0xFFC3C6DC)

    val Secondary = Color(0xFF9A9CB0)
    val Error = Color(0xFFFFB4AB)
}

@Composable
fun CalculatorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = CalcColors.Background,
            surface = CalcColors.Background,
            onBackground = CalcColors.OnNumber,
            onSurface = CalcColors.OnNumber,
            primary = CalcColors.EqualsKey,
        ),
        content = content,
    )
}
