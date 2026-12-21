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
            controller.restoreTransientState(
                expression = savedInstanceState.getString(STATE_EXPRESSION, ""),
                lastExpression = savedInstanceState.getString(STATE_LAST_EXPRESSION, ""),
                errorKindOrdinal = savedInstanceState.getInt(STATE_ERROR_ORDINAL, -1),
                isResultCommitted = savedInstanceState.getBoolean(STATE_COMMITTED, false),
                isInverseMode = savedInstanceState.getBoolean(STATE_INVERSE, false),
                isScientificExpanded = savedInstanceState.getBoolean(STATE_SCI_EXPANDED, false),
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
        }
    }

    companion object {
        private const val STATE_EXPRESSION = "calc_expression"
        private const val STATE_LAST_EXPRESSION = "calc_last_expression"
        private const val STATE_ERROR_ORDINAL = "calc_error_ordinal"
        private const val STATE_COMMITTED = "calc_committed"
        private const val STATE_INVERSE = "calc_inverse"
        private const val STATE_SCI_EXPANDED = "calc_sci_expanded"
    }
}
