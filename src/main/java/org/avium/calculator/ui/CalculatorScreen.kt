/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.calculator.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.avium.calculator.R
import org.avium.calculator.engine.AngleMode
import org.avium.calculator.engine.HistoryEntry
import org.avium.calculator.engine.MathErrorKind
import org.avium.calculator.engine.ThemePreference
import java.text.DateFormat
import java.util.Date

private val OPERATOR_TINT_CHARS = setOf('+', '−', '×', '÷', '^', '%', '!', '√')

private enum class KeyRole {
    DIGIT,
    OPERATOR,
    CLEAR,
    BACKSPACE,
    EQUALS,
    SCIENTIFIC,
    SCIENTIFIC_ACTIVE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    controller: CalculatorController,
) {
    val state = controller.uiState
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showHistorySheet by remember { mutableStateOf(false) }

    val copiedMsg = stringResource(R.string.copied_to_clipboard)
    val clearedMsg = stringResource(R.string.history_cleared)

    fun copyToClipboard(text: String) {
        val normalized = text.replace('−', '-').replace(",", "")
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Calculator", normalized))
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = copiedMsg,
                duration = SnackbarDuration.Short,
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { _ ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp

            if (isLandscape) {
                LandscapeCalculatorLayout(
                    state = state,
                    controller = controller,
                    onOpenHistory = { showHistorySheet = true },
                    onCopyText = ::copyToClipboard,
                )
            } else {
                PortraitCalculatorLayout(
                    state = state,
                    controller = controller,
                    onOpenHistory = { showHistorySheet = true },
                    onCopyText = ::copyToClipboard,
                )
            }
        }
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            HistorySheetContent(
                entries = state.history,
                onSelectExpression = { expr ->
                    controller.onSelectHistoryExpression(expr)
                    showHistorySheet = false
                },
                onSelectResult = { res ->
                    controller.onInsertHistoryResult(res)
                    showHistorySheet = false
                },
                onCopyResult = { res ->
                    copyToClipboard(res)
                },
                onClearAll = {
                    controller.onClearHistory()
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = clearedMsg,
                            duration = SnackbarDuration.Short,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun PortraitCalculatorLayout(
    state: CalculatorUiState,
    controller: CalculatorController,
    onOpenHistory: () -> Unit,
    onCopyText: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        // Expressive 28dp bottom-rounded display surface
        DisplaySurface(
            state = state,
            isLandscape = false,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (state.isScientificExpanded) 0.28f else 0.35f),
            onToggleAngleMode = controller::onToggleAngleMode,
            onToggleInverse = controller::onToggleInverse,
            onOpenHistory = onOpenHistory,
            onToggleScientific = controller::onToggleScientificExpanded,
            onCycleTheme = controller::onCycleTheme,
            onCopyText = onCopyText,
        )

        // Keypad container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (state.isScientificExpanded) 0.72f else 0.65f)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Quick scientific row + spring-animated expandable scientific panel
            QuickScientificStrip(
                state = state,
                controller = controller,
            )

            AnimatedVisibility(
                visible = state.isScientificExpanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) + fadeIn(),
                exit = shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ) + fadeOut(),
            ) {
                ExpandedScientificGrid(
                    state = state,
                    controller = controller,
                )
            }

            // Standard 5x4 expressive keypad
            StandardKeypad(
                controller = controller,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                keySpacing = 10.dp,
            )
        }
    }
}

