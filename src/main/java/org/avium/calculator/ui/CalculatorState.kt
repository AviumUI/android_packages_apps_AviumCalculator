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

    private fun shouldResetOnFreshInput(): Boolean =
        uiState.isResultCommitted || uiState.errorKind != null

    fun onDigit(digit: String) {
        val current = if (shouldResetOnFreshInput()) "" else uiState.expression
        val segStart = current.indexOfLast { !(it.isDigit() || it == '.' || it == ',') } + 1
        val activeSegment = current.substring(segStart)
        if (activeSegment == "0" && !isInsideScientificExponent(current)) {
            if (digit == "0") return
            updateExpression(current.dropLast(1) + digit, committed = false)
            return
        }
        updateExpression(current + digit, committed = false)
    }

    fun onDecimal() {
        val current = if (shouldResetOnFreshInput()) "" else uiState.expression
        if (isInsideScientificExponent(current)) return
        val activeSegment = current.takeLastWhile { it.isDigit() || it == '.' || it == ',' }
        if (activeSegment.contains('.')) return

        val updated = when {
            current.isEmpty() -> "0."
            current.last().isDigit() -> "$current."
            current.last() in VALUE_END_CHARS -> "$current×0."
            else -> "${current}0."
        }
        updateExpression(updated, committed = false)
    }

    fun onOperator(op: String) {
        if (uiState.errorKind != null) {
            if (op == "−") {
                updateExpression("−", committed = false)
            } else {
                onAllClear()
            }
            return
        }

        val current = uiState.expression
        if (current.isEmpty()) {
            if (op == "−") {
                updateExpression("−", committed = false)
            }
            return
        }

        // Raising a committed negative result to a power should preserve the sign in base: (−5)^...
        if (uiState.isResultCommitted && op == "^" && current.startsWith("−")) {
            updateExpression("($current)^", committed = false)
            return
        }

        // Clean up dangling scientific notation exponent sign (e.g. "1E-" -> "1+")
        if (current.endsWith("E-") || current.endsWith("E+")) {
            val base = current.dropLast(2)
            updateExpression(if (base.isEmpty()) "" else base + op, committed = false)
            return
        }
        if (current.endsWith("E")) {
            val base = current.dropLast(1)
            updateExpression(if (base.isEmpty()) "" else base + op, committed = false)
            return
        }

        val last = current.last()
        val updated = when {
            // Allow negative sign after ( or × or ÷ or ^
            op == "−" && last in setOf('(', '×', '÷', '^') -> current + op
            // Replace trailing binary operator cleanly
            last in BINARY_OPERATORS -> {
                if (current.length >= 2 && last == '−' && current[current.length - 2] in BINARY_OPERATORS) {
                    // If previous two chars were operator + unary minus (e.g. "5×−"), replace both
                    current.dropLast(2) + op
                } else if (current.length >= 2 && last == '−' && current[current.length - 2] == '(') {
                    // Don't replace unary minus after '(' (e.g. "sin(−") with +, ×, ÷, ^
                    if (op == "−") current else current.dropLast(1)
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
        val current = if (shouldResetOnFreshInput()) "" else uiState.expression
        val openCount = current.count { it == '(' }
        val closeCount = current.count { it == ')' }
        val last = current.lastOrNull()
        val trailingDotAfterDigit = last == '.' && current.length >= 2 && current[current.length - 2].isDigit()

        val canClose = openCount > closeCount &&
            last != null &&
            (last.isDigit() || trailingDotAfterDigit || last in VALUE_END_CHARS)

        val updated = when {
            canClose -> "$current)"
            last == '.' -> current
            else -> "$current("
        }
        updateExpression(updated, committed = false)
    }

    fun onPercent() {
        if (uiState.errorKind != null) {
            onAllClear()
            return
        }
        val current = uiState.expression
        val last = current.lastOrNull() ?: return
        if (last.isDigit() || last in VALUE_END_CHARS) {
            updateExpression("$current%", committed = false)
        }
    }

    fun onFactorial() {
        if (uiState.errorKind != null) {
            onAllClear()
            return
        }
        val current = uiState.expression
        val last = current.lastOrNull() ?: return
        if (last.isDigit() || last in setOf(')', 'π', 'e', '²')) {
            updateExpression("$current!", committed = false)
        }
    }

    fun onSquare() {
        if (uiState.errorKind != null) {
            onAllClear()
            return
        }
        val current = uiState.expression
        val last = current.lastOrNull() ?: return
        if (uiState.isResultCommitted && current.startsWith("−")) {
            updateExpression("($current)^2", committed = false)
            return
        }
        if (last.isDigit() || last in VALUE_END_CHARS) {
            updateExpression("$current^2", committed = false)
        }
    }

    fun onConstant(symbol: String) {
        val current = if (shouldResetOnFreshInput()) "" else uiState.expression
        updateExpression(current + symbol, committed = false)
    }

    fun onFunction(token: String) {
        val current = if (shouldResetOnFreshInput()) "" else uiState.expression
        val startsWithDigit = token.firstOrNull()?.isDigit() == true
        val needsExplicitMul = startsWithDigit &&
            current.isNotEmpty() &&
            (current.last().isDigit() || current.last() == '.' || current.last() in VALUE_END_CHARS)
        val updated = if (needsExplicitMul) "$current×$token" else current + token
        updateExpression(updated, committed = false)
    }

    fun onBackspace() {
        if (uiState.isResultCommitted) {
            onAllClear()
            return
        }
        val current = uiState.expression
        if (current.isEmpty()) {
            if (uiState.errorKind != null) onAllClear()
            return
        }

        // Delete multi-character function tokens as a single atomic unit when not fused onto a literal
        val matchedPrefix = ATOMIC_TOKENS.firstOrNull { token ->
            if (!current.endsWith(token)) return@firstOrNull false
            val beforeIdx = current.length - token.length - 1
            if (beforeIdx < 0) return@firstOrNull true
            val before = current[beforeIdx]
            when (token) {
                "10^(" -> !before.isDigit() && before != '.'
                "e^(" -> !(before in 'a'..'z' || before in 'A'..'Z')
                "E-", "E+" -> before.isDigit()
                else -> true
            }
        }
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
                val unclosedParens = (expr.count { it == '(' } - expr.count { it == ')' }).coerceAtLeast(0)
                val displayExpr = if (unclosedParens > 0) expr + ")".repeat(unclosedParens) else expr
                val shouldRecord = displayExpr.replace(",", "") != formatted.replace(",", "")
                val newHistory = if (shouldRecord) {
                    val now = System.currentTimeMillis()
                    val nextId = maxOf(now, (uiState.history.firstOrNull()?.id ?: 0L) + 1L)
                    val entry = HistoryEntry(
                        id = nextId,
                        expression = displayExpr,
                        result = formatted,
                        timestampMillis = now,
                    )
                    val list = (listOf(entry) + uiState.history).take(HistoryStore.MAX_HISTORY_ITEMS)
                    store.saveHistory(list)
                    list
                } else {
                    uiState.history
                }
                uiState = uiState.copy(
                    expression = formatted,
                    previewResult = "",
                    lastExpression = if (shouldRecord) displayExpr else uiState.lastExpression,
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
        uiState = uiState.copy(
            angleMode = next,
            errorKind = null,
        )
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
        val updated = if (shouldResetOnFreshInput() || current.isEmpty()) {
            result
        } else {
            val last = current.last()
            val wrapped = if (result.startsWith("−") && last in BINARY_OPERATORS) "($result)" else result
            if (last in BINARY_OPERATORS || last == '(') {
                current + wrapped
            } else {
                "$current×$wrapped"
            }
        }
        updateExpression(updated, committed = false)
    }

    fun onClearHistory() {
        store.clearHistory()
        uiState = uiState.copy(history = emptyList())
    }

    fun restoreTransientState(
        expression: String,
        lastExpression: String,
        errorKindOrdinal: Int,
        isResultCommitted: Boolean,
        isInverseMode: Boolean,
        isScientificExpanded: Boolean,
    ) {
        val restoredError = MathErrorKind.entries.getOrNull(errorKindOrdinal)
        uiState = uiState.copy(
            expression = expression,
            lastExpression = lastExpression,
            errorKind = restoredError,
            isResultCommitted = isResultCommitted,
            isInverseMode = isInverseMode,
            isScientificExpanded = isScientificExpanded,
        )
        if (restoredError == null) {
            recomputePreview()
        } else {
            uiState = uiState.copy(previewResult = "")
        }
    }

    fun currentCopyableValue(): String? {
        return when {
            uiState.previewResult.isNotEmpty() -> uiState.previewResult
            uiState.expression.isNotEmpty() && uiState.errorKind == null -> uiState.expression
            else -> null
        }
    }

    private fun isInsideScientificExponent(expr: String): Boolean {
        if (expr.isEmpty()) return false
        var idx = expr.lastIndex
        while (idx >= 0 && expr[idx].isDigit()) idx--
        if (idx >= 0 && (expr[idx] == '+' || expr[idx] == '-' || expr[idx] == '−')) idx--
        return idx >= 0 && expr[idx] == 'E'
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
        private val VALUE_END_CHARS = setOf(')', 'π', 'e', '!', '%', '²')
        private val ATOMIC_TOKENS = listOf(
            "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
            "asin(", "acos(", "atan(",
            "sin(", "cos(", "tan(",
            "log(", "abs(", "10^(", "e^(",
            "ln(", "√(", "E-", "E+",
        )
    }
}
