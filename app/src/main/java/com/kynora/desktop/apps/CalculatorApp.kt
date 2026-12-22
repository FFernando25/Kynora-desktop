package com.kynora.desktop.apps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kynora.desktop.core.Calculator
import com.kynora.desktop.ui.SilverDim

private val keys = listOf(
    listOf("C", "(", ")", "⌫"),
    listOf("7", "8", "9", "÷"),
    listOf("4", "5", "6", "×"),
    listOf("1", "2", "3", "−"),
    listOf("0", ",", "%", "+"),
)

@Composable
fun CalculatorApp() {
    var expr by remember { mutableStateOf("") }
    var history by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { focus.requestFocus() }

    fun press(k: String) {
        when (k) {
            "C" -> { expr = ""; history = "" }
            "⌫" -> expr = expr.dropLast(1)
            "=" -> {
                val result = Calculator.evaluate(expr)
                if (result == null) {
                    history = "Expressão inválida"
                } else {
                    history = "$expr = $result"
                    expr = result
                }
            }
            else -> if (expr.length < 60) expr += k
        }
    }

    Column(
        Modifier.fillMaxSize().padding(8.dp).focusRequester(focus).onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown || e.isCtrlPressed || e.isAltPressed) return@onKeyEvent false
            val c = e.utf16CodePoint.toChar()
            val k = when {
                e.key == Key.Enter || e.key == Key.NumPadEnter || c == '=' -> "="
                e.key == Key.Backspace -> "⌫"
                c.isDigit() || c in "()%+" -> c.toString()
                c == ',' || c == '.' -> ","
                c == '*' -> "×"
                c == '/' -> "÷"
                c == '-' -> "−"
                else -> return@onKeyEvent false
            }
            press(k)
            true
        }.focusable().clickable(interactionSource = null, indication = null) { focus.requestFocus() },
    ) {
        Text(history, Modifier.fillMaxWidth(), color = SilverDim, fontSize = 12.sp, textAlign = TextAlign.End, maxLines = 1)
        Text(expr.ifEmpty { "0" }, Modifier.fillMaxWidth(), fontSize = 28.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.End, maxLines = 1)
        keys.forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth()) {
                row.forEach { k ->
                    FilledTonalButton({ press(k) }, Modifier.weight(1f).fillMaxHeight().padding(2.dp), contentPadding = PaddingValues(0.dp)) {
                        Text(k, fontSize = 18.sp)
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Button({ press("=") }, Modifier.fillMaxSize().padding(2.dp)) { Text("=", fontSize = 20.sp) }
        }
    }
}