@Composable
private fun LandscapeCalculatorLayout(
    state: CalculatorUiState,
    controller: CalculatorController,
    onOpenHistory: () -> Unit,
    onCopyText: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        DisplaySurface(
            state = state,
            isLandscape = true,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.32f),
            onToggleAngleMode = controller::onToggleAngleMode,
            onToggleInverse = controller::onToggleInverse,
            onOpenHistory = onOpenHistory,
            onToggleScientific = null,
            onCycleTheme = controller::onCycleTheme,
            onCopyText = onCopyText,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.68f)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Side-by-side full scientific pad on the left
            LandscapeScientificPad(
                state = state,
                controller = controller,
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
                keySpacing = 7.dp,
            )

            // Standard keypad on the right
            StandardKeypad(
                controller = controller,
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                keySpacing = 7.dp,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DisplaySurface(
    state: CalculatorUiState,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
    onToggleAngleMode: () -> Unit,
    onToggleInverse: () -> Unit,
    onOpenHistory: () -> Unit,
    onToggleScientific: (() -> Unit)?,
    onCycleTheme: () -> Unit,
    onCopyText: (String) -> Unit,
) {
    val exprScroll = rememberScrollState()
    val previewScroll = rememberScrollState()
    val haptic = LocalHapticFeedback.current
    val dragThresholdPx = with(LocalDensity.current) { 48.dp.toPx() }
    val latestOnOpenHistory by rememberUpdatedState(onOpenHistory)

    LaunchedEffect(state.expression, exprScroll.maxValue) {
        exprScroll.scrollTo(exprScroll.maxValue)
    }
    LaunchedEffect(state.previewResult, previewScroll.maxValue) {
        previewScroll.scrollTo(previewScroll.maxValue)
    }

    val errorText = when (state.errorKind) {
        MathErrorKind.DIVISION_BY_ZERO -> stringResource(R.string.error_div_zero)
        MathErrorKind.DOMAIN_ERROR -> stringResource(R.string.error_domain)
        MathErrorKind.SYNTAX_ERROR -> stringResource(R.string.error_syntax)
        MathErrorKind.OVERFLOW -> stringResource(R.string.error_overflow)
        null -> null
    }

    val primaryFontSize = computeExpressionFontSize(
        length = state.expression.length,
        isLandscape = isLandscape,
        isScientificExpanded = state.isScientificExpanded,
    )

    val operatorTint = MaterialTheme.colorScheme.primary
    val mainTextColor = MaterialTheme.colorScheme.onSurface
    val styledExpression = remember(state.expression, operatorTint, mainTextColor) {
        buildAnnotatedString {
            for (ch in state.expression) {
                if (ch in OPERATOR_TINT_CHARS) {
                    withStyle(SpanStyle(color = operatorTint)) {
                        append(ch)
                    }
                } else {
                    withStyle(SpanStyle(color = mainTextColor)) {
                        append(ch)
                    }
                }
            }
        }
    }

    val iconButtonModifier = if (isLandscape) Modifier.size(36.dp) else Modifier

    Surface(
        modifier = modifier
            .pointerInput(dragThresholdPx) {
                var dragAccumulator = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            dragAccumulator += dragAmount
                            if (dragAccumulator > dragThresholdPx) {
                                dragAccumulator = -10_000f
                                latestOnOpenHistory()
                            }
                        }
                    },
                )
            },
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .then(
                    if (isLandscape) {
                        Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    } else {
                        Modifier
                    },
                )
                .padding(
                    horizontal = if (isLandscape) 20.dp else 18.dp,
                    vertical = when {
                        isLandscape -> 4.dp
                        state.isScientificExpanded -> 6.dp
                        else -> 10.dp
                    },
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: DEG/RAD pill badge + History / Scientific / Theme toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleAngleMode()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Text(
                            text = if (state.angleMode == AngleMode.DEG) {
                                stringResource(R.string.mode_deg)
                            } else {
                                stringResource(R.string.mode_rad)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }

                    if (state.isInverseMode) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleInverse()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.mode_inv),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onOpenHistory, modifier = iconButtonModifier) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.history_title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (onToggleScientific != null) {
                        IconButton(onClick = onToggleScientific, modifier = iconButtonModifier) {
                            Icon(
                                imageVector = Icons.Rounded.Functions,
                                contentDescription = stringResource(R.string.toggle_scientific),
                                tint = if (state.isScientificExpanded) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }

                    val themeIcon = when (state.themePreference) {
                        ThemePreference.SYSTEM -> Icons.Rounded.BrightnessAuto
                        ThemePreference.LIGHT -> Icons.Rounded.LightMode
                        ThemePreference.DARK -> Icons.Rounded.DarkMode
                    }
                    IconButton(onClick = onCycleTheme, modifier = iconButtonModifier) {
                        Icon(
                            imageVector = themeIcon,
                            contentDescription = stringResource(R.string.toggle_theme),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Expression + Result area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Bottom,
            ) {
                // Previous expression subtitle when result was just committed
                if (state.isResultCommitted && state.lastExpression.isNotEmpty() && !isLandscape) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${state.lastExpression} =",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (state.isScientificExpanded) 14.sp else 16.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }

                // Main expression / committed result line (tap or long-press to copy when committed)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (state.isResultCommitted && state.expression.isNotEmpty()) {
                                    onCopyText(state.expression)
                                }
                            },
                            onLongClick = {
                                if (state.expression.isNotEmpty() && state.errorKind == null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCopyText(state.expression)
                                }
                            },
                        ),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = if (state.expression.isEmpty()) AnnotatedString("0") else styledExpression,
                            modifier = Modifier.horizontalScroll(exprScroll),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = primaryFontSize,
                                lineHeight = primaryFontSize * 1.12f,
                                fontWeight = if (state.isResultCommitted) FontWeight.Medium else FontWeight.Normal,
                            ),
                            color = if (state.expression.isEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.End,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isLandscape) 2.dp else if (state.isScientificExpanded) 3.dp else 6.dp))

                // Live preview or localized error line
                val secondaryHeight = when {
                    isLandscape -> 22.dp
                    state.isScientificExpanded -> 28.dp
                    else -> 36.dp
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(secondaryHeight)
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = state.previewResult.isNotEmpty(),
                            onClick = {
                                if (state.previewResult.isNotEmpty()) {
                                    onCopyText(state.previewResult)
                                }
                            },
                            onLongClick = {
                                if (state.previewResult.isNotEmpty()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCopyText(state.previewResult)
                                }
                            },
                        ),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    when {
                        errorText != null -> {
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (isLandscape) 16.sp else 20.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        state.previewResult.isNotEmpty() -> {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = state.previewResult,
                                    modifier = Modifier.horizontalScroll(previewScroll),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = if (isLandscape) 18.sp else if (state.isScientificExpanded) 22.sp else 26.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                    }
                }

                // Subtle bottom pull-handle hint for history sheet in portrait
                if (!isLandscape) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                )
                                .clickable(onClick = onOpenHistory),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickScientificStrip(
    state: CalculatorUiState,
    controller: CalculatorController,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressiveKey(
            label = "√",
            role = KeyRole.SCIENTIFIC,
            fontSize = 18.sp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = { controller.onFunction("√(") },
        )
        ExpressiveKey(
            label = "π",
            role = KeyRole.SCIENTIFIC,
            fontSize = 18.sp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = { controller.onConstant("π") },
        )
        ExpressiveKey(
            label = "^",
            role = KeyRole.SCIENTIFIC,
            fontSize = 18.sp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = { controller.onOperator("^") },
        )
        ExpressiveKey(
            label = "!",
            role = KeyRole.SCIENTIFIC,
            fontSize = 18.sp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = controller::onFactorial,
        )
        ExpressiveIconKey(
            icon = if (state.isScientificExpanded) {
                Icons.Rounded.ExpandLess
            } else {
                Icons.Rounded.ExpandMore
            },
            contentDescription = stringResource(
                if (state.isScientificExpanded) R.string.desc_collapse_sci else R.string.desc_expand_sci,
            ),
            role = if (state.isScientificExpanded) KeyRole.SCIENTIFIC_ACTIVE else KeyRole.SCIENTIFIC,
            modifier = Modifier
                .width(52.dp)
                .fillMaxHeight(),
            onClick = controller::onToggleScientificExpanded,
        )
    }
}

