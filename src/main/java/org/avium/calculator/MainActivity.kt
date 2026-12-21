/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.calculator

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import org.avium.calculator.engine.HistoryStore
import org.avium.calculator.ui.CalculatorController
import org.avium.calculator.ui.CalculatorScreen
import org.avium.calculator.ui.theme.AviumCalculatorTheme
import org.avium.calculator.ui.theme.resolveDarkTheme

class MainActivity : ComponentActivity() {

    private lateinit var controller: CalculatorController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        controller = CalculatorController(HistoryStore(applicationContext))
        if (savedInstanceState != null) {
            val savedExpr = savedInstanceState.getString(STATE_EXPRESSION, "")
            controller.restoreTransientState(
                expression = savedExpr,
                lastExpression = savedInstanceState.getString(STATE_LAST_EXPRESSION, ""),
                errorKindOrdinal = savedInstanceState.getInt(STATE_ERROR_ORDINAL, -1),
                isResultCommitted = savedInstanceState.getBoolean(STATE_COMMITTED, false),
                isInverseMode = savedInstanceState.getBoolean(STATE_INVERSE, false),
                isScientificExpanded = savedInstanceState.getBoolean(STATE_SCI_EXPANDED, false),
                cursorStart = savedInstanceState.getInt(STATE_CURSOR_START, savedExpr.length),
                cursorEnd = savedInstanceState.getInt(STATE_CURSOR_END, savedExpr.length),
                lastAnswer = savedInstanceState.getString(STATE_LAST_ANSWER, controller.uiState.lastAnswer),
                memoryValueRaw = if (savedInstanceState.containsKey(STATE_MEMORY_VALUE)) {
                    savedInstanceState.getString(STATE_MEMORY_VALUE)
                } else {
                    controller.uiState.memoryValue?.toString()
                },
            )
        }

        setContent {
            val calcController = remember { controller }
            val darkTheme = resolveDarkTheme(calcController.uiState.themePreference)

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            AviumCalculatorTheme(darkTheme = darkTheme) {
                CalculatorScreen(controller = calcController)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::controller.isInitialized) {
            val state = controller.uiState
            outState.putString(STATE_EXPRESSION, state.expression)
            outState.putString(STATE_LAST_EXPRESSION, state.lastExpression)
            outState.putInt(STATE_ERROR_ORDINAL, state.errorKind?.ordinal ?: -1)
            outState.putBoolean(STATE_COMMITTED, state.isResultCommitted)
            outState.putBoolean(STATE_INVERSE, state.isInverseMode)
            outState.putBoolean(STATE_SCI_EXPANDED, state.isScientificExpanded)
            outState.putInt(STATE_CURSOR_START, state.cursorStart)
            outState.putInt(STATE_CURSOR_END, state.cursorEnd)
            outState.putString(STATE_LAST_ANSWER, state.lastAnswer)
            outState.putString(STATE_MEMORY_VALUE, state.memoryValue?.toString())
        }
    }

    companion object {
        private const val STATE_EXPRESSION = "calc_expression"
        private const val STATE_LAST_EXPRESSION = "calc_last_expression"
        private const val STATE_ERROR_ORDINAL = "calc_error_ordinal"
        private const val STATE_COMMITTED = "calc_committed"
        private const val STATE_INVERSE = "calc_inverse"
        private const val STATE_SCI_EXPANDED = "calc_sci_expanded"
        private const val STATE_CURSOR_START = "calc_cursor_start"
        private const val STATE_CURSOR_END = "calc_cursor_end"
        private const val STATE_LAST_ANSWER = "calc_last_answer"
        private const val STATE_MEMORY_VALUE = "calc_memory_value"
    }
}
