package com.duebook.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.DialogPanel
import com.composeunstyled.DialogProperties
import com.composeunstyled.DrawerPlacement
import com.composeunstyled.DrawerPresentation
import com.composeunstyled.DrawerSnapPoint
import com.composeunstyled.DrawerSnapPoints
import com.composeunstyled.DropdownMenuPanel
import com.composeunstyled.Overlay
import com.composeunstyled.Panel
import com.composeunstyled.Scrim
import com.composeunstyled.UnstyledButton
import com.composeunstyled.UnstyledDialog
import com.composeunstyled.UnstyledDrawer
import com.composeunstyled.UnstyledDrawerState
import com.composeunstyled.UnstyledDropdownMenu
import com.composeunstyled.Viewport
import com.duebook.app.ui.theme.DueBookDimens
import com.duebook.app.ui.theme.DueBookMotion
import com.duebook.app.ui.theme.LocalFinanceColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.flow.distinctUntilChanged

// =============================================================================
// DueBook Custom Non-Material UI Kit
// Built on Compose Unstyled + Haze Blur + Phosphor Icons + Spring Motion
// =============================================================================

/**
 * Tactile spring press-scale interaction replacing Material's default ink ripple.
 */
fun Modifier.pressBounceClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    scaleDown: Float = DueBookMotion.PRESS_SCALE,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = DueBookMotion.PressSpring,
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick
        )
}

/**
 * Soft translucent frosted-glass container powered by Haze 2.3 (with graceful fallback on API 24-30).
 */
@Composable
fun Modifier.dueBookGlass(
    hazeState: HazeState,
    showTopBorder: Boolean = false,
    showBottomBorder: Boolean = false
): Modifier {
    val finance = LocalFinanceColors.current
    val tint = finance.glassSurface
    val borderColor = finance.hairline
    val blurStyle = remember(tint) {
        HazeBlurStyle {
            blurRadius(DueBookDimens.GlassBlurRadius)
            backgroundColor(tint)
        }
    }
    return this
        .hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = blurStyle
        )
        .background(tint.copy(alpha = if (finance.isDark) 0.52f else 0.56f))
        .drawBehind {
            val stroke = 1.dp.toPx()
            if (showTopBorder) {
                drawLine(
                    color = borderColor,
                    start = Offset(0f, stroke / 2f),
                    end = Offset(size.width, stroke / 2f),
                    strokeWidth = stroke
                )
            }
            if (showBottomBorder) {
                val y = size.height - stroke / 2f
                drawLine(
                    color = borderColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = stroke
                )
            }
        }
}

enum class DueBookButtonVariant {
    Primary,
    SecondaryGold,
    Due,
    Paid,
    Destructive,
    Outline,
    Ghost
}

@Composable
fun DueBookButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: DueBookButtonVariant = DueBookButtonVariant.Primary,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    height: Dp = DueBookDimens.ButtonHeight,
    shape: Shape = RoundedCornerShape(DueBookDimens.RadiusControl),
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
    content: @Composable RowScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val finance = LocalFinanceColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !isLoading) DueBookMotion.PRESS_SCALE else 1f,
        animationSpec = DueBookMotion.PressSpring,
        label = "btn_scale"
    )

    val (bg, fg, border) = when (variant) {
        DueBookButtonVariant.Primary -> Triple(scheme.primary, scheme.onPrimary, null)
        DueBookButtonVariant.SecondaryGold -> Triple(scheme.secondaryContainer, scheme.onSecondaryContainer, BorderStroke(1.dp, scheme.secondary.copy(alpha = 0.35f)))
        DueBookButtonVariant.Due -> Triple(finance.dueActionBg, finance.onActionText, null)
        DueBookButtonVariant.Paid -> Triple(finance.paidActionBg, finance.onActionText, null)
        DueBookButtonVariant.Destructive -> Triple(finance.destructiveActionBg, finance.onActionText, null)
        DueBookButtonVariant.Outline -> Triple(scheme.surface, scheme.onSurface, BorderStroke(1.dp, scheme.outline))
        DueBookButtonVariant.Ghost -> Triple(Color.Transparent, scheme.primary, null)
    }

    val effectiveAlpha = if (enabled) 1f else 0.48f

    UnstyledButton(
        onClick = onClick,
        enabled = enabled && !isLoading,
        contentPadding = contentPadding,
        indication = null,
        interactionSource = interactionSource,
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = effectiveAlpha
            }
            .clip(shape)
            .background(bg.copy(alpha = if (variant == DueBookButtonVariant.Ghost) 0f else bg.alpha))
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = fg,
                strokeWidth = 2.dp,
                modifier = Modifier.size(DueBookDimens.IconMedium)
            )
        } else {
            CompositionLocalProvider(LocalContentColor provides fg) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

@Composable
fun DueBookIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 38.dp,
    containerColor: Color = Color.Transparent,
    border: BorderStroke? = null,
    shape: Shape = RoundedCornerShape(DueBookDimens.RadiusSmall),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = DueBookMotion.PressSpring,
        label = "icon_btn_scale"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(shape)
            .background(containerColor)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        content = content
    )
}