@Composable
private fun ExpandedScientificGrid(
    state: CalculatorUiState,
    controller: CalculatorController,
) {
    val inv = state.isInverseMode
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveKey(
                label = if (state.angleMode == AngleMode.DEG) "DEG" else "RAD",
                role = KeyRole.SCIENTIFIC_ACTIVE,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onToggleAngleMode,
            )
            ExpressiveKey(
                label = if (inv) "sin⁻¹" else "sin",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "sin⁻¹(" else "sin(") },
            )
            ExpressiveKey(
                label = if (inv) "cos⁻¹" else "cos",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "cos⁻¹(" else "cos(") },
            )
            ExpressiveKey(
                label = if (inv) "tan⁻¹" else "tan",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "tan⁻¹(" else "tan(") },
            )
            ExpressiveKey(
                label = "INV",
                role = if (inv) KeyRole.SCIENTIFIC_ACTIVE else KeyRole.SCIENTIFIC,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onToggleInverse,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveKey(
                label = "e",
                role = KeyRole.SCIENTIFIC,
                fontSize = 17.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onConstant("e") },
            )
            ExpressiveKey(
                label = if (inv) "eˣ" else "ln",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "e^(" else "ln(") },
            )
            ExpressiveKey(
                label = if (inv) "10ˣ" else "log",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "10^(" else "log(") },
            )
            ExpressiveKey(
                label = "x²",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onSquare,
            )
            ExpressiveKey(
                label = "abs",
                role = KeyRole.SCIENTIFIC,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction("abs(") },
            )
        }
    }
}

