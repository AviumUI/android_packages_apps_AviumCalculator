/*
 * Copyright (C) 2026 The AviumUI Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.avium.calculator.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CurrencyYuan
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import org.avium.calculator.R
import org.avium.calculator.engine.AngleMode
import org.avium.calculator.engine.ConversionUnit
import org.avium.calculator.engine.HistoryEntry
import org.avium.calculator.engine.MathEngine
import org.avium.calculator.engine.MathErrorKind
import org.avium.calculator.engine.ThemePreference
import org.avium.calculator.engine.UnitCategory
import org.avium.calculator.engine.UnitConverter
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val OPERATOR_TINT_CHARS = setOf('+', '−', '×', '÷', '^', '%', '!', '√', '∛')

private object NoSoftKeyboardInterceptor : PlatformTextInputInterceptor {
    override suspend fun interceptStartInputMethod(
        request: PlatformTextInputMethodRequest,
        nextHandler: PlatformTextInputSession,
    ): Nothing {
        awaitCancellation()
    }
}

private object NoOpSoftwareKeyboardController : SoftwareKeyboardController {
    override fun show() = Unit
    override fun hide() = Unit
}

private class ExpressionVisualTransformation(
    private val operatorTint: Color,
    private val mainTextColor: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val formatted = MathEngine.formatExpressionForDisplay(text.text)
        val styled = buildAnnotatedString {
            for (ch in formatted.text) {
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
        val origToTrans = formatted.origToTrans
        val transToOrig = formatted.transToOrig
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, origToTrans.lastIndex)]

            override fun transformedToOriginal(offset: Int): Int =
                transToOrig[offset.coerceIn(0, transToOrig.lastIndex)]
        }
        return TransformedText(styled, mapping)
    }
}

private enum class KeyRole {
    DIGIT,
    OPERATOR,
    CLEAR,
    BACKSPACE,
    EQUALS,
    SCIENTIFIC,
    SCIENTIFIC_ACTIVE,
}

private data class CalcKeyMetrics(
    val spacing: Dp,
    val digitFontSize: TextUnit,
    val operatorFontSize: TextUnit,
    val equalsFontSize: TextUnit,
    val clearFontSize: TextUnit,
    val sciFontSize: TextUnit,
    val sciSmallFontSize: TextUnit,
    val sciStripHeight: Dp,
    val iconSize: Dp,
    val restCorner: Dp,
    val pressedCorner: Dp,
    val sciRestCorner: Dp,
    val sciPressedCorner: Dp,
    val useCompactInvLabel: Boolean,
)

@Composable
private fun rememberCalcKeyMetrics(
    availableWidth: Dp,
    availableHeight: Dp,
    isSideBySide: Boolean,
): CalcKeyMetrics {
    val isNarrow = availableWidth < 360.dp
    val isShort = availableHeight < 520.dp
    val isVeryShort = availableHeight < 420.dp
    val isLargeTablet = availableWidth >= 720.dp && availableHeight >= 600.dp
    val fontScale = LocalDensity.current.fontScale
    val fontDampen = if (fontScale > 1.2f) 0.88f else 1f

    val spacing = when {
        isVeryShort -> 5.dp
        isShort -> 6.dp
        isSideBySide -> 8.dp
        isNarrow -> 7.dp
        isLargeTablet -> 12.dp
        else -> 10.dp
    }
    val digitSp = when {
        isVeryShort -> 20f
        isShort -> 22f
        isNarrow -> 23f
        isLargeTablet -> 30f
        else -> 26f
    } * fontDampen
    val opSp = when {
        isVeryShort -> 21f
        isShort -> 23f
        isNarrow -> 24f
        isLargeTablet -> 32f
        else -> 28f
    } * fontDampen
    val eqSp = when {
        isVeryShort -> 23f
        isShort -> 25f
        isNarrow -> 26f
        isLargeTablet -> 34f
        else -> 30f
    } * fontDampen
    val clearSp = when {
        isVeryShort -> 17f
        isShort -> 19f
        isNarrow -> 19f
        isLargeTablet -> 25f
        else -> 22f
    } * fontDampen
    val sciSp = when {
        isVeryShort -> 14f
        isShort || isNarrow -> 15f
        isLargeTablet -> 20f
        else -> 18f
    } * fontDampen
    val sciSmallSp = when {
        isVeryShort -> 12f
        isShort || isNarrow -> 13f
        isLargeTablet -> 16f
        else -> 14.5f
    } * fontDampen

    val sciStripHeight = when {
        isVeryShort -> 32.dp
        isShort -> 36.dp
        isNarrow -> 38.dp
        isLargeTablet -> 48.dp
        else -> 42.dp
    }
    val iconSize = when {
        isVeryShort -> 19.dp
        isShort || isNarrow -> 21.dp
        else -> 24.dp
    }
    val restCorner = when {
        isVeryShort -> 20.dp
        isShort -> 24.dp
        else -> 32.dp
    }
    val pressedCorner = when {
        isVeryShort -> 10.dp
        isShort -> 12.dp
        else -> 16.dp
    }
    val sciRestCorner = (sciStripHeight / 2f).coerceAtMost(24.dp)
    val sciPressedCorner = if (isShort) 10.dp else 12.dp

    return CalcKeyMetrics(
        spacing = spacing,
        digitFontSize = digitSp.sp,
        operatorFontSize = opSp.sp,
        equalsFontSize = eqSp.sp,
        clearFontSize = clearSp.sp,
        sciFontSize = sciSp.sp,
        sciSmallFontSize = sciSmallSp.sp,
        sciStripHeight = sciStripHeight,
        iconSize = iconSize,
        restCorner = restCorner,
        pressedCorner = pressedCorner,
        sciRestCorner = sciRestCorner,
        sciPressedCorner = sciPressedCorner,
        useCompactInvLabel = isNarrow || (isSideBySide && availableWidth < 480.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalculatorScreen(
    controller: CalculatorController,
) {
    val state = controller.uiState
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var showUnitConverterSheet by rememberSaveable { mutableStateOf(false) }
    var converterSeedInput by rememberSaveable { mutableStateOf("1") }
    var rmbDialogText by rememberSaveable { mutableStateOf<String?>(null) }

    val copiedMsg = stringResource(R.string.copied_to_clipboard)
    val pastedMsg = stringResource(R.string.pasted_from_clipboard)
    val noValidPasteMsg = stringResource(R.string.clipboard_no_valid_math)
    val clearedMsg = stringResource(R.string.history_cleared)
    val deletedMsg = stringResource(R.string.history_item_deleted)
    val undoLabel = stringResource(R.string.undo)
    val themeSystemMsg = stringResource(R.string.theme_system)
    val themeLightMsg = stringResource(R.string.theme_light)
    val themeDarkMsg = stringResource(R.string.theme_dark)
    val memoryClearedMsg = stringResource(R.string.memory_cleared)

    val clipboardManager = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    // Check only metadata (ClipDescription) so Android 12+ never fires spurious "pasted" toasts.
    fun hasTextInClipboard(): Boolean {
        val cm = clipboardManager ?: return false
        if (!cm.hasPrimaryClip()) return false
        val desc = cm.primaryClipDescription ?: return false
        return desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||
            desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
    }

    var canPaste by remember { mutableStateOf(hasTextInClipboard()) }

    DisposableEffect(clipboardManager, lifecycleOwner) {
        val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
            canPaste = hasTextInClipboard()
        }
        clipboardManager?.addPrimaryClipChangedListener(clipListener)
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canPaste = hasTextInClipboard()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            clipboardManager?.removePrimaryClipChangedListener(clipListener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    fun showMainSnackbar(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short,
            )
        }
    }

    fun copyToClipboard(text: String, normalizeMath: Boolean = true, host: SnackbarHostState = snackbarHostState) {
        val payload = if (normalizeMath) text.replace('−', '-').replace(",", "") else text
        clipboardManager?.setPrimaryClip(ClipData.newPlainText("Calculator", payload))
        canPaste = hasTextInClipboard()
        scope.launch {
            host.currentSnackbarData?.dismiss()
            host.showSnackbar(
                message = copiedMsg,
                duration = SnackbarDuration.Short,
            )
        }
    }

    fun pasteFromClipboard() {
        val clip = clipboardManager?.primaryClip
        val raw = if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        } else {
            ""
        }
        if (controller.onPaste(raw)) {
            showMainSnackbar(pastedMsg)
        } else {
            showMainSnackbar(noValidPasteMsg)
        }
    }

    fun cycleThemeWithFeedback() {
        val next = controller.onCycleTheme()
        val msg = when (next) {
            ThemePreference.SYSTEM -> themeSystemMsg
            ThemePreference.LIGHT -> themeLightMsg
            ThemePreference.DARK -> themeDarkMsg
        }
        showMainSnackbar(msg)
    }

    fun openUnitConverter() {
        converterSeedInput = controller.currentNumericStringForConverter()
        showUnitConverterSheet = true
    }

    fun clearMemoryWithFeedback() {
        controller.onMemoryClear()
        showMainSnackbar(memoryClearedMsg)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { _ ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLandscape = maxWidth >= 600.dp && maxWidth > maxHeight
            val isCompactLandscape = maxWidth >= 480.dp && maxWidth < 600.dp && maxWidth > maxHeight

            when {
                isWideLandscape -> {
                    SideBySideWideLayout(
                        state = state,
                        controller = controller,
                        maxWidth = maxWidth,
                        maxHeight = maxHeight,
                        includeScientificColumn = true,
                        canPaste = canPaste,
                        onOpenHistory = { showHistorySheet = true },
                        onOpenUnitConverter = ::openUnitConverter,
                        onPaste = ::pasteFromClipboard,
                        onCycleTheme = ::cycleThemeWithFeedback,
                        onCopyText = { copyToClipboard(it) },
                        onShowRmbUppercase = { rmbDialogText = it },
                        onClearMemoryBadge = ::clearMemoryWithFeedback,
                    )
                }
                isCompactLandscape -> {
                    SideBySideWideLayout(
                        state = state,
                        controller = controller,
                        maxWidth = maxWidth,
                        maxHeight = maxHeight,
                        includeScientificColumn = false,
                        canPaste = canPaste,
                        onOpenHistory = { showHistorySheet = true },
                        onOpenUnitConverter = ::openUnitConverter,
                        onPaste = ::pasteFromClipboard,
                        onCycleTheme = ::cycleThemeWithFeedback,
                        onCopyText = { copyToClipboard(it) },
                        onShowRmbUppercase = { rmbDialogText = it },
                        onClearMemoryBadge = ::clearMemoryWithFeedback,
                    )
                }
                else -> {
                    PortraitCalculatorLayout(
                        state = state,
                        controller = controller,
                        maxWidth = maxWidth,
                        maxHeight = maxHeight,
                        canPaste = canPaste,
                        onOpenHistory = { showHistorySheet = true },
                        onOpenUnitConverter = ::openUnitConverter,
                        onPaste = ::pasteFromClipboard,
                        onCycleTheme = ::cycleThemeWithFeedback,
                        onCopyText = { copyToClipboard(it) },
                        onShowRmbUppercase = { rmbDialogText = it },
                        onClearMemoryBadge = ::clearMemoryWithFeedback,
                    )
                }
            }
        }
    }

    if (rmbDialogText != null) {
        val uppercaseValue = rmbDialogText!!
        AlertDialog(
            onDismissRequest = { rmbDialogText = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = stringResource(R.string.rmb_uppercase_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                )
            },
            text = {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceBright,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = uppercaseValue,
                        style = MaterialTheme.typography.titleMediumEmphasized.copy(
                            lineHeight = 28.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        copyToClipboard(uppercaseValue, normalizeMath = false)
                        rmbDialogText = null
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(
                        text = stringResource(R.string.rmb_copy),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { rmbDialogText = null },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.close))
                }
            },
        )
    }

    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetSnackbarHostState = remember { SnackbarHostState() }
        var showClearConfirm by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            HistorySheetContent(
                entries = state.history,
                snackbarHostState = sheetSnackbarHostState,
                onSelectExpression = { expr ->
                    controller.onSelectHistoryExpression(expr)
                    showHistorySheet = false
                },
                onSelectResult = { res ->
                    controller.onInsertHistoryResult(res)
                    showHistorySheet = false
                },
                onCopyResult = { res ->
                    copyToClipboard(res, normalizeMath = true, host = sheetSnackbarHostState)
                },
                onDeleteEntry = { id ->
                    val previous = controller.onDeleteHistoryEntry(id)
                    scope.launch {
                        sheetSnackbarHostState.currentSnackbarData?.dismiss()
                        val result = sheetSnackbarHostState.showSnackbar(
                            message = deletedMsg,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            controller.onRestoreHistory(previous)
                        }
                    }
                },
                onRequestClearAll = {
                    showClearConfirm = true
                },
            )
        }

        if (showClearConfirm) {
            AlertDialog(
                onDismissRequest = { showClearConfirm = false },
                shape = RoundedCornerShape(28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = {
                    Text(
                        text = stringResource(R.string.history_clear_confirm_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                },
                text = { Text(text = stringResource(R.string.history_clear_confirm_message)) },
                confirmButton = {
                    Button(
                        onClick = {
                            showClearConfirm = false
                            val previous = controller.onClearHistory()
                            scope.launch {
                                sheetSnackbarHostState.currentSnackbarData?.dismiss()
                                val result = sheetSnackbarHostState.showSnackbar(
                                    message = clearedMsg,
                                    actionLabel = undoLabel,
                                    duration = SnackbarDuration.Short,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    controller.onRestoreHistory(previous)
                                }
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.history_clear),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showClearConfirm = false },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(text = stringResource(R.string.cancel))
                    }
                },
            )
        }
    }

    if (showUnitConverterSheet) {
        val converterSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val converterSnackbarHostState = remember { SnackbarHostState() }

        ModalBottomSheet(
            onDismissRequest = { showUnitConverterSheet = false },
            sheetState = converterSheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            UnitConverterSheetContent(
                initialInput = converterSeedInput,
                snackbarHostState = converterSnackbarHostState,
                onCopyResult = { res ->
                    copyToClipboard(res, normalizeMath = true, host = converterSnackbarHostState)
                },
                onUseResult = { res ->
                    controller.onInsertConverterResult(res)
                    showUnitConverterSheet = false
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PortraitCalculatorLayout(
    state: CalculatorUiState,
    controller: CalculatorController,
    maxWidth: Dp,
    maxHeight: Dp,
    canPaste: Boolean,
    onOpenHistory: () -> Unit,
    onOpenUnitConverter: () -> Unit,
    onPaste: () -> Unit,
    onCycleTheme: () -> Unit,
    onCopyText: (String) -> Unit,
    onShowRmbUppercase: (String) -> Unit,
    onClearMemoryBadge: () -> Unit,
) {
    val isNarrow = maxWidth < 360.dp
    val isShort = maxHeight < 520.dp
    val isExpandedPortrait = maxWidth >= 600.dp

    val keyMetrics = rememberCalcKeyMetrics(
        availableWidth = maxWidth.coerceAtMost(680.dp),
        availableHeight = maxHeight,
        isSideBySide = false,
    )

    val targetDisplayWeight = when {
        isShort && state.isScientificExpanded -> 0.21f
        isShort -> 0.28f
        state.isScientificExpanded -> 0.25f
        else -> 0.35f
    }
    val displayWeight by animateFloatAsState(
        targetValue = targetDisplayWeight,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "calc_display_weight",
    )
    val safeDisplayWeight = displayWeight.coerceIn(0.15f, 0.50f)

    val keypadHorizontalPad = when {
        isExpandedPortrait -> 24.dp
        isNarrow -> 10.dp
        else -> 14.dp
    }
    val keypadVerticalPad = if (isShort) 6.dp else 10.dp

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Expressive 28dp bottom-rounded display surface
        DisplaySurface(
            state = state,
            isSideBySide = false,
            availableWidth = maxWidth,
            availableHeight = (maxHeight * safeDisplayWeight).coerceAtLeast(0.dp),
            isShortWindow = isShort,
            canPaste = canPaste,
            modifier = Modifier
                .fillMaxWidth()
                .weight(safeDisplayWeight),
            onDirectTextChange = controller::onDirectTextChange,
            onToggleAngleMode = controller::onToggleAngleMode,
            onToggleInverse = controller::onToggleInverse,
            onMemoryRecall = controller::onMemoryRecall,
            onMemoryClear = onClearMemoryBadge,
            onOpenHistory = onOpenHistory,
            onOpenUnitConverter = onOpenUnitConverter,
            onPaste = onPaste,
            onToggleScientific = controller::onToggleScientificExpanded,
            onCycleTheme = onCycleTheme,
            onCopyText = onCopyText,
            onShowRmbUppercase = onShowRmbUppercase,
        )

        // Keypad container (centered max width on portrait foldables/tablets)
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .weight(1f - safeDisplayWeight)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding()
                .padding(horizontal = keypadHorizontalPad, vertical = keypadVerticalPad),
            verticalArrangement = Arrangement.spacedBy(keyMetrics.spacing),
        ) {
            // Quick scientific row + spring-animated expandable scientific panel
            QuickScientificStrip(
                state = state,
                controller = controller,
                metrics = keyMetrics,
            )

            AnimatedVisibility(
                visible = state.isScientificExpanded,
                enter = expandVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                ) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                ) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                ExpandedScientificGrid(
                    state = state,
                    controller = controller,
                    metrics = keyMetrics,
                )
            }

            // Standard 5x4 expressive keypad
            StandardKeypad(
                controller = controller,
                metrics = keyMetrics,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

/**
 * Clean side-by-side landscape / foldable / tablet layout:
 * Display panel on the left (full height) + integrated scientific & basic keypad on the right
 * so keys stay tall, balanced, and unclipped even on short landscape phones or split-screen.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SideBySideWideLayout(
    state: CalculatorUiState,
    controller: CalculatorController,
    maxWidth: Dp,
    maxHeight: Dp,
    includeScientificColumn: Boolean,
    canPaste: Boolean,
    onOpenHistory: () -> Unit,
    onOpenUnitConverter: () -> Unit,
    onPaste: () -> Unit,
    onCycleTheme: () -> Unit,
    onCopyText: (String) -> Unit,
    onShowRmbUppercase: (String) -> Unit,
    onClearMemoryBadge: () -> Unit,
) {
    val displayFraction = when {
        maxWidth >= 840.dp -> 0.36f
        includeScientificColumn -> 0.33f
        else -> 0.38f
    }
    val keypadWidth = maxWidth * (1f - displayFraction)
    val keyMetrics = rememberCalcKeyMetrics(
        availableWidth = keypadWidth,
        availableHeight = maxHeight,
        isSideBySide = true,
    )
    val isShort = maxHeight < 460.dp

    Row(
        modifier = Modifier.fillMaxSize(),
    ) {
        // Left full-height expressive display panel
        DisplaySurface(
            state = state,
            isSideBySide = true,
            availableWidth = maxWidth * displayFraction,
            availableHeight = maxHeight,
            isShortWindow = isShort,
            canPaste = canPaste,
            modifier = Modifier
                .weight(displayFraction)
                .fillMaxHeight(),
            onDirectTextChange = controller::onDirectTextChange,
            onToggleAngleMode = controller::onToggleAngleMode,
            onToggleInverse = controller::onToggleInverse,
            onMemoryRecall = controller::onMemoryRecall,
            onMemoryClear = onClearMemoryBadge,
            onOpenHistory = onOpenHistory,
            onOpenUnitConverter = onOpenUnitConverter,
            onPaste = onPaste,
            onToggleScientific = if (includeScientificColumn) null else controller::onToggleScientificExpanded,
            onCycleTheme = onCycleTheme,
            onCopyText = onCopyText,
            onShowRmbUppercase = onShowRmbUppercase,
        )

        // Right full-height keypad area
        if (includeScientificColumn) {
            Row(
                modifier = Modifier
                    .weight(1f - displayFraction)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End))
                    .padding(
                        horizontal = if (maxWidth >= 840.dp) 18.dp else 12.dp,
                        vertical = if (isShort) 8.dp else 12.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(if (maxWidth >= 840.dp) 14.dp else 10.dp),
            ) {
                LandscapeScientificPad(
                    state = state,
                    controller = controller,
                    metrics = keyMetrics,
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight(),
                )
                StandardKeypad(
                    controller = controller,
                    metrics = keyMetrics,
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f - displayFraction)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(keyMetrics.spacing),
            ) {
                QuickScientificStrip(
                    state = state,
                    controller = controller,
                    metrics = keyMetrics,
                )
                AnimatedVisibility(
                    visible = state.isScientificExpanded,
                    enter = expandVertically(
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    ) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                    exit = shrinkVertically(
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    ) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                ) {
                    ExpandedScientificGrid(
                        state = state,
                        controller = controller,
                        metrics = keyMetrics,
                    )
                }
                StandardKeypad(
                    controller = controller,
                    metrics = keyMetrics,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DisplaySurface(
    state: CalculatorUiState,
    isSideBySide: Boolean,
    availableWidth: Dp,
    availableHeight: Dp,
    isShortWindow: Boolean,
    canPaste: Boolean,
    modifier: Modifier = Modifier,
    onDirectTextChange: (String, Int, Int) -> Unit,
    onToggleAngleMode: () -> Unit,
    onToggleInverse: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryClear: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenUnitConverter: () -> Unit,
    onPaste: () -> Unit,
    onToggleScientific: (() -> Unit)?,
    onCycleTheme: () -> Unit,
    onCopyText: (String) -> Unit,
    onShowRmbUppercase: (String) -> Unit,
) {
    val previewScroll = rememberScrollState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragThresholdPx = with(density) { 48.dp.toPx() }
    val latestOnOpenHistory by rememberUpdatedState(onOpenHistory)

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

    val formattedDisplayLength = remember(state.expression) {
        MathEngine.formatExpressionForDisplay(state.expression).text.length
    }

    val primaryFontSize = computeExpressionFontSize(
        length = formattedDisplayLength,
        availableWidth = availableWidth,
        availableHeight = availableHeight,
        isSideBySide = isSideBySide,
        isScientificExpanded = state.isScientificExpanded,
        fontScale = density.fontScale,
    )

    val operatorTint = MaterialTheme.colorScheme.primary
    val mainTextColor = MaterialTheme.colorScheme.onSurface
    val visualTransformation = remember(operatorTint, mainTextColor) {
        ExpressionVisualTransformation(operatorTint, mainTextColor)
    }

    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val isChineseLocale = locale.language.equals("zh", ignoreCase = true)
    val isTraditionalChinese = isChineseLocale && (
        locale.country.equals("TW", ignoreCase = true) ||
            locale.country.equals("HK", ignoreCase = true) ||
            locale.country.equals("MO", ignoreCase = true) ||
            locale.script.equals("Hant", ignoreCase = true)
        )
    val rmbUppercase = remember(state.expression, state.isResultCommitted, state.errorKind, isChineseLocale, isTraditionalChinese) {
        if (isChineseLocale && state.isResultCommitted && state.errorKind == null && state.expression.isNotEmpty()) {
            MathEngine.toChineseUppercaseAmount(state.expression, traditional = isTraditionalChinese)
        } else {
            null
        }
    }

    val isUltraNarrowTopBar = availableWidth < 360.dp
    val iconButtonSize = when {
        availableWidth < 280.dp -> 28.dp
        isSideBySide || isShortWindow || isUltraNarrowTopBar -> 34.dp
        else -> 38.dp
    }
    val surfaceShape = if (isSideBySide) {
        RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    } else {
        RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    }

    val showLastExpression = state.isResultCommitted &&
        state.lastExpression.isNotEmpty() &&
        (!isShortWindow || (isSideBySide && availableHeight >= 300.dp))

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
        shape = surfaceShape,
        color = MaterialTheme.colorScheme.surfaceBright,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .then(
                    if (isSideBySide) {
                        Modifier
                            .navigationBarsPadding()
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Start))
                    } else {
                        Modifier
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    },
                )
                .padding(
                    horizontal = if (availableWidth < 360.dp) 12.dp else 18.dp,
                    vertical = when {
                        isSideBySide -> 10.dp
                        isShortWindow -> 4.dp
                        state.isScientificExpanded -> 6.dp
                        else -> 10.dp
                    },
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: DEG/RAD + INV + M pill badges + Paste / Converter / History / Scientific / Theme
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    CalcPressSurface(
                        onClick = onToggleAngleMode,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        pressedScale = 0.92f,
                    ) {
                        Text(
                            text = if (state.angleMode == AngleMode.DEG) {
                                stringResource(R.string.mode_deg)
                            } else {
                                stringResource(R.string.mode_rad)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = if (isUltraNarrowTopBar) 9.dp else 11.dp, vertical = 4.dp),
                        )
                    }

                    AnimatedVisibility(
                        visible = state.isInverseMode,
                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                    ) {
                        CalcPressSurface(
                            onClick = onToggleInverse,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            pressedScale = 0.92f,
                        ) {
                            Text(
                                text = stringResource(
                                    if (isUltraNarrowTopBar) R.string.mode_inv_compact else R.string.mode_inv,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = state.hasMemory,
                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                    ) {
                        val memRecallDesc = stringResource(R.string.desc_memory_recall)
                        val memClearDesc = stringResource(R.string.desc_memory_clear)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .semantics { contentDescription = memRecallDesc }
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = MaterialTheme.colorScheme.onPrimaryContainer),
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMemoryRecall()
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onMemoryClear()
                                    },
                                )
                                .padding(start = 9.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.memory_badge),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true),
                                        role = Role.Button,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onMemoryClear()
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = memClearDesc,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isUltraNarrowTopBar) 2.dp else 3.dp),
                ) {
                    AnimatedVisibility(
                        visible = canPaste,
                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPaste()
                            },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.size(iconButtonSize),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.paste),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenUnitConverter()
                        },
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.size(iconButtonSize),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.unit_converter),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenHistory()
                        },
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.size(iconButtonSize),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.history_title),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    if (onToggleScientific != null) {
                        val sciContainer by animateColorAsState(
                            targetValue = if (state.isScientificExpanded) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "sci_icon_bg",
                        )
                        val sciTint by animateColorAsState(
                            targetValue = if (state.isScientificExpanded) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "sci_icon_tint",
                        )
                        FilledTonalIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleScientific()
                            },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = sciContainer,
                                contentColor = sciTint,
                            ),
                            modifier = Modifier.size(iconButtonSize),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Functions,
                                contentDescription = stringResource(R.string.toggle_scientific),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    val themeIcon = when (state.themePreference) {
                        ThemePreference.SYSTEM -> Icons.Rounded.BrightnessAuto
                        ThemePreference.LIGHT -> Icons.Rounded.LightMode
                        ThemePreference.DARK -> Icons.Rounded.DarkMode
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleTheme()
                        },
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.size(iconButtonSize),
                    ) {
                        Icon(
                            imageVector = themeIcon,
                            contentDescription = stringResource(R.string.toggle_theme),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Expression + Result area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Bottom,
            ) {
                // Previous expression subtitle when result was just committed
                if (showLastExpression) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${state.lastExpression} =",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (isShortWindow) 13.sp else if (state.isScientificExpanded || isSideBySide) 14.sp else 16.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }

                // Cursor-editable expression / committed result field (soft keyboard always suppressed)
                val baseExprTypography = if (state.isResultCommitted) {
                    MaterialTheme.typography.displayLargeEmphasized
                } else {
                    MaterialTheme.typography.displayLarge
                }
                val exprTextStyle = baseExprTypography.copy(
                    fontSize = primaryFontSize,
                    lineHeight = primaryFontSize * 1.12f,
                    color = mainTextColor,
                    textAlign = TextAlign.End,
                )
                val textFieldValue = TextFieldValue(
                    text = state.expression,
                    selection = TextRange(
                        state.cursorStart.coerceIn(0, state.expression.length),
                        state.cursorEnd.coerceIn(0, state.expression.length),
                    ),
                )
                val cursorColor = if (state.isResultCommitted) Color.Transparent else MaterialTheme.colorScheme.primary

                InterceptPlatformTextInput(interceptor = NoSoftKeyboardInterceptor) {
                    CompositionLocalProvider(
                        LocalSoftwareKeyboardController provides NoOpSoftwareKeyboardController,
                        LocalLayoutDirection provides LayoutDirection.Ltr,
                    ) {
                        BasicTextField(
                            value = textFieldValue,
                            onValueChange = { tfv ->
                                onDirectTextChange(tfv.text, tfv.selection.start, tfv.selection.end)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = exprTextStyle,
                            singleLine = true,
                            visualTransformation = visualTransformation,
                            cursorBrush = SolidColor(cursorColor),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    if (state.expression.isEmpty()) {
                                        Text(
                                            text = "0",
                                            style = exprTextStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = TextAlign.End,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isShortWindow) 2.dp else if (state.isScientificExpanded) 3.dp else 6.dp))

                // Live preview, localized error, OR explicit result Copy / RMB uppercase chips
                val secondaryHeight = when {
                    isShortWindow -> 26.dp
                    isSideBySide -> 30.dp
                    state.isScientificExpanded -> 30.dp
                    else -> 36.dp
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(secondaryHeight),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    when {
                        errorText != null -> {
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = if (isShortWindow || isSideBySide) 16.sp else 20.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        state.previewResult.isNotEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCopyText(state.previewResult)
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onCopyText(state.previewResult)
                                        },
                                    ),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = state.previewResult,
                                        modifier = Modifier.horizontalScroll(previewScroll),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontSize = when {
                                                isShortWindow -> 18.sp
                                                isSideBySide -> 20.sp
                                                state.isScientificExpanded -> 22.sp
                                                else -> 26.sp
                                            },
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
                        state.isResultCommitted && state.expression.isNotEmpty() -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (rmbUppercase != null) {
                                    FilledTonalButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onShowRmbUppercase(rmbUppercase)
                                        },
                                        shapes = ButtonDefaults.shapes(),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier.height(secondaryHeight),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CurrencyYuan,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.rmb_uppercase_chip),
                                            style = MaterialTheme.typography.labelLargeEmphasized.copy(fontSize = 12.sp),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCopyText(state.expression)
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.height(secondaryHeight),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.copy_result),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.copy_short),
                                        style = MaterialTheme.typography.labelLargeEmphasized.copy(fontSize = 12.sp),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtle bottom pull-handle hint for history sheet in portrait when not cramped
                if (!isSideBySide && !isShortWindow) {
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
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenHistory()
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickScientificStrip(
    state: CalculatorUiState,
    controller: CalculatorController,
    metrics: CalcKeyMetrics,
) {
    val expandRotation by animateFloatAsState(
        targetValue = if (state.isScientificExpanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "sci_chevron_rot",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(metrics.sciStripHeight),
        horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressiveKey(
            label = "+/−",
            contentDesc = stringResource(R.string.desc_toggle_sign),
            role = KeyRole.SCIENTIFIC,
            fontSize = metrics.sciSmallFontSize,
            restCorner = metrics.sciRestCorner,
            pressedCorner = metrics.sciPressedCorner,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = controller::onToggleSign,
        )
        val inv = state.isInverseMode
        ExpressiveKey(
            label = if (inv) "∛" else "√",
            contentDesc = if (inv) stringResource(R.string.desc_cbrt) else null,
            role = KeyRole.SCIENTIFIC,
            fontSize = metrics.sciFontSize,
            restCorner = metrics.sciRestCorner,
            pressedCorner = metrics.sciPressedCorner,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = { if (inv) controller.onInsertCbrt() else controller.onFunction("√(") },
        )
        ExpressiveKey(
            label = if (inv) "Ans" else "π",
            contentDesc = if (inv) stringResource(R.string.desc_ans) else null,
            role = KeyRole.SCIENTIFIC,
            fontSize = if (inv) metrics.sciSmallFontSize else metrics.sciFontSize,
            restCorner = metrics.sciRestCorner,
            pressedCorner = metrics.sciPressedCorner,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = { if (inv) controller.onInsertAns() else controller.onConstant("π") },
        )
        ExpressiveKey(
            label = "^",
            role = KeyRole.SCIENTIFIC,
            fontSize = metrics.sciFontSize,
            restCorner = metrics.sciRestCorner,
            pressedCorner = metrics.sciPressedCorner,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = { controller.onOperator("^") },
        )
        ExpressiveKey(
            label = "!",
            role = KeyRole.SCIENTIFIC,
            fontSize = metrics.sciFontSize,
            restCorner = metrics.sciRestCorner,
            pressedCorner = metrics.sciPressedCorner,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = controller::onFactorial,
        )
        ExpressiveIconKey(
            icon = Icons.Rounded.ExpandMore,
            contentDescription = stringResource(
                if (state.isScientificExpanded) R.string.desc_collapse_sci else R.string.desc_expand_sci,
            ),
            role = if (state.isScientificExpanded) KeyRole.SCIENTIFIC_ACTIVE else KeyRole.SCIENTIFIC,
            restCorner = metrics.sciRestCorner,
            pressedCorner = metrics.sciPressedCorner,
            iconSize = metrics.iconSize,
            iconRotationDegrees = expandRotation,
            modifier = Modifier
                .width(if (metrics.sciStripHeight < 38.dp) 40.dp else 46.dp)
                .fillMaxHeight(),
            onClick = controller::onToggleScientificExpanded,
        )
    }
}

@Composable
private fun ExpandedScientificGrid(
    state: CalculatorUiState,
    controller: CalculatorController,
    metrics: CalcKeyMetrics,
) {
    val inv = state.isInverseMode
    val angleLabel = stringResource(
        if (state.angleMode == AngleMode.DEG) R.string.mode_deg else R.string.mode_rad,
    )
    val invLabel = stringResource(
        if (metrics.useCompactInvLabel) R.string.mode_inv_compact else R.string.mode_inv,
    )
    val invFontSize = if (invLabel.length >= 3) metrics.sciSmallFontSize * 0.88f else metrics.sciSmallFontSize
    val memRowHeight = (metrics.sciStripHeight * 0.82f).coerceAtLeast(28.dp)
    val memCorner = (memRowHeight / 2f).coerceAtMost(metrics.sciRestCorner)
    val memFontSize = metrics.sciSmallFontSize * 0.9f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(metrics.spacing),
    ) {
        // Slim memory row: MC, MR, M+, M-
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(memRowHeight),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = "MC",
                contentDesc = stringResource(R.string.desc_memory_clear),
                role = KeyRole.SCIENTIFIC,
                fontSize = memFontSize,
                restCorner = memCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onMemoryClear,
            )
            ExpressiveKey(
                label = "MR",
                contentDesc = stringResource(R.string.desc_memory_recall),
                role = if (state.hasMemory) KeyRole.SCIENTIFIC_ACTIVE else KeyRole.SCIENTIFIC,
                fontSize = memFontSize,
                restCorner = memCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onMemoryRecall,
            )
            ExpressiveKey(
                label = "M+",
                contentDesc = stringResource(R.string.desc_memory_add),
                role = KeyRole.SCIENTIFIC,
                fontSize = memFontSize,
                restCorner = memCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onMemoryAdd() },
            )
            ExpressiveKey(
                label = "M−",
                contentDesc = stringResource(R.string.desc_memory_subtract),
                role = KeyRole.SCIENTIFIC,
                fontSize = memFontSize,
                restCorner = memCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onMemorySubtract() },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(metrics.sciStripHeight),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = angleLabel,
                role = KeyRole.SCIENTIFIC_ACTIVE,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onToggleAngleMode,
            )
            ExpressiveKey(
                label = if (inv) "sin⁻¹" else "sin",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "sin⁻¹(" else "sin(") },
            )
            ExpressiveKey(
                label = if (inv) "cos⁻¹" else "cos",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "cos⁻¹(" else "cos(") },
            )
            ExpressiveKey(
                label = if (inv) "tan⁻¹" else "tan",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "tan⁻¹(" else "tan(") },
            )
            ExpressiveKey(
                label = invLabel,
                contentDesc = stringResource(R.string.mode_inv),
                role = if (inv) KeyRole.SCIENTIFIC_ACTIVE else KeyRole.SCIENTIFIC,
                fontSize = invFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onToggleInverse,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(metrics.sciStripHeight),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = if (inv) "EE" else "e",
                contentDesc = if (inv) stringResource(R.string.desc_sci_exp) else null,
                role = KeyRole.SCIENTIFIC,
                fontSize = if (inv) metrics.sciSmallFontSize else metrics.sciFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { if (inv) controller.onInsertSciExp() else controller.onConstant("e") },
            )
            ExpressiveKey(
                label = if (inv) "eˣ" else "ln",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "e^(" else "ln(") },
            )
            ExpressiveKey(
                label = if (inv) "10ˣ" else "log",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "10^(" else "log(") },
            )
            ExpressiveKey(
                label = if (inv) "1/x" else "x²",
                contentDesc = if (inv) stringResource(R.string.desc_reciprocal) else null,
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { if (inv) controller.onReciprocal() else controller.onSquare() },
            )
            ExpressiveKey(
                label = "abs",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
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
    metrics: CalcKeyMetrics,
    modifier: Modifier = Modifier,
) {
    val inv = state.isInverseMode
    val angleLabel = stringResource(
        if (state.angleMode == AngleMode.DEG) R.string.mode_deg else R.string.mode_rad,
    )
    val invLabel = stringResource(
        if (metrics.useCompactInvLabel) R.string.mode_inv_compact else R.string.mode_inv,
    )
    val invFontSize = if (invLabel.length >= 3) metrics.sciSmallFontSize * 0.86f else metrics.sciSmallFontSize
    val memFontSize = metrics.sciSmallFontSize * 0.86f

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(metrics.spacing),
    ) {
        // Slim memory row: MC, MR, M+, M-
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.74f),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = "MC",
                contentDesc = stringResource(R.string.desc_memory_clear),
                role = KeyRole.SCIENTIFIC,
                fontSize = memFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onMemoryClear,
            )
            ExpressiveKey(
                label = "MR",
                contentDesc = stringResource(R.string.desc_memory_recall),
                role = if (state.hasMemory) KeyRole.SCIENTIFIC_ACTIVE else KeyRole.SCIENTIFIC,
                fontSize = memFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onMemoryRecall,
            )
            ExpressiveKey(
                label = "M+",
                contentDesc = stringResource(R.string.desc_memory_add),
                role = KeyRole.SCIENTIFIC,
                fontSize = memFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onMemoryAdd() },
            )
            ExpressiveKey(
                label = "M−",
                contentDesc = stringResource(R.string.desc_memory_subtract),
                role = KeyRole.SCIENTIFIC,
                fontSize = memFontSize,
                restCorner = metrics.sciRestCorner,
                pressedCorner = metrics.sciPressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onMemorySubtract() },
            )
        }

        // Row 1: DEG/RAD, INV, abs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = angleLabel,
                role = KeyRole.SCIENTIFIC_ACTIVE,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onToggleAngleMode,
            )
            ExpressiveKey(
                label = invLabel,
                contentDesc = stringResource(R.string.mode_inv),
                role = if (inv) KeyRole.SCIENTIFIC_ACTIVE else KeyRole.SCIENTIFIC,
                fontSize = invFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onToggleInverse,
            )
            ExpressiveKey(
                label = "abs",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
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
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = if (inv) "sin⁻¹" else "sin",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "sin⁻¹(" else "sin(") },
            )
            ExpressiveKey(
                label = if (inv) "cos⁻¹" else "cos",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "cos⁻¹(" else "cos(") },
            )
            ExpressiveKey(
                label = if (inv) "tan⁻¹" else "tan",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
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
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = if (inv) "eˣ" else "ln",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "e^(" else "ln(") },
            )
            ExpressiveKey(
                label = if (inv) "10ˣ" else "log",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onFunction(if (inv) "10^(" else "log(") },
            )
            ExpressiveKey(
                label = if (inv) "1/x" else "x²",
                contentDesc = if (inv) stringResource(R.string.desc_reciprocal) else null,
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { if (inv) controller.onReciprocal() else controller.onSquare() },
            )
        }

        // Row 4: √/∛, ^, !
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = if (inv) "∛" else "√",
                contentDesc = if (inv) stringResource(R.string.desc_cbrt) else null,
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { if (inv) controller.onInsertCbrt() else controller.onFunction("√(") },
            )
            ExpressiveKey(
                label = "^",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onOperator("^") },
            )
            ExpressiveKey(
                label = "!",
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onFactorial,
            )
        }

        // Row 5: π/Ans, e/EE, +/−
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = if (inv) "Ans" else "π",
                contentDesc = if (inv) stringResource(R.string.desc_ans) else null,
                role = KeyRole.SCIENTIFIC,
                fontSize = if (inv) metrics.sciSmallFontSize else metrics.sciFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { if (inv) controller.onInsertAns() else controller.onConstant("π") },
            )
            ExpressiveKey(
                label = if (inv) "EE" else "e",
                contentDesc = if (inv) stringResource(R.string.desc_sci_exp) else null,
                role = KeyRole.SCIENTIFIC,
                fontSize = if (inv) metrics.sciSmallFontSize else metrics.sciFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { if (inv) controller.onInsertSciExp() else controller.onConstant("e") },
            )
            ExpressiveKey(
                label = "+/−",
                contentDesc = stringResource(R.string.desc_toggle_sign),
                role = KeyRole.SCIENTIFIC,
                fontSize = metrics.sciSmallFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onToggleSign,
            )
        }
    }
}

@Composable
private fun StandardKeypad(
    controller: CalculatorController,
    metrics: CalcKeyMetrics,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(metrics.spacing),
    ) {
        // Row 1: AC, ( ), %, ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = "AC",
                contentDesc = stringResource(R.string.desc_clear),
                role = KeyRole.CLEAR,
                fontSize = metrics.clearFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onAllClear,
            )
            ExpressiveKey(
                label = "( )",
                contentDesc = stringResource(R.string.desc_parentheses),
                role = KeyRole.OPERATOR,
                fontSize = metrics.clearFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onParenthesis,
            )
            ExpressiveKey(
                label = "%",
                contentDesc = stringResource(R.string.desc_percent),
                role = KeyRole.OPERATOR,
                fontSize = metrics.digitFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onPercent,
            )
            ExpressiveKey(
                label = "÷",
                contentDesc = stringResource(R.string.desc_divide),
                role = KeyRole.OPERATOR,
                fontSize = metrics.operatorFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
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
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            listOf("7", "8", "9").forEach { d ->
                ExpressiveKey(
                    label = d,
                    role = KeyRole.DIGIT,
                    fontSize = metrics.digitFontSize,
                    restCorner = metrics.restCorner,
                    pressedCorner = metrics.pressedCorner,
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
                fontSize = metrics.operatorFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onOperator("×") },
            )
        }

        // Row 3: 4, 5, 6, − (long-press = +/− sign toggle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            listOf("4", "5", "6").forEach { d ->
                ExpressiveKey(
                    label = d,
                    role = KeyRole.DIGIT,
                    fontSize = metrics.digitFontSize,
                    restCorner = metrics.restCorner,
                    pressedCorner = metrics.pressedCorner,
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
                fontSize = metrics.operatorFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onOperator("−") },
                onLongClick = controller::onToggleSign,
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            listOf("1", "2", "3").forEach { d ->
                ExpressiveKey(
                    label = d,
                    role = KeyRole.DIGIT,
                    fontSize = metrics.digitFontSize,
                    restCorner = metrics.restCorner,
                    pressedCorner = metrics.pressedCorner,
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
                fontSize = metrics.operatorFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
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
            horizontalArrangement = Arrangement.spacedBy(metrics.spacing),
        ) {
            ExpressiveKey(
                label = "0",
                role = KeyRole.DIGIT,
                fontSize = metrics.digitFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { controller.onDigit("0") },
            )
            ExpressiveKey(
                label = ".",
                contentDesc = stringResource(R.string.desc_decimal),
                role = KeyRole.DIGIT,
                fontSize = metrics.operatorFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = controller::onDecimal,
            )
            ExpressiveIconKey(
                icon = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = stringResource(R.string.desc_backspace),
                role = KeyRole.BACKSPACE,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
                iconSize = metrics.iconSize,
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
                fontSize = metrics.equalsFontSize,
                restCorner = metrics.restCorner,
                pressedCorner = metrics.pressedCorner,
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
        KeyRole.DIGIT -> cs.surfaceBright to cs.onSurface
        KeyRole.OPERATOR -> cs.secondaryContainer to cs.onSecondaryContainer
        KeyRole.CLEAR -> cs.tertiaryContainer to cs.onTertiaryContainer
        KeyRole.BACKSPACE -> cs.surfaceContainerHighest to cs.onSurfaceVariant
        KeyRole.EQUALS -> cs.primary to cs.onPrimary
        KeyRole.SCIENTIFIC -> cs.surfaceContainerHigh to cs.onSurface
        KeyRole.SCIENTIFIC_ACTIVE -> cs.tertiaryContainer to cs.onTertiaryContainer
    }
}

/**
 * Authentic Material 3 Expressive calculator key with dynamic corner-morphing
 * (pill -> squircle on press), spring press scale (0.93f),
 * bounded ripple, and crisp tactile haptic feedback.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveKey(
    label: String,
    role: KeyRole,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    restCorner: Dp = 32.dp,
    pressedCorner: Dp = 16.dp,
    contentDesc: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) pressedCorner else restCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "key_corner",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "key_scale",
    )

    val (targetBg, targetFg) = keyColors(role)
    val containerColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "key_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = targetFg,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "key_fg",
    )
    val shape = RoundedCornerShape(cornerRadius.coerceAtLeast(0.dp))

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
                indication = ripple(bounded = true, color = contentColor),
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveIconKey(
    icon: ImageVector,
    contentDescription: String,
    role: KeyRole,
    modifier: Modifier = Modifier,
    restCorner: Dp = 32.dp,
    pressedCorner: Dp = 16.dp,
    iconSize: Dp = 24.dp,
    iconRotationDegrees: Float = 0f,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) pressedCorner else restCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "icon_key_corner",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "icon_key_scale",
    )

    val (targetBg, targetFg) = keyColors(role)
    val containerColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "icon_key_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = targetFg,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "icon_key_fg",
    )
    val shape = RoundedCornerShape(cornerRadius.coerceAtLeast(0.dp))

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
                indication = ripple(bounded = true, color = contentColor),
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
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    rotationZ = iconRotationDegrees
                },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CalcPressSurface(
    onClick: () -> Unit,
    shape: Shape,
    color: Color,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    pressedScale: Float = 0.93f,
    hapticType: HapticFeedbackType = HapticFeedbackType.TextHandleMove,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "calc_press_scale",
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(hapticType)
            onClick()
        },
        interactionSource = interactionSource,
        shape = shape,
        color = color,
        contentColor = contentColor,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HistorySheetContent(
    entries: List<HistoryEntry>,
    snackbarHostState: SnackbarHostState,
    onSelectExpression: (String) -> Unit,
    onSelectResult: (String) -> Unit,
    onCopyResult: (String) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onRequestClearAll: () -> Unit,
) {
    val dateFormatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val haptic = LocalHapticFeedback.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val listMaxHeight = (screenHeightDp * 0.55f).dp.coerceIn(180.dp, 420.dp)

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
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
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (entries.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRequestClearAll()
                        },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.history_clear),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (entries.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = MaterialShapes.Cookie7Sided.toShape(),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(72.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.history_empty),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.history_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = listMaxHeight),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                ) {
                    itemsIndexed(entries, key = { _, it -> it.id }) { index, entry ->
                        SegmentedListItem(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectResult(entry.result)
                            },
                            shapes = ListItemDefaults.segmentedShapes(index = index, count = entries.size),
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = MaterialTheme.colorScheme.surfaceBright,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCopyResult(entry.result)
                                            },
                                            shapes = IconButtonDefaults.shapes(),
                                            colors = IconButtonDefaults.iconButtonColors(
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = stringResource(R.string.copy_result),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onDeleteEntry(entry.id)
                                            },
                                            shapes = IconButtonDefaults.shapes(),
                                            colors = IconButtonDefaults.iconButtonColors(
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.delete_item),
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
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
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(bounded = true),
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSelectExpression(entry.expression)
                                                },
                                            )
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "= ${entry.result}",
                                        style = MaterialTheme.typography.headlineSmallEmphasized.copy(
                                            fontSize = 24.sp,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(bounded = true),
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSelectResult(entry.result)
                                                },
                                            )
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Local SnackbarHost inside the BottomSheet so copy / delete / clear feedback is never occluded
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

private fun computeExpressionFontSize(
    length: Int,
    availableWidth: Dp,
    availableHeight: Dp,
    isSideBySide: Boolean,
    isScientificExpanded: Boolean,
    fontScale: Float,
): TextUnit {
    val dampen = if (fontScale > 1.2f) 0.86f else 1f
    val baseSp = when {
        isSideBySide -> {
            val compactPanel = availableWidth < 260.dp || availableHeight < 380.dp
            when {
                compactPanel && length <= 8 -> 34f
                compactPanel && length <= 14 -> 26f
                compactPanel -> 20f
                length <= 8 -> 44f
                length <= 14 -> 34f
                length <= 20 -> 26f
                else -> 22f
            }
        }
        availableHeight < 140.dp -> {
            when {
                length <= 10 -> 32f
                length <= 16 -> 26f
                else -> 20f
            }
        }
        availableWidth < 360.dp -> {
            when {
                isScientificExpanded && length <= 10 -> 36f
                isScientificExpanded -> 28f
                length <= 8 -> 46f
                length <= 12 -> 38f
                length <= 16 -> 32f
                else -> 26f
            }
        }
        isScientificExpanded -> {
            when {
                length <= 10 -> 44f
                length <= 15 -> 36f
                else -> 28f
            }
        }
        else -> {
            when {
                length <= 8 -> 58f
                length <= 12 -> 48f
                length <= 16 -> 38f
                else -> 32f
            }
        }
    }
    return (baseSp * dampen).coerceAtLeast(18f).sp
}

@Composable
private fun categoryLabel(category: UnitCategory): String = when (category) {
    UnitCategory.LENGTH -> stringResource(R.string.unit_cat_length)
    UnitCategory.AREA -> stringResource(R.string.unit_cat_area)
    UnitCategory.WEIGHT -> stringResource(R.string.unit_cat_weight)
    UnitCategory.TEMPERATURE -> stringResource(R.string.unit_cat_temperature)
    UnitCategory.VOLUME -> stringResource(R.string.unit_cat_volume)
    UnitCategory.DATA -> stringResource(R.string.unit_cat_data)
    UnitCategory.SPEED -> stringResource(R.string.unit_cat_speed)
}

@Composable
private fun unitDisplaySymbol(unit: ConversionUnit): String = when (unit.id) {
    "li" -> stringResource(R.string.unit_sym_li)
    "chi" -> stringResource(R.string.unit_sym_chi)
    "ha" -> stringResource(R.string.unit_sym_ha)
    "mu" -> stringResource(R.string.unit_sym_mu)
    "jin" -> stringResource(R.string.unit_sym_jin)
    "liang" -> stringResource(R.string.unit_sym_liang)
    "kn" -> stringResource(R.string.unit_sym_knot)
    else -> unit.symbol
}

@Composable
private fun unitDisplayName(unit: ConversionUnit): String = when (unit.id) {
    "km" -> stringResource(R.string.unit_km)
    "m" -> stringResource(R.string.unit_m)
    "cm" -> stringResource(R.string.unit_cm)
    "mm" -> stringResource(R.string.unit_mm)
    "mi" -> stringResource(R.string.unit_mi)
    "ft" -> stringResource(R.string.unit_ft)
    "in" -> stringResource(R.string.unit_in)
    "li" -> stringResource(R.string.unit_li)
    "chi" -> stringResource(R.string.unit_chi)
    "sq_km" -> stringResource(R.string.unit_sq_km)
    "sq_m" -> stringResource(R.string.unit_sq_m)
    "sq_cm" -> stringResource(R.string.unit_sq_cm)
    "ha" -> stringResource(R.string.unit_hectare)
    "mu" -> stringResource(R.string.unit_mu)
    "sq_ft" -> stringResource(R.string.unit_sq_ft)
    "t" -> stringResource(R.string.unit_tonne)
    "kg" -> stringResource(R.string.unit_kg)
    "g" -> stringResource(R.string.unit_g)
    "mg" -> stringResource(R.string.unit_mg)
    "jin" -> stringResource(R.string.unit_jin)
    "liang" -> stringResource(R.string.unit_liang)
    "lb" -> stringResource(R.string.unit_lb)
    "oz" -> stringResource(R.string.unit_oz)
    "c" -> stringResource(R.string.unit_celsius)
    "f" -> stringResource(R.string.unit_fahrenheit)
    "k" -> stringResource(R.string.unit_kelvin)
    "cu_m" -> stringResource(R.string.unit_cu_m)
    "l" -> stringResource(R.string.unit_liter)
    "ml" -> stringResource(R.string.unit_ml)
    "gal" -> stringResource(R.string.unit_gal_us)
    "tb" -> stringResource(R.string.unit_tb)
    "gb" -> stringResource(R.string.unit_gb)
    "mb" -> stringResource(R.string.unit_mb)
    "kb" -> stringResource(R.string.unit_kb)
    "b" -> stringResource(R.string.unit_byte)
    "kmh" -> stringResource(R.string.unit_kmh)
    "ms" -> stringResource(R.string.unit_ms)
    "mph" -> stringResource(R.string.unit_mph)
    "kn" -> stringResource(R.string.unit_knot)
    else -> unit.symbol
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UnitConverterSheetContent(
    initialInput: String,
    snackbarHostState: SnackbarHostState,
    onCopyResult: (String) -> Unit,
    onUseResult: (String) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var categoryOrdinal by rememberSaveable { mutableIntStateOf(UnitCategory.LENGTH.ordinal) }
    val category = UnitCategory.entries[categoryOrdinal.coerceIn(0, UnitCategory.entries.lastIndex)]
    val units = remember(category) { UnitConverter.unitsFor(category) }

    var fromIndex by rememberSaveable(categoryOrdinal) { mutableIntStateOf(category.defaultFromIndex) }
    var toIndex by rememberSaveable(categoryOrdinal) { mutableIntStateOf(category.defaultToIndex) }
    val safeFromIdx = fromIndex.coerceIn(0, units.lastIndex)
    val safeToIdx = toIndex.coerceIn(0, units.lastIndex)
    val fromUnit = units[safeFromIdx]
    val toUnit = units[safeToIdx]

    var rawInput by rememberSaveable(initialInput) {
        val cleaned = initialInput.trim().replace(",", "").replace('−', '-')
        mutableStateOf(if (!category.allowsNegative && cleaned.startsWith("-")) cleaned.drop(1).ifEmpty { "1" } else cleaned.ifEmpty { "1" })
    }
    var isSeedValue by rememberSaveable(initialInput) { mutableStateOf(true) }
    var swapToggle by remember { mutableStateOf(false) }
    val swapRotation by animateFloatAsState(
        targetValue = if (swapToggle) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "unit_swap_rot",
    )

    val formattedInput = remember(rawInput) {
        if (rawInput.isEmpty()) "0" else MathEngine.formatExpressionForDisplay(rawInput.replace('-', '−')).text
    }
    val convertedResult = remember(rawInput, category, fromUnit, toUnit) {
        UnitConverter.convert(rawInput, category, fromUnit, toUnit)
    }
    val hasValidResult = !convertedResult.isNullOrEmpty()

    val inputScroll = rememberScrollState()
    val outputScroll = rememberScrollState()
    val categoryScroll = rememberScrollState()
    LaunchedEffect(formattedInput) { inputScroll.scrollTo(inputScroll.maxValue) }
    LaunchedEffect(convertedResult) { outputScroll.scrollTo(outputScroll.maxValue) }

    fun appendDigits(digits: String) {
        if (isSeedValue) {
            rawInput = if (digits == "00") "0" else digits
            isSeedValue = false
            return
        }
        if (rawInput.length >= 18) return
        val updated = when {
            rawInput == "0" -> if (digits == "00") "0" else digits
            rawInput == "-0" -> if (digits == "00") "-0" else "-$digits"
            rawInput == "-" -> if (digits == "00") "-0" else "-$digits"
            else -> rawInput + digits
        }
        rawInput = updated
    }

    fun appendDot() {
        if (isSeedValue) {
            rawInput = "0."
            isSeedValue = false
            return
        }
        if (rawInput.contains('.') || rawInput.contains('E')) return
        rawInput = when {
            rawInput.isEmpty() -> "0."
            rawInput == "-" -> "-0."
            else -> "$rawInput."
        }
    }

    fun backspaceInput() {
        isSeedValue = false
        if (rawInput.isEmpty()) return
        var next = rawInput.dropLast(1)
        if (next.endsWith("E-") || next.endsWith("E+")) next = next.dropLast(2)
        else if (next.endsWith("E")) next = next.dropLast(1)
        rawInput = if (next == "-") "" else next
    }

    fun clearInput() {
        isSeedValue = false
        rawInput = ""
    }

    fun toggleNegative() {
        if (!category.allowsNegative) return
        isSeedValue = false
        rawInput = when {
            rawInput.isEmpty() || rawInput == "0" -> "-"
            rawInput.startsWith("-") -> rawInput.drop(1)
            else -> "-$rawInput"
        }
    }

    fun swapUnits() {
        swapToggle = !swapToggle
        val prevFrom = safeFromIdx
        fromIndex = safeToIdx
        toIndex = prevFrom
    }

    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val keyRowHeight = if (screenHeightDp < 620) 38.dp else 44.dp

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.unit_converter),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // 7 scrollable connected TonalToggleButton category strip
            val categories = UnitCategory.entries
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(categoryScroll),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                categories.forEachIndexed { index, cat ->
                    val selected = cat == category
                    val itemShapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        categories.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    TonalToggleButton(
                        checked = selected,
                        onCheckedChange = { isChecked ->
                            if (isChecked) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                categoryOrdinal = cat.ordinal
                                if (!cat.allowsNegative && rawInput.startsWith("-")) {
                                    rawInput = rawInput.drop(1)
                                }
                            }
                        },
                        shapes = itemShapes,
                        colors = ToggleButtonDefaults.filledTonalToggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceBright,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = categoryLabel(cat),
                            style = if (selected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // Conversion card: Source -> Swap -> Target
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceBright,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Source row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UnitDropdownSelector(
                            selectedUnit = fromUnit,
                            units = units,
                            onSelectIndex = { fromIndex = it },
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = formattedInput,
                                    modifier = Modifier.horizontalScroll(inputScroll),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (rawInput.isEmpty()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                    }

                    // Divider with centered Swap button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        )
                        FilledTonalIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                swapUnits()
                            },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = stringResource(R.string.unit_swap),
                                modifier = Modifier
                                    .size(19.dp)
                                    .graphicsLayer { rotationZ = swapRotation },
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        )
                    }

                    // Target row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UnitDropdownSelector(
                            selectedUnit = toUnit,
                            units = units,
                            onSelectIndex = { toIndex = it },
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            val displayOut = when {
                                convertedResult == null -> stringResource(R.string.error_overflow)
                                convertedResult.isEmpty() -> "0"
                                else -> convertedResult
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = displayOut,
                                    modifier = Modifier.horizontalScroll(outputScroll),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = if (convertedResult == null) 18.sp else 26.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = if (convertedResult == null) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                    }
                }
            }

            // Action buttons: Copy result + Use in calculator
            val validResult = convertedResult?.takeIf { it.isNotEmpty() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        validResult?.let {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCopyResult(it)
                        }
                    },
                    enabled = hasValidResult,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.copy_result),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = {
                        validResult?.let {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onUseResult(it)
                        }
                    },
                    enabled = hasValidResult,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.unit_use_in_calc),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Built-in compact 4x4 numeric keypad
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyRowHeight),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("7", "8", "9").forEach { d ->
                        ExpressiveKey(
                            label = d,
                            role = KeyRole.DIGIT,
                            fontSize = 20.sp,
                            restCorner = 18.dp,
                            pressedCorner = 10.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { appendDigits(d) },
                        )
                    }
                    ExpressiveIconKey(
                        icon = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = stringResource(R.string.desc_backspace),
                        role = KeyRole.BACKSPACE,
                        restCorner = 18.dp,
                        pressedCorner = 10.dp,
                        iconSize = 20.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = ::backspaceInput,
                        onLongClick = ::clearInput,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyRowHeight),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("4", "5", "6").forEach { d ->
                        ExpressiveKey(
                            label = d,
                            role = KeyRole.DIGIT,
                            fontSize = 20.sp,
                            restCorner = 18.dp,
                            pressedCorner = 10.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { appendDigits(d) },
                        )
                    }
                    ExpressiveKey(
                        label = "C",
                        contentDesc = stringResource(R.string.desc_clear),
                        role = KeyRole.CLEAR,
                        fontSize = 18.sp,
                        restCorner = 18.dp,
                        pressedCorner = 10.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = ::clearInput,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyRowHeight),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("1", "2", "3").forEach { d ->
                        ExpressiveKey(
                            label = d,
                            role = KeyRole.DIGIT,
                            fontSize = 20.sp,
                            restCorner = 18.dp,
                            pressedCorner = 10.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { appendDigits(d) },
                        )
                    }
                    ExpressiveKey(
                        label = "+/−",
                        contentDesc = stringResource(R.string.desc_toggle_sign),
                        role = if (category.allowsNegative) KeyRole.OPERATOR else KeyRole.SCIENTIFIC,
                        fontSize = 16.sp,
                        restCorner = 18.dp,
                        pressedCorner = 10.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer { alpha = if (category.allowsNegative) 1f else 0.4f },
                        onClick = ::toggleNegative,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyRowHeight),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExpressiveKey(
                        label = "00",
                        role = KeyRole.DIGIT,
                        fontSize = 18.sp,
                        restCorner = 18.dp,
                        pressedCorner = 10.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { appendDigits("00") },
                    )
                    ExpressiveKey(
                        label = "0",
                        role = KeyRole.DIGIT,
                        fontSize = 20.sp,
                        restCorner = 18.dp,
                        pressedCorner = 10.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { appendDigits("0") },
                    )
                    ExpressiveKey(
                        label = ".",
                        contentDesc = stringResource(R.string.desc_decimal),
                        role = KeyRole.DIGIT,
                        fontSize = 22.sp,
                        restCorner = 18.dp,
                        pressedCorner = 10.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = ::appendDot,
                    )
                    ExpressiveIconKey(
                        icon = Icons.Rounded.SwapVert,
                        contentDescription = stringResource(R.string.unit_swap),
                        role = KeyRole.OPERATOR,
                        restCorner = 18.dp,
                        pressedCorner = 10.dp,
                        iconSize = 20.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = ::swapUnits,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun UnitDropdownSelector(
    selectedUnit: ConversionUnit,
    units: List<ConversionUnit>,
    onSelectIndex: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        CalcPressSurface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            pressedScale = 0.94f,
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = unitDisplaySymbol(selectedUnit),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    softWrap = false,
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            units.forEachIndexed { idx, unit ->
                val isSelected = unit.id == selectedUnit.id
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = unitDisplaySymbol(unit),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = unitDisplayName(unit),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onSelectIndex(idx)
                    },
                )
            }
        }
    }
}