@Composable
fun DueBookCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(DueBookDimens.RadiusCard),
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable BoxScope.() -> Unit
) {
    val base = modifier
        .then(
            if (onClick != null) Modifier.pressBounceClickable(scaleDown = 0.982f, onClick = onClick)
            else Modifier
        )
        .clip(shape)
        .background(backgroundColor)
        .border(1.dp, borderColor, shape)

    Box(modifier = base, content = content)
}

@Composable
fun DueBookFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else scheme.surface,
        label = "pill_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) scheme.primary.copy(alpha = 0.55f) else scheme.outline,
        label = "pill_border"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        label = "pill_fg"
    )
    val shape = RoundedCornerShape(DueBookDimens.RadiusSmall)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .height(DueBookDimens.ChipHeight)
            .pressBounceClickable(scaleDown = 0.95f, role = Role.Tab, onClick = onClick)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .padding(horizontal = 11.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(DueBookDimens.IconSmall)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Single consistent input field across every DueBook screen & sheet.
 * Replaces Material's OutlinedTextField with a calm, bordered fintech input box.
 */
@Composable
fun DueBookTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supportingText: (@Composable () -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    showCursor: Boolean = true,
    isFocusedOverride: Boolean? = null,
    maxLength: Int? = null,
    allowedChars: String? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    inputModifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val focused by interactionSource.collectIsFocusedAsState()
    val effectiveFocused = isFocusedOverride ?: focused

    val textFieldState = rememberTextFieldState(initialText = value)
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    var lastEmittedValue by remember { mutableStateOf(value) }

    val inputTransformation = remember(maxLength, allowedChars) {
        if (maxLength == null && allowedChars == null) {
            null
        } else {
            InputTransformation {
                val originalLen = originalText.length
                val text = asCharSequence()
                // Only reject when growing past maxLength so existing over-limit text can still be edited/deleted.
                val exceedsLength = maxLength != null && text.length > maxLength && text.length > originalLen
                var hasInvalidInsertedChar = false
                if (allowedChars != null) {
                    for (i in 0 until changes.changeCount) {
                        val range = changes.getRange(i)
                        for (idx in range.min until range.max) {
                            if (idx < text.length && text[idx] !in allowedChars) {
                                hasInvalidInsertedChar = true
                                break
                            }
                        }
                        if (hasInvalidInsertedChar) break
                    }
                }
                if (exceedsLength || hasInvalidInsertedChar) {
                    revertAllChanges()
                }
            }
        }
    }

    LaunchedEffect(value) {
        if (value != lastEmittedValue && textFieldState.text.toString() != value) {
            lastEmittedValue = value
            textFieldState.setTextAndPlaceCursorAtEnd(value)
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .distinctUntilChanged()
            .collect { next ->
                if (next != currentValue) {
                    lastEmittedValue = next
                    currentOnValueChange(next)
                }
            }
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> scheme.error
            effectiveFocused -> scheme.primary
            else -> scheme.outline
        },
        label = "field_border"
    )
    val borderWidth = if (effectiveFocused || isError) 1.5.dp else 1.dp
    val shape = RoundedCornerShape(DueBookDimens.RadiusControl)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) scheme.error else if (effectiveFocused) scheme.primary else scheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }

        BasicTextField(
            state = textFieldState,
            enabled = enabled,
            readOnly = readOnly,
            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
            textStyle = textStyle.copy(color = scheme.onSurface),
            keyboardOptions = keyboardOptions,
            inputTransformation = inputTransformation,
            cursorBrush = SolidColor(
                when {
                    !showCursor -> Color.Transparent
                    isError -> scheme.error
                    else -> scheme.primary
                }
            ),
            interactionSource = interactionSource,
            modifier = inputModifier.fillMaxWidth(),
            decorator = TextFieldDecorator { innerTextField ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = DueBookDimens.TextFieldMinHeight)
                        .clip(shape)
                        .background(scheme.surface)
                        .border(borderWidth, borderColor, shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (effectiveFocused) scheme.primary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(DueBookDimens.IconMedium)
                        )
                    }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (textFieldState.text.isEmpty() && !placeholder.isNullOrBlank()) {
                            Text(
                                text = placeholder,
                                style = textStyle,
                                color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                    if (trailingContent != null) {
                        trailingContent()
                    }
                }
            }
        )

        if (supportingText != null) {
            Box(modifier = Modifier.padding(start = 2.dp)) {
                supportingText()
            }
        }
    }
}

/**
 * Custom Compose Unstyled Dialog with crisp border, scrim backdrop, and spring scale transition.
 */