@Composable
private fun LandscapeScientificPad(
    state: CalculatorUiState,
    controller: CalculatorController,
    modifier: Modifier = Modifier,
    keySpacing: Dp,
) {
    val inv = state.isInverseMode
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(keySpacing),
    ) {
        // Row 1: DEG/RAD, INV, abs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            ExpressiveKey(
                label = if (state.angleMode == AngleMode.DEG) "DEG" else "RAD",
                role = KeyRole.SCIENTIFIC_ACTIVE,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onToggleAngleMode,
            )
            ExpressiveKey(
                label = "INV",
                role = if (inv) KeyRole.SCIENTIFIC_ACTIVE else KeyRole.SCIENTIFIC,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onToggleInverse,
            )
            ExpressiveKey(
                label = "abs",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction("abs(") },
            )
        }

        // Row 2: sin, cos, tan
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            ExpressiveKey(
                label = if (inv) "sin⁻¹" else "sin",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "sin⁻¹(" else "sin(") },
            )
            ExpressiveKey(
                label = if (inv) "cos⁻¹" else "cos",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "cos⁻¹(" else "cos(") },
            )
            ExpressiveKey(
                label = if (inv) "tan⁻¹" else "tan",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "tan⁻¹(" else "tan(") },
            )
        }

        // Row 3: ln/e^x, log/10^x, x^2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            ExpressiveKey(
                label = if (inv) "eˣ" else "ln",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "e^(" else "ln(") },
            )
            ExpressiveKey(
                label = if (inv) "10ˣ" else "log",
                role = KeyRole.SCIENTIFIC,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "10^(" else "log(") },
            )
            ExpressiveKey(
                label = "x²",
                role = KeyRole.SCIENTIFIC,
                fontSize = 16.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onSquare,
            )
        }

        // Row 4: √, ^, !
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            ExpressiveKey(
                label = "√",
                role = KeyRole.SCIENTIFIC,
                fontSize = 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction("√(") },
            )
            ExpressiveKey(
                label = "^",
                role = KeyRole.SCIENTIFIC,
                fontSize = 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onOperator("^") },
            )
            ExpressiveKey(
                label = "!",
                role = KeyRole.SCIENTIFIC,
                fontSize = 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onFactorial,
            )
        }

        // Row 5: π, e, ( )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            ExpressiveKey(
                label = "π",
                role = KeyRole.SCIENTIFIC,
                fontSize = 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onConstant("π") },
            )
            ExpressiveKey(
                label = "e",
                role = KeyRole.SCIENTIFIC,
                fontSize = 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onConstant("e") },
            )
            ExpressiveKey(
                label = "( )",
                role = KeyRole.SCIENTIFIC,
                fontSize = 16.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onParenthesis,
            )
        }
    }
}

