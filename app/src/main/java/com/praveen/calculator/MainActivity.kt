package com.praveen.calculator

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LocalHaptics = compositionLocalOf { true }

class MainActivity : ComponentActivity() {

    private val viewModel: CalcViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            CalculatorTheme {
                CompositionLocalProvider(LocalHaptics provides viewModel.haptics) {
                    CalculatorScreen(viewModel)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------

@Composable
private fun CalculatorScreen(vm: CalcViewModel) {
    val state = vm.state
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    var scientificOpen by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = historyOpen) { historyOpen = false }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CalcColors.Background)
            .systemBarsPadding(),
    ) {
        TopBar(
            onHistory = { historyOpen = !historyOpen },
            onClearHistory = { vm.clearHistory() },
            haptics = vm.haptics,
            onToggleHaptics = { vm.toggleHaptics() },
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Display(state = state, modifier = Modifier.fillMaxSize())
            AnimatedVisibility(
                visible = historyOpen,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                HistoryPanel(
                    entries = state.history,
                    onPick = {
                        vm.loadHistory(it)
                        historyOpen = false
                    },
                    onClear = { vm.clearHistory() },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { scientificOpen = !scientificOpen }) {
                Icon(
                    imageVector = Icons.Filled.UnfoldMore,
                    contentDescription = "Toggle scientific functions",
                    tint = CalcColors.Secondary,
                )
            }
        }

        AnimatedVisibility(
            visible = scientificOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            ScientificPanel(vm)
        }

        Keypad(vm, modifier = Modifier.weight(1.35f).fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp))
    }
}

// ---------------------------------------------------------------------------
// Top bar + history
// ---------------------------------------------------------------------------

@Composable
private fun TopBar(
    onHistory: () -> Unit,
    onClearHistory: () -> Unit,
    haptics: Boolean,
    onToggleHaptics: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onHistory) {
            Icon(Icons.Filled.History, contentDescription = "History", tint = CalcColors.OnOperator)
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = CalcColors.OnOperator)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Clear history") },
                    onClick = {
                        onClearHistory()
                        menuOpen = false
                    },
                )
                DropdownMenuItem(
                    text = { Text(if (haptics) "Vibration: on" else "Vibration: off") },
                    onClick = {
                        onToggleHaptics()
                        menuOpen = false
                    },
                )
            }
        }
    }
}

