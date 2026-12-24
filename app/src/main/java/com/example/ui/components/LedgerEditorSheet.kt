package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DueBookRepository
import com.example.model.Ledger
import com.example.model.LedgerCategory
import com.example.model.SUPPORTED_CURRENCIES
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ExpressionEvaluator
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerEditorSheet(
    defaultCurrency: String,
    editingLedger: Ledger? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: LedgerCategory,
        currency: String,
        openingDue: Double,
        phone: String?,
        note: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(editingLedger?.name.orEmpty()) }
    var category by remember { mutableStateOf(editingLedger?.categoryEnum ?: LedgerCategory.SHOP) }
    var currency by remember { mutableStateOf(editingLedger?.currency ?: defaultCurrency) }
    var openingDueInput by remember {
        mutableStateOf(
            editingLedger?.openingDue?.takeIf { it > 0.0 }?.let { Formatters.formatNumberPlain(it) }.orEmpty()
        )
    }
    var phone by remember { mutableStateOf(editingLedger?.phone.orEmpty()) }
    var note by remember { mutableStateOf(editingLedger?.note.orEmpty()) }

    val evalOpening = remember(openingDueInput) { ExpressionEvaluator.evaluate(openingDueInput) }
    val openingValue = if (openingDueInput.isBlank()) 0.0 else evalOpening.value
    val isNameValid = name.trim().length in 1..DueBookRepository.MAX_NAME_LENGTH
    val isOpeningValid = openingValue != null &&
        openingValue >= 0.0 &&
        openingValue <= DueBookRepository.MAX_SINGLE_AMOUNT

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingLedger == null) "New Ledger Account" else "Edit Ledger Account",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= DueBookRepository.MAX_NAME_LENGTH) name = it },
                label = { Text("Shop or person name") },
                placeholder = { Text("e.g. Corner Grocery, Rahim Bhai") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_name_input")
            )

            // Category chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LedgerCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = cat.icon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Currency selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Currency",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SUPPORTED_CURRENCIES.forEach { (symbol, label) ->
                        val selected = currency == symbol
                        Surface(
                            onClick = { currency = symbol },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Previous due with live calculator support
            OutlinedTextField(
                value = openingDueInput,
                onValueChange = { next ->
                    if (next.length <= DueBookRepository.MAX_EXPRESSION_LENGTH &&
                        next.all { it.isDigit() || it in "+-*/×÷., ()" }
                    ) {
                        openingDueInput = next
                    }
                },
                label = { Text("Previous due (optional)") },
                placeholder = { Text("0 or e.g. 250 + 180") },
                supportingText = {
                    when {
                        openingDueInput.isNotBlank() && evalOpening.error != null ->
                            Text(evalOpening.error, color = MaterialTheme.colorScheme.error)
                        openingDueInput.isNotBlank() && evalOpening.hasOperators && openingValue != null ->
                            Text(
                                "= ${Formatters.formatAmount(openingValue, currency)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        else -> Text("Carry over any existing balance from old notes")
                    }
                },
                isError = openingDueInput.isNotBlank() && !isOpeningValid,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_opening_due_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= DueBookRepository.MAX_PHONE_LENGTH) phone = it },
                label = { Text("Phone number (optional)") },
                placeholder = { Text("For quick contact reference") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_phone_input")
            )

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= DueBookRepository.MAX_NOTE_LENGTH) note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g. Monthly groceries, settles on 1st") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_note_input")
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val safeOpening = openingValue ?: return@Button
                    onSave(
                        name.trim(),
                        category,
                        currency,
                        safeOpening,
                        phone.trim().ifEmpty { null },
                        note.trim().ifEmpty { null }
                    )
                },
                enabled = isNameValid && isOpeningValid && !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_ledger_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = if (editingLedger == null) "Create Account" else "Save Changes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