@Composable
private fun StandardKeypad(
    controller: CalculatorController,
    modifier: Modifier = Modifier,
    keySpacing: Dp,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(keySpacing),
    ) {
        // Row 1: AC, ( ), %, ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            ExpressiveKey(
                label = "AC",
                contentDesc = stringResource(R.string.desc_clear),
                role = KeyRole.CLEAR,
                fontSize = 22.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onAllClear,
            )
            ExpressiveKey(
                label = "( )",
                contentDesc = stringResource(R.string.desc_parentheses),
                role = KeyRole.OPERATOR,
                fontSize = 22.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onParenthesis,
            )
            ExpressiveKey(
                label = "%",
                contentDesc = stringResource(R.string.desc_percent),
                role = KeyRole.OPERATOR,
                fontSize = 24.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onPercent,
            )
            ExpressiveKey(
                label = "÷",
                contentDesc = stringResource(R.string.desc_divide),
                role = KeyRole.OPERATOR,
                fontSize = 28.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onOperator("÷") },
            )
        }

        // Row 2: 7, 8, 9, ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            listOf("7", "8", "9").forEach { d ->
                ExpressiveKey(
                    label = d,
                    role = KeyRole.DIGIT,
                    fontSize = 26.sp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { controller.onDigit(d) },
                )
            }
            ExpressiveKey(
                label = "×",
                contentDesc = stringResource(R.string.desc_multiply),
                role = KeyRole.OPERATOR,
                fontSize = 28.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onOperator("×") },
            )
        }

        // Row 3: 4, 5, 6, −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            listOf("4", "5", "6").forEach { d ->
                ExpressiveKey(
                    label = d,
                    role = KeyRole.DIGIT,
                    fontSize = 26.sp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { controller.onDigit(d) },
                )
            }
            ExpressiveKey(
                label = "−",
                contentDesc = stringResource(R.string.desc_subtract),
                role = KeyRole.OPERATOR,
                fontSize = 28.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onOperator("−") },
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            listOf("1", "2", "3").forEach { d ->
                ExpressiveKey(
                    label = d,
                    role = KeyRole.DIGIT,
                    fontSize = 26.sp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    onClick = { controller.onDigit(d) },
                )
            }
            ExpressiveKey(
                label = "+",
                contentDesc = stringResource(R.string.desc_add),
                role = KeyRole.OPERATOR,
                fontSize = 28.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onOperator("+") },
            )
        }

        // Row 5: 0, ., DEL (long-press = AC), =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
        ) {
            ExpressiveKey(
                label = "0",
                role = KeyRole.DIGIT,
                fontSize = 26.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onDigit("0") },
            )
            ExpressiveKey(
                label = ".",
                contentDesc = stringResource(R.string.desc_decimal),
                role = KeyRole.DIGIT,
                fontSize = 28.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onDecimal,
            )
            ExpressiveIconKey(
                icon = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = stringResource(R.string.desc_backspace),
                role = KeyRole.BACKSPACE,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onBackspace,
                onLongClick = controller::onAllClear,
            )
            ExpressiveKey(
                label = "=",
                contentDesc = stringResource(R.string.desc_equals),
                role = KeyRole.EQUALS,
                fontSize = 30.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onEquals,
            )
        }
    }
}

