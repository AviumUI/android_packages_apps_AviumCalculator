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
import androidx.compose.runtime.SideEffect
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

        setContent {
            val calcController = remember { controller }
            val darkTheme = resolveDarkTheme(calcController.uiState.themePreference)

            SideEffect {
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
}
