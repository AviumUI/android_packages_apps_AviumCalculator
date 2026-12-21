/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.calculator.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.avium.calculator.engine.AngleMode
import org.avium.calculator.engine.EvalResult
import org.avium.calculator.engine.HistoryEntry
import org.avium.calculator.engine.HistoryStore
import org.avium.calculator.engine.MathEngine
import org.avium.calculator.engine.MathErrorKind
import org.avium.calculator.engine.ThemePreference

data class CalculatorUiState(
    val expression: String = "",
    val previewResult: String = "",
    val lastExpression: String = "",
    val errorKind: MathErrorKind? = null,
    val isResultCommitted: Boolean = false,
    val angleMode: AngleMode = AngleMode.DEG,
    val isInverseMode: Boolean = false,
    val isScientificExpanded: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val history: List<HistoryEntry> = emptyList(),
)

class CalculatorController(
    private val store: HistoryStore,
) {
    var uiState by mutableStateOf(
        CalculatorUiState(
            angleMode = store.loadAngleMode(),
            themePreference = store.loadThemePreference(),
            history = store.loadHistory(),
        ),
    )
        private set

    fun onDigit(digit: String) {
        val current = if (uiState.isResultCommitted) "" else uiState.expression
        val updated = current + digit
        updateExpression(updated, committed = false)
    }

    fun onDecimal() {
        val current = if (uiState.isResultCommitted) "" else uiState.expression
        val activeSegment = current.takeLastWhile { it.isDigit() || it == '.' || it == ',' }
        if (activeSegment.contains('.')) return

        val updated = when {
            current.isEmpty() -> "0."
            current.last().isDigit() -> "$current."
            current.last() in setOf(')', 'π', 'e', '!', '%') -> "$current×0."
            else -> "${current}0."
        }
        updateExpression(updated, committed = false)
    }

    fun onOperator(op: String) {
        val current = uiState.expression
        if (current.isEmpty()) {
            if (op == "−") {
                updateExpression("−", committed = false)
            }
            return
        }

        val last = current.last()
        val updated = when {
            // Allow negative sign after ( or × or ÷ or ^
            op == "−" && last in setOf('(', '×', '÷', '^') -> current + op
            // Replace trailing binary operator cleanly
            last in BINARY_OPERATORS -> {
                // If previous two chars were operator + unary minus (e.g. "5×−"), replace both
                if (current.length >= 2 && last == '−' && current[current.length - 2] in BINARY_OPERATORS) {
                    current.dropLast(2) + op
                } else if (current.length == 1 && last == '−') {
                    // Don't replace lone leading minus with +, ×, ÷, ^
                    if (op == "−") current else ""
                } else {
                    current.dropLast(1) + op
                }
            }
            last == '(' -> current
            else -> current + op
        }
        updateExpression(updated, committed = false)
    }

    fun onParenthesis() {
        val current = if (uiState.isResultCommitted) "" else uiState.expression
        val openCount = current.count { it == '(' }
        val closeCount = current.count { it == ')' }
        val last = current.lastOrNull()

        val canClose = openCount > closeCount &&
            last != null &&
            (last.isDigit() || last in setOf(')', 'π', 'e', '!', '%', '²'))

        val updated = if (canClose) "$current)" else "$current("
        updateExpression(updated, committed = false)
    }

    fun onPercent() {
        val current = uiState.expression
        val last = current.lastOrNull() ?: return
        if (last.isDigit() || last in setOf(')', 'π', 'e', '!', '%', '²')) {
            updateExpression("$current%", committed = false)
        }
    }

    fun onFactorial() {
        val current = uiState.expression
        val last = current.lastOrNull() ?: return
        if (last.isDigit() || last in setOf(')', 'π', 'e', '²')) {
            updateExpression("$current!", committed = false)
        }
    }

    fun onSquare() {
        val current = uiState.expression
        val last = current.lastOrNull() ?: return
        if (last.isDigit() || last in setOf(')', 'π', 'e', '!', '%', '²')) {
            updateExpression("$current^2", committed = false)
        }
    }

    fun onConstant(symbol: String) {
        val current = if (uiState.isResultCommitted) "" else uiState.expression
        updateExpression(current + symbol, committed = false)
    }

    fun onFunction(token: String) {
        val current = if (uiState.isResultCommitted) "" else uiState.expression
        updateExpression(current + token, committed = false)
    }

    fun onBackspace() {
        if (uiState.isResultCommitted) {
            onAllClear()
            return
        }
        val current = uiState.expression
        if (current.isEmpty()) return

        // Delete multi-character function tokens as a single atomic unit
        val matchedPrefix = ATOMIC_TOKENS.firstOrNull { current.endsWith(it) }
        val updated = if (matchedPrefix != null) {
            current.dropLast(matchedPrefix.length)
        } else {
            current.dropLast(1)
        }
        updateExpression(updated, committed = false)
    }

    fun onAllClear() {
        uiState = uiState.copy(
            expression = "",
            previewResult = "",
            lastExpression = "",
            errorKind = null,
            isResultCommitted = false,
        )
    }

    fun onEquals() {
        val expr = uiState.expression.trim()
        if (expr.isEmpty()) return

        when (val res = MathEngine.evaluate(expr, uiState.angleMode)) {
            is EvalResult.Success -> {
                val formatted = res.formatted
                val shouldRecord = expr != formatted
                val newHistory = if (shouldRecord) {
                    val now = System.currentTimeMillis()
                    val nextId = maxOf(now, (uiState.history.firstOrNull()?.id ?: 0L) + 1L)
                    val entry = HistoryEntry(
                        id = nextId,
                        expression = expr,
                        result = formatted,
                        timestampMillis = now,
                    )
                    val list = listOf(entry) + uiState.history
                    store.saveHistory(list)
                    list
                } else {
                    uiState.history
                }
                uiState = uiState.copy(
                    expression = formatted,
                    previewResult = "",
                    lastExpression = if (shouldRecord) expr else uiState.lastExpression,
                    errorKind = null,
                    isResultCommitted = true,
                    history = newHistory,
                )
            }
            is EvalResult.Error -> {
                uiState = uiState.copy(
                    errorKind = res.kind,
                    previewResult = "",
                    isResultCommitted = false,
                )
            }
            EvalResult.Empty -> Unit
        }
    }

    fun onToggleAngleMode() {
        val next = if (uiState.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
        store.saveAngleMode(next)
        uiState = uiState.copy(angleMode = next)
        recomputePreview()
    }

    fun onToggleInverse() {
        uiState = uiState.copy(isInverseMode = !uiState.isInverseMode)
    }

    fun onToggleScientificExpanded() {
        uiState = uiState.copy(isScientificExpanded = !uiState.isScientificExpanded)
    }

    fun onCycleTheme() {
        val next = uiState.themePreference.next()
        store.saveThemePreference(next)
        uiState = uiState.copy(themePreference = next)
    }

    fun onSelectHistoryExpression(expression: String) {
        updateExpression(expression, committed = false)
    }

    fun onInsertHistoryResult(result: String) {
        val current = uiState.expression
        val updated = if (uiState.isResultCommitted || current.isEmpty()) {
            result
        } else {
            val last = current.last()
            if (last in BINARY_OPERATORS || last == '(') {
                current + result
            } else {
                "$current×$result"
            }
        }
        updateExpression(updated, committed = false)
    }

    fun onClearHistory() {
        store.clearHistory()
        uiState = uiState.copy(history = emptyList())
    }

    fun currentCopyableValue(): String? {
        return when {
            uiState.previewResult.isNotEmpty() -> uiState.previewResult
            uiState.expression.isNotEmpty() && uiState.errorKind == null -> uiState.expression
            else -> null
        }
    }

    private fun updateExpression(updated: String, committed: Boolean) {
        uiState = uiState.copy(
            expression = updated,
            lastExpression = if (!committed) "" else uiState.lastExpression,
            errorKind = null,
            isResultCommitted = committed,
        )
        recomputePreview()
    }

    private fun recomputePreview() {
        if (uiState.isResultCommitted || uiState.expression.isEmpty()) {
            uiState = uiState.copy(previewResult = "")
            return
        }
        val preview = when (val res = MathEngine.evaluatePreview(uiState.expression, uiState.angleMode)) {
            is EvalResult.Success -> if (res.formatted != uiState.expression) res.formatted else ""
            else -> ""
        }
        uiState = uiState.copy(previewResult = preview)
    }

    companion object {
        private val BINARY_OPERATORS = setOf('+', '−', '-', '×', '*', '÷', '/', '^')
        private val ATOMIC_TOKENS = listOf(
            "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
            "asin(", "acos(", "atan(",
            "sin(", "cos(", "tan(",
            "log(", "abs(", "10^(", "e^(",
            "ln(", "√(",
        )
    }
}