@Composable
private fun keyColors(role: KeyRole): Pair<Color, Color> {
    val cs = MaterialTheme.colorScheme
    return when (role) {
        KeyRole.DIGIT -> cs.surfaceContainerHigh to cs.onSurface
        KeyRole.OPERATOR -> cs.secondaryContainer to cs.onSecondaryContainer
        KeyRole.CLEAR -> cs.tertiaryContainer to cs.onTertiaryContainer
        KeyRole.BACKSPACE -> cs.surfaceContainerHighest to cs.onSurfaceVariant
        KeyRole.EQUALS -> cs.primary to cs.onPrimary
        KeyRole.SCIENTIFIC -> cs.surfaceContainer to cs.onSurface
        KeyRole.SCIENTIFIC_ACTIVE -> cs.tertiaryContainer to cs.onTertiaryContainer
    }
}

/**
 * Authentic Material 3 Expressive calculator key with spring corner-morphing
 * (pill/circle -> rounded squircle on press) and tactile haptic feedback.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveKey(
    label: String,
    role: KeyRole,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    contentDesc: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val cornerPercent by animateIntAsState(
        targetValue = if (isPressed) 24 else 50,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 520f,
        ),
        label = "key_corner",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = 600f,
        ),
        label = "key_scale",
    )

    val (containerColor, contentColor) = keyColors(role)
    val shape = RoundedCornerShape(percent = cornerPercent)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(containerColor)
            .semantics {
                if (contentDesc != null) {
                    contentDescription = contentDesc
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = contentColor),
                role = Role.Button,
                onClick = {
                    val feedback = if (role == KeyRole.EQUALS || role == KeyRole.CLEAR) {
                        HapticFeedbackType.LongPress
                    } else {
                        HapticFeedbackType.TextHandleMove
                    }
                    haptic.performHapticFeedback(feedback)
                    onClick()
                },
                onLongClick = onLongClick?.let { longAction ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        longAction()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = when (role) {
                KeyRole.EQUALS, KeyRole.CLEAR -> FontWeight.SemiBold
                KeyRole.OPERATOR, KeyRole.SCIENTIFIC_ACTIVE -> FontWeight.Medium
                else -> FontWeight.Normal
            },
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFeatureSettings = "tnum",
            ),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveIconKey(
    icon: ImageVector,
    contentDescription: String,
    role: KeyRole,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val cornerPercent by animateIntAsState(
        targetValue = if (isPressed) 24 else 50,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 520f,
        ),
        label = "icon_key_corner",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = 600f,
        ),
        label = "icon_key_scale",
    )

    val (containerColor, contentColor) = keyColors(role)
    val shape = RoundedCornerShape(percent = cornerPercent)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(containerColor)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(color = contentColor),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = onLongClick?.let { longAction ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        longAction()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun HistorySheetContent(
    entries: List<HistoryEntry>,
    onSelectExpression: (String) -> Unit,
    onSelectResult: (String) -> Unit,
    onCopyResult: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    val dateFormatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (entries.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.history_clear))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (entries.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.history_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(entries, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = dateFormatter.format(Date(entry.timestampMillis)),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                IconButton(
                                    onClick = { onCopyResult(entry.result) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.copy_result),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = entry.expression,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectExpression(entry.expression) }
                                        .padding(vertical = 4.dp),
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            )

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "= ${entry.result}",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectResult(entry.result) }
                                        .padding(vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeExpressionFontSize(
    length: Int,
    isLandscape: Boolean,
    isScientificExpanded: Boolean,
): TextUnit {
    if (isLandscape) {
        return when {
            length <= 12 -> 32.sp
            length <= 18 -> 26.sp
            else -> 22.sp
        }
    }
    if (isScientificExpanded) {
        return when {
            length <= 10 -> 44.sp
            length <= 15 -> 36.sp
            else -> 28.sp
        }
    }
    return when {
        length <= 8 -> 58.sp
        length <= 12 -> 48.sp
        length <= 16 -> 38.sp
        else -> 32.sp
    }
}