@Composable
private fun HistoryPanel(entries: List<HistoryItem>, onPick: (HistoryItem) -> Unit, onClear: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(CalcColors.Background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("History", color = CalcColors.Secondary, fontSize = 16.sp)
            TextButton(onClick = onClear, enabled = entries.isNotEmpty()) { Text("Clear") }
        }
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No history yet", color = CalcColors.Secondary, fontSize = 16.sp)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(entries) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(item) }
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(Evaluator.group(item.expression), color = CalcColors.Secondary, fontSize = 18.sp)
                        Text("= " + Evaluator.group(item.result), color = CalcColors.OnNumber, fontSize = 28.sp)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Display
// ---------------------------------------------------------------------------

private fun displaySize(length: Int): TextUnit = when {
    length <= 7 -> 64.sp
    length <= 10 -> 52.sp
    length <= 14 -> 42.sp
    else -> 34.sp
}

@Composable
private fun Display(state: CalcState, modifier: Modifier = Modifier) {
    val shown = Evaluator.group(state.expression)
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (state.finished) {
            ScrollingText(
                text = Evaluator.group(state.finishedExpression) + " =",
                fontSize = 24.sp,
                color = CalcColors.Secondary,
            )
        }
        ScrollingText(text = shown, fontSize = displaySize(shown.length), color = CalcColors.OnNumber)
        Box(modifier = Modifier.height(40.dp).fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            val error = state.error
            if (error != null) {
                Text(error, color = CalcColors.Error, fontSize = 22.sp, maxLines = 1)
            } else if (state.preview.isNotEmpty()) {
                Text(Evaluator.group(state.preview), color = CalcColors.Secondary, fontSize = 28.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ScrollingText(text: String, fontSize: TextUnit, color: Color) {
    val scroll = rememberScrollState()
    LaunchedEffect(text, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Text(
            text = text,
            color = color,
            fontSize = fontSize,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.horizontalScroll(scroll),
        )
    }
}

// ---------------------------------------------------------------------------
// Keys
// ---------------------------------------------------------------------------

private enum class KeyKind { Number, Operator, Clear, Equals }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyButton(
    modifier: Modifier,
    container: Color,
    shape: Shape = CircleShape,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val haptics = LocalHaptics.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(container)
            .combinedClickable(
                onClick = {
                    if (haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onClick()
                },
                onLongClick = onLongClick?.let { action ->
                    {
                        if (haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        action()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun RowScope.Key(
    label: String? = null,
    icon: ImageVector? = null,
    description: String? = null,
    kind: KeyKind = KeyKind.Number,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val container = when (kind) {
        KeyKind.Number -> CalcColors.NumberKey
        KeyKind.Operator -> CalcColors.OperatorKey
        KeyKind.Clear -> CalcColors.ClearKey
        KeyKind.Equals -> CalcColors.EqualsKey
    }
    val contentColor = when (kind) {
        KeyKind.Number -> CalcColors.OnNumber
        KeyKind.Operator -> CalcColors.OnOperator
        KeyKind.Clear -> CalcColors.OnClear
        KeyKind.Equals -> CalcColors.OnEquals
    }
    KeyButton(
        modifier = Modifier.weight(1f).fillMaxHeight().padding(4.dp),
        container = container,
        onLongClick = onLongClick,
        onClick = onClick,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = description, tint = contentColor)
        } else if (label != null) {
            Text(label, color = contentColor, fontSize = 34.sp, fontWeight = FontWeight.Normal)
        }
    }
}

@Composable
private fun ColumnScope.KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
}

@Composable
private fun Keypad(vm: CalcViewModel, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        KeyRow {
            Key("AC", kind = KeyKind.Clear) { vm.clear() }
            Key("( )", kind = KeyKind.Operator) { vm.parens() }
            Key("%", kind = KeyKind.Operator) { vm.percent() }
            Key("÷", kind = KeyKind.Operator) { vm.operator('÷') }
        }
        KeyRow {
            Key("7") { vm.digit('7') }
            Key("8") { vm.digit('8') }
            Key("9") { vm.digit('9') }
            Key("×", kind = KeyKind.Operator) { vm.operator('×') }
        }
        KeyRow {
            Key("4") { vm.digit('4') }
            Key("5") { vm.digit('5') }
            Key("6") { vm.digit('6') }
            Key("−", kind = KeyKind.Operator) { vm.operator('−') }
        }
        KeyRow {
            Key("1") { vm.digit('1') }
            Key("2") { vm.digit('2') }
            Key("3") { vm.digit('3') }
            Key("+", kind = KeyKind.Operator) { vm.operator('+') }
        }
        KeyRow {
            Key("0") { vm.digit('0') }
            Key(".") { vm.dot() }
            Key(
                icon = Icons.AutoMirrored.Outlined.Backspace,
                description = "Backspace",
                onLongClick = { vm.clear() },
            ) { vm.backspace() }
            Key("=", kind = KeyKind.Equals) { vm.evaluate() }
        }
    }
}

// ---------------------------------------------------------------------------
// Scientific panel
// ---------------------------------------------------------------------------

@Composable
private fun RowScope.SciKey(label: String, highlighted: Boolean = false, onClick: () -> Unit) {
    KeyButton(
        modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 4.dp, vertical = 3.dp),
        container = if (highlighted) CalcColors.ClearKey else CalcColors.ScientificKey,
        shape = RoundedCornerShape(26.dp),
        onClick = onClick,
    ) {
        Text(
            label,
            color = if (highlighted) CalcColors.OnClear else CalcColors.OnScientific,
            fontSize = 18.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}

@Composable
private fun ScientificPanel(vm: CalcViewModel) {
    val s = vm.state
    val inv = s.inverse
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth().height(52.dp)) {
            SciKey("INV", highlighted = inv) { vm.toggleInverse() }
            SciKey(if (inv) "sin⁻¹" else "sin") { vm.insert(if (inv) "sin⁻¹(" else "sin(") }
            SciKey(if (inv) "cos⁻¹" else "cos") { vm.insert(if (inv) "cos⁻¹(" else "cos(") }
            SciKey(if (inv) "tan⁻¹" else "tan") { vm.insert(if (inv) "tan⁻¹(" else "tan(") }
        }
        Row(modifier = Modifier.fillMaxWidth().height(52.dp)) {
            SciKey(if (inv) "eˣ" else "ln") { vm.insert(if (inv) "e^(" else "ln(") }
            SciKey(if (inv) "10ˣ" else "log") { vm.insert(if (inv) "10^(" else "log(") }
            SciKey(if (inv) "x²" else "√") { if (inv) vm.postfix("^2") else vm.insert("√(") }
            SciKey("xʸ") { vm.operator('^') }
        }
        Row(modifier = Modifier.fillMaxWidth().height(52.dp)) {
            SciKey("π") { vm.insert("π") }
            SciKey("e") { vm.insert("e") }
            SciKey("x!") { vm.postfix("!") }
            SciKey(if (s.degrees) "DEG" else "RAD") { vm.toggleDegrees() }
        }
    }
}
