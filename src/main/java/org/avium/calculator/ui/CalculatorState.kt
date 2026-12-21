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
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class CalculatorUiState(
    val expression: String = "",
    val cursorStart: Int = 0,
    val cursorEnd: Int = 0,
    val previewResult: String = "",
    val lastExpression: String = "",
    val lastAnswer: String = "",
    val memoryValue: BigDecimal? = null,
    val errorKind: MathErrorKind? = null,
    val isResultCommitted: Boolean = false,
    val angleMode: AngleMode = AngleMode.DEG,
    val isInverseMode: Boolean = false,
    val isScientificExpanded: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val history: List<HistoryEntry> = emptyList(),
) {
    val hasMemory: Boolean get() = memoryValue != null
}

class CalculatorController(
    private val store: HistoryStore,
) {
    var uiState by mutableStateOf(
        run {
            val initialHistory = store.loadHistory()
            val savedAnswer = store.loadLastAnswer().ifEmpty {
                initialHistory.firstOrNull()?.result?.let(MathEngine::stripFormattingCommas).orEmpty()
            }
            val savedMemory = store.loadMemoryValue()?.let(::parseMemoryBigDecimal)
            CalculatorUiState(
                lastAnswer = savedAnswer,
                memoryValue = savedMemory,
                angleMode = store.loadAngleMode(),
                themePreference = store.loadThemePreference(),
                history = initialHistory,
            )
        },
    )
        private set

    private var lastRepeatOp: String? = null
    private var lastRepeatOperand: String? = null

    private fun shouldResetOnFreshInput(): Boolean =
        uiState.isResultCommitted || uiState.errorKind != null

    private fun currentSelectionBounds(): Pair<Int, Int> {
        val len = uiState.expression.length
        val s = uiState.cursorStart.coerceIn(0, len)
        val e = uiState.cursorEnd.coerceIn(0, len)
        return minOf(s, e) to maxOf(s, e)
    }

    private fun isCursorAtEnd(): Boolean {
        val len = uiState.expression.length
        return uiState.cursorStart == len && uiState.cursorEnd == len
    }

    fun onSelectionChange(start: Int, end: Int) {
        val len = uiState.expression.length
        val clampedStart = start.coerceIn(0, len)
        val clampedEnd = end.coerceIn(0, len)
        if (clampedStart == uiState.cursorStart && clampedEnd == uiState.cursorEnd) return
        val movingIntoCommitted = uiState.isResultCommitted && (clampedStart != len || clampedEnd != len)
        uiState = uiState.copy(
            cursorStart = clampedStart,
            cursorEnd = clampedEnd,
            isResultCommitted = if (movingIntoCommitted) false else uiState.isResultCommitted,
        )
        if (movingIntoCommitted) {
            clearRepeatOperation()
        }
    }

    /**
     * Handles updates coming from BasicTextField (cursor tap/drag, selection, hardware keyboard,
     * or native text-field Cut/Paste context menu).
     */
    fun onDirectTextChange(newText: String, newStart: Int, newEnd: Int) {
        if (newText == uiState.expression) {
            onSelectionChange(newStart, newEnd)
            return
        }
        val stripped = MathEngine.stripFormattingCommas(newText)
        if (stripped.isEmpty()) {
            onAllClear()
            return
        }
        val isLikelyPaste = stripped.length > uiState.expression.length + 1
        val sanitized = if (isLikelyPaste) {
            sanitizeForPaste(stripped) ?: return
        } else {
            val cleaned = sanitizeExpressionInput(stripped) ?: return
            if (!cleaned.all { it in ALLOWED_EXPR_CHARS }) return
            cleaned
        }
        val rawCursor = newEnd.coerceIn(0, newText.length)
        val prefixRaw = newText.substring(0, rawCursor)
        val prefixClean = sanitizeExpressionInput(MathEngine.stripFormattingCommas(prefixRaw)).orEmpty()
        val cursor = prefixClean.length.coerceIn(0, sanitized.length)
        clearRepeatOperation()
        updateExpression(sanitized, cursor = cursor, committed = false)
    }

    fun onDigit(digit: String) {
        if (shouldResetOnFreshInput() && isCursorAtEnd()) {
            clearRepeatOperation()
            updateExpression(digit, cursor = digit.length, committed = false)
            return
        }
        clearRepeatOperation()
        val expr = if (uiState.errorKind != null) "" else uiState.expression
        val (selStart, selEnd) = if (uiState.errorKind != null) 0 to 0 else currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)

        // Cap manual scientific exponent length to 4 digits to avoid absurd literals
        if (isInsideScientificExponent(before) && countTrailingExponentDigits(before) >= 4) {
            return
        }

        val segStart = before.indexOfLast { !(it.isDigit() || it == '.') } + 1
        val activeBefore = before.substring(segStart)
        if (activeBefore == "0" && !isInsideScientificExponent(before)) {
            if (digit == "0") {
                if (after.isEmpty() || !after[0].isDigit()) return
            } else {
                val updated = before.dropLast(1) + digit + after
                updateExpression(updated, cursor = before.length - 1 + digit.length, committed = false)
                return
            }
        }
        updateExpression(before + digit + after, cursor = before.length + digit.length, committed = false)
    }

    fun onDecimal() {
        if (shouldResetOnFreshInput() && isCursorAtEnd()) {
            clearRepeatOperation()
            updateExpression("0.", cursor = 2, committed = false)
            return
        }
        clearRepeatOperation()
        val expr = if (uiState.errorKind != null) "" else uiState.expression
        val (selStart, selEnd) = if (uiState.errorKind != null) 0 to 0 else currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)

        if (isInsideScientificExponent(before) || before.endsWith("E")) return

        val beforeSeg = before.takeLastWhile { it.isDigit() || it == '.' }
        val afterSeg = after.takeWhile { it.isDigit() || it == '.' }
        if (beforeSeg.contains('.') || afterSeg.contains('.')) return

        val ins = when {
            before.isEmpty() -> "0."
            before.last().isDigit() -> "."
            before.last() in VALUE_END_CHARS -> "×0."
            else -> "0."
        }
        updateExpression(before + ins + after, cursor = before.length + ins.length, committed = false)
    }

    fun onOperator(op: String) {
        clearRepeatOperation()
        if (uiState.errorKind != null) {
            if (op == "−") {
                updateExpression("−", cursor = 1, committed = false)
            } else {
                onAllClear()
            }
            return
        }

        val expr = uiState.expression
        if (expr.isEmpty()) {
            if (op == "−") {
                updateExpression("−", cursor = 1, committed = false)
            }
            return
        }

        val (selStart, selEnd) = currentSelectionBounds()

        // Raising a committed negative result to a power preserves the sign in base: (−5)^...
        if (uiState.isResultCommitted && selStart == expr.length && selEnd == expr.length &&
            op == "^" && expr.startsWith("−")
        ) {
            val updated = "($expr)^"
            updateExpression(updated, cursor = updated.length, committed = false)
            return
        }

        var before = expr.substring(0, selStart)
        var after = expr.substring(selEnd)

        if (before.isEmpty()) {
            if (op == "−" && !after.startsWith("−")) {
                updateExpression("−$after", cursor = 1, committed = false)
            }
            return
        }

        // Allow exponent sign '+' / '-' right after 'E', or clean up dangling 'E' on other operators
        if (before.endsWith("E-") || before.endsWith("E+") || before.endsWith("E−")) {
            if (op == "−" || op == "+") {
                val sign = if (op == "−") "-" else "+"
                val updated = before.dropLast(1) + sign + after
                updateExpression(updated, cursor = before.length, committed = false)
                return
            }
            val base = before.dropLast(2)
            val updated = if (base.isEmpty()) after else base + op + after
            val newCursor = if (base.isEmpty()) 0 else base.length + op.length
            updateExpression(updated, cursor = newCursor, committed = false)
            return
        }
        if (before.endsWith("E")) {
            if (op == "−" || op == "+") {
                val sign = if (op == "−") "-" else "+"
                val updated = before + sign + after
                updateExpression(updated, cursor = before.length + 1, committed = false)
                return
            }
            val base = before.dropLast(1)
            val updated = if (base.isEmpty()) after else base + op + after
            val newCursor = if (base.isEmpty()) 0 else base.length + op.length
            updateExpression(updated, cursor = newCursor, committed = false)
            return
        }

        // Avoid creating double operators when inserting right before an existing binary operator
        if (after.isNotEmpty() && after[0] in BINARY_OPERATORS) {
            val keepingUnaryMinus = op == "−" && before.last() in setOf('(', '×', '÷', '^') && after[0] != '−'
            if (!keepingUnaryMinus) {
                after = after.drop(1)
            }
        }

        val last = before.last()
        val newBefore = when {
            // Allow negative sign after ( or × or ÷ or ^
            op == "−" && last in setOf('(', '×', '÷', '^') -> before + op
            // Replace trailing binary operator cleanly
            last in BINARY_OPERATORS -> {
                if (before.length >= 2 && last == '−' && before[before.length - 2] in BINARY_OPERATORS) {
                    // Previous two chars were operator + unary minus (e.g. "5×−"), replace both
                    before.dropLast(2) + op
                } else if (before.length >= 2 && last == '−' && before[before.length - 2] == '(') {
                    // Don't replace unary minus after '(' (e.g. "sin(−") with +, ×, ÷, ^
                    if (op == "−") before else before.dropLast(1)
                } else if (before.length == 1 && last == '−') {
                    // Don't replace lone leading minus with +, ×, ÷, ^
                    if (op == "−") before else ""
                } else {
                    before.dropLast(1) + op
                }
            }
            last == '(' -> before
            else -> before + op
        }
        updateExpression(newBefore + after, cursor = newBefore.length, committed = false)
    }

    fun onParenthesis() {
        if (shouldResetOnFreshInput() && isCursorAtEnd()) {
            clearRepeatOperation()
            updateExpression("(", cursor = 1, committed = false)
            return
        }
        clearRepeatOperation()
        val expr = if (uiState.errorKind != null) "" else uiState.expression
        val (selStart, selEnd) = if (uiState.errorKind != null) 0 to 0 else currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)

        val openCount = before.count { it == '(' }
        val closeCount = before.count { it == ')' }
        val last = before.lastOrNull()
        val trailingDotAfterDigit = last == '.' && before.length >= 2 && before[before.length - 2].isDigit()

        val canClose = openCount > closeCount &&
            last != null &&
            (last.isDigit() || trailingDotAfterDigit || last in VALUE_END_CHARS)

        val ins = when {
            canClose -> ")"
            last == '.' -> return
            else -> "("
        }
        updateExpression(before + ins + after, cursor = before.length + ins.length, committed = false)
    }

    fun onPercent() {
        clearRepeatOperation()
        if (uiState.errorKind != null) {
            onAllClear()
            return
        }
        val expr = uiState.expression
        val (selStart, selEnd) = currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)
        val last = before.lastOrNull() ?: return
        if (last.isDigit() || last in VALUE_END_CHARS) {
            updateExpression("$before%$after", cursor = before.length + 1, committed = false)
        }
    }

    fun onFactorial() {
        clearRepeatOperation()
        if (uiState.errorKind != null) {
            onAllClear()
            return
        }
        val expr = uiState.expression
        val (selStart, selEnd) = currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)
        val last = before.lastOrNull() ?: return
        if (last.isDigit() || last in setOf(')', 'π', 'e', '²')) {
            updateExpression("$before!$after", cursor = before.length + 1, committed = false)
        }
    }

    fun onSquare() {
        clearRepeatOperation()
        if (uiState.errorKind != null) {
            onAllClear()
            return
        }
        val expr = uiState.expression
        val (selStart, selEnd) = currentSelectionBounds()
        if (uiState.isResultCommitted && selStart == expr.length && selEnd == expr.length &&
            expr.startsWith("−")
        ) {
            val updated = "($expr)^2"
            updateExpression(updated, cursor = updated.length, committed = false)
            return
        }
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)
        val last = before.lastOrNull() ?: return
        if (last.isDigit() || last in VALUE_END_CHARS) {
            updateExpression("$before^2$after", cursor = before.length + 2, committed = false)
        }
    }

    fun onConstant(symbol: String) {
        if (shouldResetOnFreshInput() && isCursorAtEnd()) {
            clearRepeatOperation()
            updateExpression(symbol, cursor = symbol.length, committed = false)
            return
        }
        clearRepeatOperation()
        val expr = if (uiState.errorKind != null) "" else uiState.expression
        val (selStart, selEnd) = if (uiState.errorKind != null) 0 to 0 else currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)
        updateExpression(before + symbol + after, cursor = before.length + symbol.length, committed = false)
    }

    fun onFunction(token: String) {
        if (shouldResetOnFreshInput() && isCursorAtEnd()) {
            clearRepeatOperation()
            updateExpression(token, cursor = token.length, committed = false)
            return
        }
        clearRepeatOperation()
        val expr = if (uiState.errorKind != null) "" else uiState.expression
        val (selStart, selEnd) = if (uiState.errorKind != null) 0 to 0 else currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)

        val startsWithDigit = token.firstOrNull()?.isDigit() == true
        val needsExplicitMul = startsWithDigit &&
            before.isNotEmpty() &&
            (before.last().isDigit() || before.last() == '.' || before.last() in VALUE_END_CHARS)
        val ins = if (needsExplicitMul) "×$token" else token
        updateExpression(before + ins + after, cursor = before.length + ins.length, committed = false)
    }

    fun onInsertCbrt() {
        onFunction("∛(")
    }

    fun onInsertSciExp() {
        clearRepeatOperation()
        if (uiState.errorKind != null) return
        val expr = uiState.expression
        if (expr.isEmpty()) return
        val (selStart, selEnd) = currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)
        if (before.isEmpty() || !before.last().isDigit()) return
        if (isInsideScientificExponent(before) || before.endsWith("E")) return
        updateExpression(before + "E" + after, cursor = before.length + 1, committed = false)
    }

    fun onInsertAns() {
        val ans = uiState.lastAnswer
        if (ans.isEmpty()) return
        insertNumericValue(ans)
    }

    fun onReciprocal() {
        clearRepeatOperation()
        if (uiState.errorKind != null) {
            updateExpression("1÷(", cursor = 3, committed = false)
            return
        }
        val expr = uiState.expression
        if (expr.isEmpty()) {
            updateExpression("1÷(", cursor = 3, committed = false)
            return
        }
        if (uiState.isResultCommitted && isCursorAtEnd()) {
            val wrapped = "1÷($expr)"
            updateExpression(wrapped, cursor = wrapped.length, committed = false)
            return
        }
        val (selStart, selEnd) = currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)
        if (selStart != selEnd) {
            val selected = expr.substring(selStart, selEnd)
            val ins = "1÷($selected)"
            updateExpression(before + ins + after, cursor = before.length + ins.length, committed = false)
            return
        }
        val last = before.lastOrNull()
        when {
            last == null || last in BINARY_OPERATORS || last == '(' -> {
                val ins = "1÷("
                updateExpression(before + ins + after, cursor = before.length + ins.length, committed = false)
            }
            last.isDigit() || last == '.' -> {
                var termStart = before.length
                while (termStart > 0) {
                    val c = before[termStart - 1]
                    if (c.isDigit() || c == '.') {
                        termStart--
                    } else if ((c == '+' || c == '-' || c == '−') && termStart >= 2 && before[termStart - 2] == 'E') {
                        termStart -= 2
                    } else if (c == 'E' && termStart >= 2 && (before[termStart - 2].isDigit() || before[termStart - 2] == '.')) {
                        termStart--
                    } else {
                        break
                    }
                }
                val term = before.substring(termStart)
                val prefix = before.substring(0, termStart)
                val ins = "1÷($term)"
                updateExpression(prefix + ins + after, cursor = prefix.length + ins.length, committed = false)
            }
            else -> {
                val ins = "×1÷("
                updateExpression(before + ins + after, cursor = before.length + ins.length, committed = false)
            }
        }
    }

    fun onMemoryClear() {
        store.saveMemoryValue(null)
        uiState = uiState.copy(memoryValue = null)
    }

    fun onMemoryRecall() {
        val mem = uiState.memoryValue ?: return
        val raw = MathEngine.stripFormattingCommas(MathEngine.formatResult(mem))
        insertNumericValue(raw)
    }

    fun onMemoryAdd(): Boolean = adjustMemory(subtract = false)

    fun onMemorySubtract(): Boolean = adjustMemory(subtract = true)

    private fun adjustMemory(subtract: Boolean): Boolean {
        val current = currentEvaluatedBigDecimal() ?: return false
        val base = uiState.memoryValue ?: BigDecimal.ZERO
        val combined = if (subtract) {
            base.subtract(current, MEMORY_MC)
        } else {
            base.add(current, MEMORY_MC)
        }
        if (!MathEngine.isWithinBounds(combined)) {
            uiState = uiState.copy(errorKind = MathErrorKind.OVERFLOW, previewResult = "")
            return false
        }
        val normalized = if (combined.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO
        } else {
            combined.stripTrailingZeros()
        }
        store.saveMemoryValue(normalized.toString())
        uiState = uiState.copy(memoryValue = normalized)
        return true
    }

    private fun currentEvaluatedBigDecimal(): BigDecimal? {
        if (uiState.errorKind != null || uiState.expression.isBlank()) return null
        return when (val direct = MathEngine.evaluate(uiState.expression, uiState.angleMode)) {
            is EvalResult.Success -> direct.value
            else -> when (val prev = MathEngine.evaluatePreview(uiState.expression, uiState.angleMode)) {
                is EvalResult.Success -> prev.value
                else -> null
            }
        }
    }

    fun currentNumericStringForConverter(): String {
        if (uiState.errorKind == null) {
            if (uiState.previewResult.isNotEmpty()) {
                val cleaned = MathEngine.stripFormattingCommas(uiState.previewResult).replace('−', '-')
                if (cleaned.isNotEmpty()) return cleaned
            }
            if (uiState.expression.isNotBlank()) {
                val eval = MathEngine.evaluate(uiState.expression, uiState.angleMode)
                if (eval is EvalResult.Success) {
                    val cleaned = MathEngine.stripFormattingCommas(eval.formatted).replace('−', '-')
                    if (cleaned.isNotEmpty()) return cleaned
                }
            }
        }
        return "1"
    }

    fun onInsertConverterResult(result: String) {
        val raw = MathEngine.stripFormattingCommas(result)
        if (raw.isEmpty()) return
        insertNumericValue(raw)
    }

    /**
     * Toggles the unary minus sign on the current number term at the cursor position.
     */
    fun onToggleSign() {
        clearRepeatOperation()
        if (uiState.errorKind != null) {
            updateExpression("−", cursor = 1, committed = false)
            return
        }
        val expr = uiState.expression
        if (expr.isEmpty()) {
            updateExpression("−", cursor = 1, committed = false)
            return
        }
        if (expr == "−") {
            updateExpression("", cursor = 0, committed = false)
            return
        }

        if (uiState.isResultCommitted && isCursorAtEnd()) {
            if (expr == "0") return
            val updated = if (expr.startsWith("−")) expr.drop(1) else "−$expr"
            updateExpression(updated, cursor = updated.length, committed = false)
            return
        }

        val (selStart, selEnd) = currentSelectionBounds()
        val pos = selEnd

        // Case 0: Cursor immediately after a wrapped negative literal such as "(−123)"
        if (pos >= 4 && expr[pos - 1] == ')') {
            var scan = pos - 2
            while (scan >= 0 && (expr[scan].isDigit() || expr[scan] == '.' || expr[scan] == 'E' ||
                    ((expr[scan] == '+' || expr[scan] == '-' || expr[scan] == '−') && scan > 0 && expr[scan - 1] == 'E'))
            ) {
                scan--
            }
            if (scan >= 1 && scan < pos - 2 && expr[scan] == '−' && expr[scan - 1] == '(') {
                val innerNum = expr.substring(scan + 1, pos - 1)
                val updated = expr.substring(0, scan - 1) + innerNum + expr.substring(pos)
                val newCursor = (scan - 1 + innerNum.length).coerceIn(0, updated.length)
                updateExpression(updated, cursor = newCursor, committed = false)
                return
            }
        }

        // Locate the start of the numeric literal containing or immediately preceding pos
        var termStart = pos
        while (termStart > 0) {
            val c = expr[termStart - 1]
            if (c.isDigit() || c == '.') {
                termStart--
            } else if ((c == '+' || c == '-' || c == '−') && termStart >= 2 && expr[termStart - 2] == 'E') {
                termStart -= 2
            } else if (c == 'E' && termStart >= 2 && (expr[termStart - 2].isDigit() || expr[termStart - 2] == '.')) {
                termStart--
            } else {
                break
            }
        }
        var termEnd = pos
        while (termEnd < expr.length) {
            val c = expr[termEnd]
            if (c.isDigit() || c == '.') {
                termEnd++
            } else if (c == 'E' && termEnd > termStart) {
                termEnd++
                if (termEnd < expr.length && (expr[termEnd] == '+' || expr[termEnd] == '-' || expr[termEnd] == '−')) {
                    termEnd++
                }
            } else {
                break
            }
        }

        // Case 1: Check if term is wrapped as (−term)
        if (termStart >= 2 && expr[termStart - 1] == '−' && expr[termStart - 2] == '(' &&
            termEnd < expr.length && expr[termEnd] == ')'
        ) {
            val updated = expr.substring(0, termStart - 2) +
                expr.substring(termStart, termEnd) +
                expr.substring(termEnd + 1)
            val newCursor = (pos - 2).coerceIn(0, updated.length)
            updateExpression(updated, cursor = newCursor, committed = false)
            return
        }

        // Case 2: Check if preceded directly by a unary minus
        val hasUnaryMinus = termStart >= 1 && (expr[termStart - 1] == '−' || expr[termStart - 1] == '-') &&
            (termStart == 1 || expr[termStart - 2] in setOf('(', '+', '−', '-', '×', '÷', '^'))

        if (hasUnaryMinus) {
            val updated = expr.substring(0, termStart - 1) + expr.substring(termStart)
            val newCursor = (pos - 1).coerceIn(0, updated.length)
            updateExpression(updated, cursor = newCursor, committed = false)
            return
        }

        // Case 3: Insert unary minus before termStart (or at cursor if no number precedes cursor)
        val insertAt = if (termStart == pos && selStart != selEnd) selStart else termStart
        val updated = expr.substring(0, insertAt) + "−" + expr.substring(insertAt)
        val newCursor = (pos + 1).coerceIn(0, updated.length)
        updateExpression(updated, cursor = newCursor, committed = false)
    }

    /**
     * Deletes the selected range or the character/atomic token immediately before the cursor.
     * When a result was just committed via '=', transitions cleanly into editing mode and deletes
     * the last character instead of wiping everything (AC / long-press Backspace handles full clear).
     */
    fun onBackspace() {
        clearRepeatOperation()
        val expr = uiState.expression
        if (expr.isEmpty()) {
            if (uiState.errorKind != null) onAllClear()
            return
        }

        val (selStart, selEnd) = currentSelectionBounds()
        if (selStart != selEnd) {
            val updated = expr.substring(0, selStart) + expr.substring(selEnd)
            updateExpression(updated, cursor = selStart, committed = false)
            return
        }

        if (selStart == 0) {
            if (uiState.errorKind != null || uiState.isResultCommitted) {
                updateExpression(expr, cursor = 0, committed = false)
            }
            return
        }

        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)

        // Delete multi-character function tokens as a single atomic unit when not fused onto a literal
        val matchedPrefix = ATOMIC_TOKENS.firstOrNull { token ->
            if (!before.endsWith(token)) return@firstOrNull false
            val beforeIdx = before.length - token.length - 1
            if (beforeIdx < 0) return@firstOrNull true
            val prevChar = before[beforeIdx]
            when (token) {
                "10^(" -> !prevChar.isDigit() && prevChar != '.'
                "e^(" -> !(prevChar in 'a'..'z' || prevChar in 'A'..'Z')
                else -> true
            }
        }
        val newBefore = if (matchedPrefix != null) {
            before.dropLast(matchedPrefix.length)
        } else {
            before.dropLast(1)
        }
        updateExpression(newBefore + after, cursor = newBefore.length, committed = false)
    }

    fun onAllClear() {
        clearRepeatOperation()
        uiState = uiState.copy(
            expression = "",
            cursorStart = 0,
            cursorEnd = 0,
            previewResult = "",
            lastExpression = "",
            errorKind = null,
            isResultCommitted = false,
        )
    }

    fun onEquals() {
        val rawCurrent = uiState.expression.trim()
        if (rawCurrent.isEmpty()) return

        val exprToEval: String
        val repeatOp: String?
        val repeatOperand: String?

        if (uiState.isResultCommitted && lastRepeatOp != null && lastRepeatOperand != null) {
            val op = lastRepeatOp!!
            val operand = lastRepeatOperand!!
            exprToEval = if (op == "^" && rawCurrent.startsWith("−")) {
                "($rawCurrent)^$operand"
            } else {
                "$rawCurrent$op$operand"
            }
            repeatOp = op
            repeatOperand = operand
        } else {
            exprToEval = rawCurrent
            val extracted = extractTrailingBinaryOperation(rawCurrent)
            repeatOp = extracted?.first
            repeatOperand = extracted?.second
        }

        when (val res = MathEngine.evaluate(exprToEval, uiState.angleMode)) {
            is EvalResult.Success -> {
                val formattedDisplayResult = res.formatted
                val rawResult = MathEngine.stripFormattingCommas(formattedDisplayResult)
                val unclosedParens = (exprToEval.count { it == '(' } - exprToEval.count { it == ')' }).coerceAtLeast(0)
                val balancedRawExpr = if (unclosedParens > 0) exprToEval + ")".repeat(unclosedParens) else exprToEval
                val displayExpr = MathEngine.formatExpressionForDisplay(balancedRawExpr).text
                val shouldRecord = balancedRawExpr != rawResult

                val newHistory = if (shouldRecord) {
                    val now = System.currentTimeMillis()
                    val nextId = maxOf(now, (uiState.history.firstOrNull()?.id ?: 0L) + 1L)
                    val entry = HistoryEntry(
                        id = nextId,
                        expression = displayExpr,
                        result = formattedDisplayResult,
                        timestampMillis = now,
                    )
                    val list = (listOf(entry) + uiState.history).take(HistoryStore.MAX_HISTORY_ITEMS)
                    store.saveHistory(list)
                    list
                } else {
                    uiState.history
                }

                lastRepeatOp = repeatOp
                lastRepeatOperand = repeatOperand
                store.saveLastAnswer(rawResult)

                uiState = uiState.copy(
                    expression = rawResult,
                    cursorStart = rawResult.length,
                    cursorEnd = rawResult.length,
                    previewResult = "",
                    lastExpression = if (shouldRecord) displayExpr else uiState.lastExpression,
                    lastAnswer = rawResult,
                    errorKind = null,
                    isResultCommitted = true,
                    history = newHistory,
                )
            }
            is EvalResult.Error -> {
                clearRepeatOperation()
                uiState = uiState.copy(
                    errorKind = res.kind,
                    previewResult = "",
                    isResultCommitted = false,
                )
            }
            EvalResult.Empty -> Unit
        }
    }

    /**
     * Sanitizes and inserts clipboard text at the current cursor position.
     * Strips thousands commas, spaces, and common currency symbols; normalizes full-width and ASCII operators.
     * Returns true if valid math content was pasted, false otherwise.
     */
    fun onPaste(rawClipboardText: String): Boolean {
        val cleaned = sanitizeForPaste(rawClipboardText) ?: return false
        clearRepeatOperation()

        if (shouldResetOnFreshInput() && isCursorAtEnd()) {
            updateExpression(cleaned, cursor = cleaned.length, committed = false)
            return true
        }

        val expr = if (uiState.errorKind != null) "" else uiState.expression
        val (selStart, selEnd) = if (uiState.errorKind != null) 0 to 0 else currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)

        val toInsert = if (before.isEmpty()) {
            cleaned
        } else {
            val prev = before.last()
            val wrapped = if (cleaned.startsWith("−") && prev in BINARY_OPERATORS) "($cleaned)" else cleaned
            val needsMul = (prev in VALUE_END_CHARS || isAtEndOfScientificLiteral(before)) &&
                (wrapped.first().isDigit() || wrapped.first() == '.' || wrapped.first() == '(')
            if (needsMul) "×$wrapped" else wrapped
        }
        updateExpression(before + toInsert + after, cursor = before.length + toInsert.length, committed = false)
        return true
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

    fun onCycleTheme(): ThemePreference {
        val next = uiState.themePreference.next()
        store.saveThemePreference(next)
        uiState = uiState.copy(themePreference = next)
        return next
    }

    fun onSelectHistoryExpression(expression: String) {
        clearRepeatOperation()
        val raw = MathEngine.stripFormattingCommas(expression)
        updateExpression(raw, cursor = raw.length, committed = false)
    }

    fun onInsertHistoryResult(result: String) {
        val rawResult = MathEngine.stripFormattingCommas(result)
        if (rawResult.isEmpty()) return
        insertNumericValue(rawResult)
    }

    private fun insertNumericValue(rawValue: String) {
        clearRepeatOperation()
        val normalized = MathEngine.stripFormattingCommas(rawValue)
        if (normalized.isEmpty()) return
        if (shouldResetOnFreshInput() && isCursorAtEnd()) {
            updateExpression(normalized, cursor = normalized.length, committed = false)
            return
        }
        val expr = if (uiState.errorKind != null) "" else uiState.expression
        val (selStart, selEnd) = if (uiState.errorKind != null) 0 to 0 else currentSelectionBounds()
        val before = expr.substring(0, selStart)
        val after = expr.substring(selEnd)

        val toInsert = if (before.isEmpty()) {
            normalized
        } else {
            val last = before.last()
            val wrapped = if (normalized.startsWith("−") && last in BINARY_OPERATORS) "($normalized)" else normalized
            if (last in BINARY_OPERATORS || last == '(') {
                wrapped
            } else {
                "×$wrapped"
            }
        }
        updateExpression(before + toInsert + after, cursor = before.length + toInsert.length, committed = false)
    }

    fun onDeleteHistoryEntry(id: Long): List<HistoryEntry> {
        val previous = uiState.history
        val updated = previous.filterNot { it.id == id }
        store.saveHistory(updated)
        uiState = uiState.copy(history = updated)
        return previous
    }

    fun onClearHistory(): List<HistoryEntry> {
        val previous = uiState.history
        store.clearHistory()
        uiState = uiState.copy(history = emptyList())
        return previous
    }

    fun onRestoreHistory(entries: List<HistoryEntry>) {
        store.saveHistory(entries)
        uiState = uiState.copy(history = entries)
    }

    fun restoreTransientState(
        expression: String,
        lastExpression: String,
        errorKindOrdinal: Int,
        isResultCommitted: Boolean,
        isInverseMode: Boolean,
        isScientificExpanded: Boolean,
        cursorStart: Int = expression.length,
        cursorEnd: Int = expression.length,
        lastAnswer: String = uiState.lastAnswer,
        memoryValueRaw: String? = uiState.memoryValue?.toString(),
    ) {
        val rawExpr = MathEngine.stripFormattingCommas(expression)
        val restoredError = MathErrorKind.entries.getOrNull(errorKindOrdinal)
        val restoredMemory = memoryValueRaw?.let(::parseMemoryBigDecimal)
        uiState = uiState.copy(
            expression = rawExpr,
            cursorStart = cursorStart.coerceIn(0, rawExpr.length),
            cursorEnd = cursorEnd.coerceIn(0, rawExpr.length),
            lastExpression = lastExpression,
            lastAnswer = lastAnswer,
            memoryValue = restoredMemory,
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

    private fun clearRepeatOperation() {
        lastRepeatOp = null
        lastRepeatOperand = null
    }

    private fun extractTrailingBinaryOperation(expr: String): Pair<String, String>? {
        var depth = 0
        var lastOpIdx = -1
        for (i in expr.indices) {
            when (val ch = expr[i]) {
                '(' -> depth++
                ')' -> if (depth > 0) depth--
                '+', '−', '-', '×', '*', '÷', '/', '^' -> {
                    if (depth == 0 && i > 0) {
                        val prev = expr[i - 1]
                        val isExpSign = prev == 'E' && (ch == '+' || ch == '-' || ch == '−')
                        val isUnaryAfterOp = prev in BINARY_OPERATORS || prev == '('
                        if (!isExpSign && !isUnaryAfterOp) {
                            lastOpIdx = i
                        }
                    }
                }
            }
        }
        if (lastOpIdx <= 0 || lastOpIdx >= expr.lastIndex) return null
        val opChar = when (val c = expr[lastOpIdx]) {
            '-' -> '−'
            '*' -> '×'
            '/' -> '÷'
            else -> c
        }
        val operand = expr.substring(lastOpIdx + 1)
        if (operand.isEmpty()) return null
        return opChar.toString() to operand
    }

    private fun isInsideScientificExponent(prefix: String): Boolean {
        if (prefix.isEmpty()) return false
        var idx = prefix.lastIndex
        while (idx >= 0 && prefix[idx].isDigit()) idx--
        if (idx >= 0 && (prefix[idx] == '+' || prefix[idx] == '-' || prefix[idx] == '−')) idx--
        return idx >= 0 && prefix[idx] == 'E'
    }

    private fun countTrailingExponentDigits(prefix: String): Int {
        var idx = prefix.lastIndex
        var count = 0
        while (idx >= 0 && prefix[idx].isDigit()) {
            count++
            idx--
        }
        return count
    }

    private fun isAtEndOfScientificLiteral(prefix: String): Boolean {
        if (prefix.isEmpty()) return false
        var idx = prefix.lastIndex
        var digitCount = 0
        while (idx >= 0 && prefix[idx].isDigit()) {
            idx--
            digitCount++
        }
        if (digitCount == 0) return false
        if (idx >= 0 && (prefix[idx] == '+' || prefix[idx] == '-' || prefix[idx] == '−')) idx--
        if (idx <= 0 || prefix[idx] != 'E') return false
        val beforeE = prefix[idx - 1]
        return beforeE.isDigit() || beforeE == '.'
    }

    private fun sanitizeExpressionInput(raw: String): String? {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            val normalized = when (ch) {
                in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
                '＋' -> '+'
                '-', '－', '–', '—' -> {
                    val prev = sb.lastOrNull()
                    if (prev == 'E') '-' else '−'
                }
                '*', '＊' -> '×'
                '/', '／' -> '÷'
                '（' -> '('
                '）' -> ')'
                '．' -> '.'
                '％' -> '%'
                '！' -> '!'
                '＾' -> '^'
                ',', '_', ' ', '\t', '\n', '\r' -> {
                    i++
                    continue
                }
                else -> ch
            }
            sb.append(normalized)
            i++
        }
        val result = sb.toString()
        if (result.isEmpty()) return null
        return result
    }

    private fun sanitizeForPaste(rawClipboard: String): String? {
        val trimmed = rawClipboard.trim()
        if (trimmed.isEmpty()) return null
        // Strip surrounding currency symbols / equals sign commonly copied from invoices & chat messages
        val strippedCurrency = trimmed
            .replace("¥", "")
            .replace("￥", "")
            .replace("$", "")
            .replace("€", "")
            .replace("£", "")
            .removePrefix("=")
            .removeSuffix("=")
            .trim()
        val normalized = sanitizeExpressionInput(strippedCurrency) ?: return null
        // Normalize lowercase scientific notation (e.g. 1.5e-4 or 2e10) -> 1.5E-4 / 2E10
        val sciFixed = SCIENTIFIC_LOWER_E_REGEX.replace(normalized) { m ->
            val before = m.groupValues[1]
            val sign = m.groupValues[2].replace('−', '-')
            val expDigits = m.groupValues[3]
            "${before}E${sign}${expDigits}"
        }
        return if (MathEngine.isValidPasteExpression(sciFixed)) sciFixed else null
    }

    private fun updateExpression(updated: String, cursor: Int = updated.length, committed: Boolean) {
        val clamped = cursor.coerceIn(0, updated.length)
        uiState = uiState.copy(
            expression = updated,
            cursorStart = clamped,
            cursorEnd = clamped,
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
        val formattedCurrent = MathEngine.formatExpressionForDisplay(uiState.expression).text
        val preview = when (val res = MathEngine.evaluatePreview(uiState.expression, uiState.angleMode)) {
            is EvalResult.Success -> if (res.formatted != formattedCurrent) res.formatted else ""
            else -> ""
        }
        uiState = uiState.copy(previewResult = preview)
    }

    companion object {
        private val MEMORY_MC = MathContext(34, RoundingMode.HALF_EVEN)
        private val BINARY_OPERATORS = setOf('+', '−', '-', '×', '*', '÷', '/', '^')
        private val VALUE_END_CHARS = setOf(')', 'π', 'e', '!', '%', '²')
        private val ALLOWED_EXPR_CHARS = (
            ('0'..'9') + ('a'..'z') + ('A'..'Z') +
                listOf('.', '+', '−', '-', '×', '÷', '^', '%', '!', '(', ')', 'π', '√', '∛', '²', '⁻', '¹')
            ).toSet()
        private val SCIENTIFIC_LOWER_E_REGEX = Regex("([0-9.])e([+\\-−]?)([0-9]+)")
        private val ATOMIC_TOKENS = listOf(
            "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
            "asin(", "acos(", "atan(",
            "cbrt(", "sin(", "cos(", "tan(",
            "log(", "abs(", "10^(", "e^(",
            "ln(", "√(", "∛(",
        )

        private fun parseMemoryBigDecimal(raw: String): BigDecimal? {
            val cleaned = raw.trim().replace(",", "").replace('−', '-')
            if (cleaned.isEmpty()) return null
            return try {
                val bd = BigDecimal(cleaned)
                if (MathEngine.isWithinBounds(bd)) bd else null
            } catch (_: NumberFormatException) {
                null
            }
        }
    }
}
