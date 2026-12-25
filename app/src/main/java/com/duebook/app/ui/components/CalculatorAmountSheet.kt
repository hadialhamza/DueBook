package com.duebook.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duebook.app.data.DueBookRepository
import com.duebook.app.model.BDT_SYMBOL
import com.duebook.app.model.EntryType
import com.duebook.app.model.LedgerEntry
import com.duebook.app.ui.theme.JetBrainsMonoFontFamily
import com.duebook.app.ui.theme.LocalFinanceColors
import com.duebook.app.util.ExpressionEvaluator
import com.duebook.app.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorAmountSheet(
    currentDueBalance: Double,
    initialType: EntryType,
    editingEntry: LedgerEntry? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (type: EntryType, amount: Double, expression: String?, note: String?, dateMillis: Long) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val finance = LocalFinanceColors.current

    var entryType by remember { mutableStateOf(editingEntry?.entryTypeEnum ?: initialType) }
    var amountInput by remember {
        mutableStateOf(
            when {
                editingEntry == null -> ""
                !editingEntry.expression.isNullOrBlank() -> editingEntry.expression
                else -> Formatters.formatNumberPlain(editingEntry.amount)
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
    val evaluatedAmount = eval.value
    val isAmountValid = evaluatedAmount != null &&
        !eval.isIncomplete &&
        evaluatedAmount > 0.0 &&
        evaluatedAmount <= DueBookRepository.MAX_SINGLE_AMOUNT
    val accentColor = if (entryType == EntryType.DUE) finance.dueText else finance.paidText
    val accentContainer = if (entryType == EntryType.DUE) finance.dueContainer else finance.paidContainer

    // Paid All remaining due calculation (handles editing an existing payment accurately too)
    val effectiveRemainingDue = remember(currentDueBalance, editingEntry) {
        if (editingEntry != null && editingEntry.entryTypeEnum == EntryType.PAYMENT) {
            currentDueBalance + editingEntry.amount
        } else if (editingEntry != null && editingEntry.entryTypeEnum == EntryType.DUE) {
            (currentDueBalance - editingEntry.amount).coerceAtLeast(0.0)
        } else {
            currentDueBalance.coerceAtLeast(0.0)
        }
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
        AlertDialog(
            onDismissRequest = { if (!isSaving) showDeleteConfirm = false },
            title = { Text("Delete this entry?") },
            text = { Text("This entry will be removed and the account balance will be recalculated automatically.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingEntry != null) "Edit Entry" else if (entryType == EntryType.DUE) "Add Due Expense" else "Add Payment",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (editingEntry != null && onDelete != null) {
                    Surface(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("delete_entry_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Type toggle segmented pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TypeSegmentButton(
                    label = "Due (+)",
                    selected = entryType == EntryType.DUE,
                    icon = AppIcons.AddCircleOutline,
                    activeColor = finance.dueText,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("entry_type_due_chip"),
                    onClick = { entryType = EntryType.DUE }
                )
                TypeSegmentButton(
                    label = "Payment (−)",
                    selected = entryType == EntryType.PAYMENT,
                    icon = AppIcons.CheckCircleOutline,
                    activeColor = finance.paidText,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("entry_type_payment_chip"),
                    onClick = { entryType = EntryType.PAYMENT }
                )
            }

            // Paid All quick action when recording/editing a payment
            AnimatedVisibility(visible = entryType == EntryType.PAYMENT && effectiveRemainingDue > 0.004) {
                Surface(
                    onClick = {
                        amountInput = Formatters.formatNumberPlain(effectiveRemainingDue)
                        if (noteInput.isBlank()) {
                            noteInput = "Paid full balance"
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = finance.paidContainer,
                    border = BorderStroke(1.dp, finance.paidText.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .heightIn(min = 48.dp)
                        .testTag("paid_all_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.DoneAll,
                                contentDescription = "Paid all remaining balance",
                                tint = finance.paidText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Paid All",
                                style = MaterialTheme.typography.titleSmall,
                                color = finance.paidText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = Formatters.formatAmount(effectiveRemainingDue),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = finance.paidText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = amountInput,
                onValueChange = { next ->
                    if (next.length <= DueBookRepository.MAX_EXPRESSION_LENGTH &&
                        next.all { it.isDigit() || it in "+-*/×÷., ()" }
                    ) {
                        amountInput = next
                    }
                },
                label = { Text("Amount or calculation ($BDT_SYMBOL)") },
                placeholder = { Text("e.g. 120 + 45 + 30") },
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                singleLine = true,
                isError = amountInput.isNotBlank() && eval.error != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                trailingIcon = {
                    Surface(
                        onClick = { showKeypad = !showKeypad },
                        shape = RoundedCornerShape(10.dp),
                        color = accentContainer,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .heightIn(min = 48.dp)
                            .testTag("toggle_calculator_keypad")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Calculate,
                                contentDescription = "Toggle calculator keypad",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Icon(
                                imageVector = if (showKeypad) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calculator_amount_input")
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
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (eval.isIncomplete && amountInput.isNotBlank()) {
                    Text(
                        text = if (evaluatedAmount != null) {
                            "Preview: ${Formatters.formatAmount(evaluatedAmount)} • finish expression"
                        } else {
                            "Finish or clear the operator"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (evaluatedAmount != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentContainer
                    ) {
                        Text(
                            text = if (eval.hasOperators) {
                                "Total = ${Formatters.formatAmount(evaluatedAmount)}"
                            } else {
                                Formatters.formatAmount(evaluatedAmount)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Tip: type 120 + 45 to calculate inline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("entry_date_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.CalendarToday,
                            contentDescription = "Choose entry date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = Formatters.formatDateLabel(selectedDateMillis),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showKeypad) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val rows = listOf(
                        listOf("7", "8", "9", "÷"),
                        listOf("4", "5", "6", "×"),
                        listOf("1", "2", "3", "-"),
                        listOf(".", "0", "⌫", "+")
                    )
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { key ->
                                val isOp = key in listOf("÷", "×", "-", "+")
                                val isBack = key == "⌫"
                                Surface(
                                    onClick = {
                                        amountInput = when {
                                            isBack -> amountInput.dropLast(1)
                                            amountInput.length >= DueBookRepository.MAX_EXPRESSION_LENGTH -> amountInput
                                            else -> amountInput + key
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isOp) accentContainer else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isBack) {
                                            Icon(
                                                imageVector = AppIcons.Backspace,
                                                contentDescription = "Backspace",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = if (isOp) 20.sp else 18.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isOp) accentColor else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { amountInput = "" },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                evaluatedAmount?.let {
                                    amountInput = Formatters.formatNumberPlain(it)
                                }
                            },
                            enabled = evaluatedAmount != null && eval.hasOperators,
                            shape = RoundedCornerShape(12.dp),
                            color = accentColor.copy(alpha = if (eval.hasOperators && evaluatedAmount != null) 0.16f else 0.06f),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "= Apply Total",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accentColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = noteInput,
                onValueChange = { if (it.length <= DueBookRepository.MAX_NOTE_LENGTH) noteInput = it },
                label = { Text("Note / Items (optional)") },
                placeholder = { Text(if (entryType == EntryType.DUE) "e.g. Rice 5kg, Milk, Oil" else "e.g. Cash paid at shop") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_note_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val value = evaluatedAmount ?: return@Button
                    val savedExpression = if (eval.hasOperators) amountInput.trim() else null
                    onSave(entryType, value, savedExpression, noteInput.trim().ifEmpty { null }, selectedDateMillis)
                },
                enabled = isAmountValid && !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (entryType == EntryType.DUE) finance.dueActionBg else finance.paidActionBg,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_entry_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    val actionLabel = when {
                        editingEntry != null && evaluatedAmount != null ->
                            "Update ${Formatters.formatAmount(evaluatedAmount)}"
                        evaluatedAmount != null && entryType == EntryType.DUE ->
                            "Save Due · ${Formatters.formatAmount(evaluatedAmount)}"
                        evaluatedAmount != null && entryType == EntryType.PAYMENT ->
                            "Save Payment · ${Formatters.formatAmount(evaluatedAmount)}"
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
}

@Composable
private fun TypeSegmentButton(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        tonalElevation = if (selected) 1.dp else 0.dp,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