@Composable
fun DueBookDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    text: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val finance = LocalFinanceColors.current

    UnstyledDialog(
        visible = visible,
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        overlay = {
            Scrim(
                scrimColor = finance.scrim,
                enter = fadeIn(
                    tween(
                        durationMillis = DueBookMotion.DIALOG_ENTER_MS,
                        easing = FastOutSlowInEasing
                    )
                ),
                exit = fadeOut(
                    tween(
                        durationMillis = DueBookMotion.DIALOG_EXIT_MS,
                        easing = FastOutLinearInEasing
                    )
                )
            )
        }
    ) {
        // UnstyledDialog hosts content in a TopStart Box, so center DialogPanel explicitly.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            DialogPanel(
                enter = fadeIn(
                    tween(
                        durationMillis = DueBookMotion.DIALOG_ENTER_MS,
                        easing = FastOutSlowInEasing
                    )
                ) + scaleIn(
                    initialScale = 0.90f,
                    animationSpec = tween(
                        durationMillis = DueBookMotion.DIALOG_ENTER_MS,
                        easing = FastOutSlowInEasing
                    )
                ),
                exit = fadeOut(
                    tween(
                        durationMillis = DueBookMotion.DIALOG_EXIT_MS,
                        easing = FastOutLinearInEasing
                    )
                ) + scaleOut(
                    targetScale = 0.92f,
                    animationSpec = tween(
                        durationMillis = DueBookMotion.DIALOG_EXIT_MS,
                        easing = FastOutLinearInEasing
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(DueBookDimens.RadiusSheet))
                    .clip(RoundedCornerShape(DueBookDimens.RadiusSheet))
                    .background(scheme.surface)
                    .border(1.dp, scheme.outline, RoundedCornerShape(DueBookDimens.RadiusSheet))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = scheme.onSurface
                    )
                    if (!text.isNullOrBlank()) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    if (content != null) {
                        content()
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dismissButton != null) dismissButton()
                        confirmButton()
                    }
                }
            }
        }
    }
}

/**
 * Custom Compose Unstyled Drawer (modal bottom sheet) with smooth slide-up and drag handle.
 */
@Composable
fun DueBookBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    dismissEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val currentDismissEnabled by rememberUpdatedState(dismissEnabled)
    val snapPoints = remember {
        DrawerSnapPoints<Boolean> {
            false at DrawerSnapPoint.Zero
            true at DrawerSnapPoint.ContentSize
        }
    }
    val drawerState = remember(snapPoints) {
        UnstyledDrawerState(
            initialValue = visible,
            snapPoints = snapPoints,
            confirmValueChange = { change ->
                if (!change.targetValue && !currentDismissEnabled) false else true
            }
        )
    }

    LaunchedEffect(visible) {
        if (drawerState.targetValue != visible) {
            drawerState.animateTo(visible)
        }
    }

    val scheme = MaterialTheme.colorScheme
    val finance = LocalFinanceColors.current
    val sheetShape = RoundedCornerShape(
        topStart = DueBookDimens.RadiusSheet,
        topEnd = DueBookDimens.RadiusSheet
    )

    UnstyledDrawer(
        state = drawerState,
        placement = DrawerPlacement.Bottom,
        presentation = DrawerPresentation.Modal,
        gesturesEnabled = dismissEnabled,
        dismissOnNavigateBack = dismissEnabled,
        dismissOnClickOutside = dismissEnabled,
        onDismissed = { if (dismissEnabled) onDismiss() },
        overlay = {
            Overlay(
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .fillMaxSize()
                    .background(finance.scrim)
            ) {}
        }
    ) {
        Viewport(
            windowInsets = WindowInsets.statusBars.union(WindowInsets.ime)
        ) {
            Panel(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(20.dp, sheetShape)
                    .clip(sheetShape)
                    .background(scheme.surface)
                    .border(1.dp, scheme.outline, sheetShape)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp, bottom = 6.dp)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(scheme.onSurfaceVariant.copy(alpha = 0.28f))
                    )
                    content()
                }
            }
        }
    }
}

/**
 * Custom Compose Unstyled anchored dropdown menu with crisp border & elevated surface.
 */
@Composable
fun DueBookPopoverMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    anchor: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(DueBookDimens.RadiusControl)

    UnstyledDropdownMenu(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        panel = {
            DropdownMenuPanel(
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut() + scaleOut(targetScale = 0.94f),
                modifier = Modifier
                    .padding(top = 6.dp)
                    .shadow(12.dp, shape)
                    .clip(shape)
                    .background(scheme.surface)
                    .border(1.dp, scheme.outline, shape)
                    .padding(vertical = 4.dp)
            ) {
                Column(content = content)
            }
        },
        anchor = anchor
    )
}

@Composable
fun DueBookMenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minWidth = 172.dp)
            .pressBounceClickable(scaleDown = 0.97f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(DueBookDimens.IconMedium)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

/**
 * Watermark-style empty state featuring a large Phosphor Duotone icon behind concise guidance.
 */
@Composable
fun DueBookWatermarkEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.primary.copy(alpha = 0.22f),
                modifier = Modifier.size(104.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(4.dp))
            action()
        }
    }
}
