package com.duebook.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duebook.app.data.DueBookRepository
import com.duebook.app.model.BDT_SYMBOL
import com.duebook.app.model.EntryType
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerEntry
import com.duebook.app.ui.theme.DueBookDimens
import com.duebook.app.ui.theme.JetBrainsMonoFontFamily
import com.duebook.app.ui.theme.LocalFinanceColors
import com.duebook.app.util.ExpressionEvaluator
import com.duebook.app.util.Formatters
import com.duebook.app.util.Money

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorAmountSheet(
    ledger: Ledger,
    initialType: EntryType,
    editingEntry: LedgerEntry? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (type: EntryType, amountPaisa: Long, expression: String?, note: String?, dateMillis: Long) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val finance = LocalFinanceColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var entryType by remember { mutableStateOf(editingEntry?.type ?: initialType) }
    var amountInput by remember {
        mutableStateOf(
            when {
                editingEntry == null -> ""
                !editingEntry.expression.isNullOrBlank() -> editingEntry.expression
                else -> Money.formatPlain(editingEntry.amountPaisa)
            }
        )
    }
    var noteInput by remember { mutableStateOf(editingEntry?.note.orEmpty()) }
    var selectedDateMillis by remember {
        mutableLongStateOf(editingEntry?.entryDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis())
    }
    var showKeypad by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val eval = remember(amountInput) { ExpressionEvaluator.evaluate(amountInput) }
    val evaluatedPaisa = eval.amountPaisa
    val isAmountValid = eval.isPositiveValid
    val accentColor = if (entryType == EntryType.DUE) finance.dueText else finance.paidText
    val accentContainer = if (entryType == EntryType.DUE) finance.dueContainer else finance.paidContainer
    val onAccentContainer = if (entryType == EntryType.DUE) finance.onDueContainer else finance.onPaidContainer

    val effectiveRemainingDuePaisa = remember(ledger, editingEntry) {
        ledger.effectiveRemainingDueForEntry(editingEntry)
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = Formatters.localMillisToUtcPickerMillis(selectedDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDateMillis = Formatters.utcPickerMillisToLocalMillis(
                                utcMillis = utcMillis,
                                referenceLocalMillis = selectedDateMillis
                            )
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        DueBookDialog(
            visible = true,
            onDismissRequest = { if (!isSaving) showDeleteConfirm = false },
            title = "Delete this entry?",
            text = "This entry will be removed and the account balance will be recalculated automatically.",
            dismissButton = {
                DueBookButton(
                    onClick = { showDeleteConfirm = false },
                    variant = DueBookButtonVariant.Ghost,
                    enabled = !isSaving
                ) { Text("Cancel") }
            },
            confirmButton = {
                DueBookButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    variant = DueBookButtonVariant.Destructive,
                    enabled = !isSaving
                ) { Text("Delete") }
            }
        )
    }

    DueBookBottomSheet(
        visible = true,
        onDismiss = onDismiss,
        dismissEnabled = !isSaving
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = DueBookDimens.ScreenPadding)
                .padding(top = 4.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingEntry != null) "Edit Entry" else if (entryType == EntryType.DUE) "Add Due Expense" else "Add Payment",
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onSurface
                )
                if (editingEntry != null && onDelete != null) {
                    // Explicit errorContainer + onErrorContainer eliminates dark red-on-red!
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .height(DueBookDimens.ChipHeight)
                            .pressBounceClickable(enabled = !isSaving, scaleDown = 0.94f) {
                                showDeleteConfirm = true
                            }
                            .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                            .background(scheme.errorContainer)
                            .border(
                                1.dp,
                                scheme.onErrorContainer.copy(alpha = 0.18f),
                                RoundedCornerShape(DueBookDimens.RadiusSmall)
                            )
                            .padding(horizontal = 10.dp)
                            .testTag("delete_entry_button")
                    ) {
                        Icon(
                            imageVector = AppIcons.Delete,
                            contentDescription = "Delete entry",
                            tint = scheme.onErrorContainer,
                            modifier = Modifier.size(DueBookDimens.IconSmall)
                        )
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Type toggle segmented pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(DueBookDimens.RadiusControl))
                    .background(scheme.surfaceVariant)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TypeSegmentButton(
                    label = "Due (+)",
                    selected = entryType == EntryType.DUE,
                    icon = AppIcons.AddCircle,
                    activeColor = finance.dueText,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("entry_type_due_chip"),
                    onClick = { entryType = EntryType.DUE }
                )
                TypeSegmentButton(
                    label = "Payment (−)",
                    selected = entryType == EntryType.PAYMENT,
                    icon = AppIcons.CheckCircle,
                    activeColor = finance.paidText,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("entry_type_payment_chip"),
                    onClick = { entryType = EntryType.PAYMENT }
                )
            }

            // Paid All quick action when recording/editing a payment
            AnimatedVisibility(visible = entryType == EntryType.PAYMENT && effectiveRemainingDuePaisa > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(40.dp)
                        .pressBounceClickable(scaleDown = 0.97f) {
                            amountInput = Money.formatPlain(effectiveRemainingDuePaisa)
                            if (noteInput.isBlank()) {
                                noteInput = "Paid full balance"
                            }
                        }
                        .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                        .background(finance.paidContainer)
                        .border(
                            1.dp,
                            finance.onPaidContainer.copy(alpha = 0.22f),
                            RoundedCornerShape(DueBookDimens.RadiusSmall)
                        )
                        .padding(horizontal = 12.dp)
                        .testTag("paid_all_button"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.DoneAll,
                            contentDescription = "Paid all remaining balance",
                            tint = finance.onPaidContainer,
                            modifier = Modifier.size(DueBookDimens.IconSmall)
                        )
                        Text(
                            text = "Paid All",
                            style = MaterialTheme.typography.titleSmall,
                            color = finance.onPaidContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = Money.formatAmount(effectiveRemainingDuePaisa),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = finance.onPaidContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            DueBookTextField(
                value = amountInput,
                onValueChange = { next ->
                    if (next.length <= DueBookRepository.MAX_EXPRESSION_LENGTH &&
                        next.all { it.isDigit() || it in "+-*/×÷., ()" }
                    ) {
                        amountInput = next
                    }
                },
                label = "Amount or calculation ($BDT_SYMBOL)",
                placeholder = "e.g. 120 + 45 + 30",
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                isError = amountInput.isNotBlank() && eval.error != null,
                readOnly = true,
                showCursor = false,
                isFocusedOverride = showKeypad,
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(34.dp)
                            .pressBounceClickable(scaleDown = 0.93f) {
                                val nextShow = !showKeypad
                                showKeypad = nextShow
                                focusManager.clearFocus()
                                if (nextShow) {
                                    keyboardController?.hide()
                                }
                            }
                            .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                            .background(accentContainer)
                            .padding(horizontal = 8.dp)
                            .testTag("toggle_calculator_keypad")
                    ) {
                        Icon(
                            imageVector = AppIcons.Calculator,
                            contentDescription = "Toggle calculator keypad",
                            tint = onAccentContainer,
                            modifier = Modifier.size(DueBookDimens.IconMedium)
                        )
                        Icon(
                            imageVector = if (showKeypad) AppIcons.CaretUp else AppIcons.CaretDown,
                            contentDescription = null,
                            tint = onAccentContainer,
                            modifier = Modifier.size(DueBookDimens.IconSmall)
                        )
                    }
                },
                inputModifier = Modifier
                    .testTag("calculator_amount_input")
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            keyboardController?.hide()
                            showKeypad = true
                        }
                    }
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (eval.error != null && amountInput.isNotBlank()) {
                    Text(
                        text = eval.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error
                    )
                } else if (eval.isIncomplete && amountInput.isNotBlank()) {
                    Text(
                        text = if (evaluatedPaisa != null) {
                            "Preview: ${Money.formatAmount(evaluatedPaisa)} • finish expression"
                        } else {
                            "Finish or clear the operator"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                } else if (evaluatedPaisa != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                            .background(accentContainer)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (eval.hasOperators) {
                                "Total = ${Money.formatAmount(evaluatedPaisa)}"
                            } else {
                                Money.formatAmount(evaluatedPaisa)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = onAccentContainer
                        )
                    }
                } else {
                    Text(
                        text = "Tip: type 120 + 45 to calculate inline",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .height(DueBookDimens.ChipHeight)
                        .pressBounceClickable(scaleDown = 0.94f) { showDatePicker = true }
                        .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                        .background(scheme.surface)
                        .border(1.dp, scheme.outline, RoundedCornerShape(DueBookDimens.RadiusSmall))
                        .padding(horizontal = 10.dp)
                        .testTag("entry_date_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Calendar,
                        contentDescription = "Choose entry date",
                        tint = scheme.primary,
                        modifier = Modifier.size(DueBookDimens.IconSmall)
                    )
                    Text(
                        text = Formatters.formatDateLabel(selectedDateMillis),
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface
                    )
                }
            }

            AnimatedVisibility(visible = showKeypad) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(DueBookDimens.RadiusCard))
                        .background(scheme.surfaceVariant.copy(alpha = 0.72f))
                        .border(1.dp, scheme.outlineVariant, RoundedCornerShape(DueBookDimens.RadiusCard))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val rows = listOf(
                        listOf("7", "8", "9", "+"),
                        listOf("4", "5", "6", "-"),
                        listOf("1", "2", "3", "×"),
                        listOf(".", "0", "⌫", "÷")
                    )
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            row.forEach { key ->
                                val isOp = key in listOf("÷", "×", "-", "+")
                                val isBack = key == "⌫"
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .pressBounceClickable(scaleDown = 0.93f) {
                                            amountInput = when {
                                                isBack -> amountInput.dropLast(1)
                                                amountInput.length >= DueBookRepository.MAX_EXPRESSION_LENGTH -> amountInput
                                                else -> amountInput + key
                                            }
                                        }
                                        .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                                        .background(if (isOp) accentContainer else scheme.surface)
                                        .border(
                                            1.dp,
                                            if (isOp) onAccentContainer.copy(alpha = 0.14f) else scheme.outlineVariant,
                                            RoundedCornerShape(DueBookDimens.RadiusSmall)
                                        )
                                ) {
                                    if (isBack) {
                                        Icon(
                                            imageVector = AppIcons.Backspace,
                                            contentDescription = "Backspace",
                                            tint = scheme.onSurfaceVariant,
                                            modifier = Modifier.size(DueBookDimens.IconMedium)
                                        )
                                    } else {
                                        Text(
                                            text = if (key == "-") "−" else key,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = if (isOp) 24.sp else 16.sp,
                                            lineHeight = if (isOp) 24.sp else 18.sp,
                                            fontWeight = if (isOp) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isOp) onAccentContainer else scheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .pressBounceClickable(scaleDown = 0.95f) { amountInput = "" }
                                .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                                .background(scheme.surface)
                                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(DueBookDimens.RadiusSmall))
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        val applyEnabled = evaluatedPaisa != null && eval.hasOperators
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .pressBounceClickable(enabled = applyEnabled, scaleDown = 0.95f) {
                                    evaluatedPaisa?.let { amountInput = Money.formatPlain(it) }
                                }
                                .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
                                .background(if (applyEnabled) accentContainer else scheme.surface.copy(alpha = 0.55f))
                                .border(
                                    1.dp,
                                    if (applyEnabled) onAccentContainer.copy(alpha = 0.25f) else scheme.outlineVariant,
                                    RoundedCornerShape(DueBookDimens.RadiusSmall)
                                )
                                .semantics { contentDescription = "Apply total" }
                        ) {
                            Text(
                                text = "=",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 26.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (applyEnabled) onAccentContainer else scheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            DueBookTextField(
                value = noteInput,
                onValueChange = { if (it.length <= DueBookRepository.MAX_NOTE_LENGTH) noteInput = it },
                label = "Note / Items (optional)",
                placeholder = if (entryType == EntryType.DUE) "e.g. Rice 5kg, Milk, Oil" else "e.g. Cash paid at shop",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                inputModifier = Modifier
                    .testTag("entry_note_input")
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            showKeypad = false
                        }
                    }
            )

            Spacer(modifier = Modifier.height(12.dp))

            DueBookButton(
                onClick = {
                    val valuePaisa = evaluatedPaisa ?: return@DueBookButton
                    val savedExpression = if (eval.hasOperators) amountInput.trim() else null
                    onSave(entryType, valuePaisa, savedExpression, noteInput.trim().ifEmpty { null }, selectedDateMillis)
                },
                variant = if (entryType == EntryType.DUE) DueBookButtonVariant.Due else DueBookButtonVariant.Paid,
                enabled = isAmountValid,
                isLoading = isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_entry_button")
            ) {
                val actionLabel = when {
                    editingEntry != null && evaluatedPaisa != null ->
                        "Update ${Money.formatAmount(evaluatedPaisa)}"
                    evaluatedPaisa != null && entryType == EntryType.DUE ->
                        "Save Due · ${Money.formatAmount(evaluatedPaisa)}"
                    evaluatedPaisa != null && entryType == EntryType.PAYMENT ->
                        "Save Payment · ${Money.formatAmount(evaluatedPaisa)}"
                    else -> "Save Entry"
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TypeSegmentButton(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        label = "seg_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "seg_fg"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(38.dp)
            .pressBounceClickable(scaleDown = 0.96f, onClick = onClick)
            .clip(RoundedCornerShape(DueBookDimens.RadiusSmall))
            .background(bg)
            .then(
                if (selected) Modifier.border(
                    BorderStroke(1.dp, activeColor.copy(alpha = 0.30f)),
                    RoundedCornerShape(DueBookDimens.RadiusSmall)
                ) else Modifier
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(DueBookDimens.IconSmall)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor
        )
    }
}
