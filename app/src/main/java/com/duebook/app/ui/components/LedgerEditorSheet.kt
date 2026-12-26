package com.duebook.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.duebook.app.data.DueBookRepository
import com.duebook.app.model.BDT_SYMBOL
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerCategory
import com.duebook.app.ui.theme.DueBookDimens
import com.duebook.app.ui.theme.JetBrainsMonoFontFamily
import com.duebook.app.util.ExpressionEvaluator
import com.duebook.app.util.Money

@Composable
fun LedgerEditorSheet(
    editingLedger: Ledger? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: LedgerCategory,
        openingDuePaisa: Long,
        phone: String?,
        address: String?,
        note: String?
    ) -> Unit
) {
    var name by remember { mutableStateOf(editingLedger?.name.orEmpty()) }
    var category by remember { mutableStateOf(editingLedger?.category ?: LedgerCategory.SHOP) }
    var openingDueInput by remember {
        mutableStateOf(
            editingLedger?.openingDuePaisa?.takeIf { it > 0L }?.let { Money.formatPlain(it) }.orEmpty()
        )
    }
    var phone by remember { mutableStateOf(editingLedger?.phone.orEmpty()) }
    var address by remember { mutableStateOf(editingLedger?.address.orEmpty()) }
    var note by remember { mutableStateOf(editingLedger?.note.orEmpty()) }

    val evalOpening = remember(openingDueInput) { ExpressionEvaluator.evaluate(openingDueInput) }
    val openingPaisa = if (openingDueInput.isBlank()) 0L else evalOpening.amountPaisa
    val isNameValid = name.trim().length in 1..DueBookRepository.MAX_NAME_LENGTH
    val isOpeningValid = openingDueInput.isBlank() || evalOpening.isNonNegativeValid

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
                .padding(top = 4.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(DueBookDimens.SectionSpacing)
        ) {
            Text(
                text = if (editingLedger == null) "New Ledger Account" else "Edit Ledger Account",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            DueBookTextField(
                value = name,
                onValueChange = { if (it.length <= DueBookRepository.MAX_NAME_LENGTH) name = it },
                label = "Shop or person name",
                placeholder = "e.g. Corner Grocery, Rahim Bhai",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                inputModifier = Modifier.testTag("ledger_name_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LedgerCategory.entries.forEach { cat ->
                        DueBookFilterPill(
                            label = cat.label,
                            selected = category == cat,
                            leadingIcon = cat.icon(),
                            onClick = { category = cat }
                        )
                    }
                }
            }

            DueBookTextField(
                value = openingDueInput,
                onValueChange = { next ->
                    if (next.length <= DueBookRepository.MAX_EXPRESSION_LENGTH &&
                        next.all { it.isDigit() || it in "+-*/×÷., ()" }
                    ) {
                        openingDueInput = next
                    }
                },
                label = "Previous due ($BDT_SYMBOL, optional)",
                placeholder = "0 or e.g. 250 + 180",
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                isError = openingDueInput.isNotBlank() && !isOpeningValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                supportingText = {
                    when {
                        openingDueInput.isNotBlank() && evalOpening.error != null ->
                            Text(evalOpening.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        openingDueInput.isNotBlank() && evalOpening.isIncomplete ->
                            Text("Finish or clear the trailing operator", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        openingDueInput.isNotBlank() && openingPaisa != null && openingPaisa < 0L ->
                            Text("Previous due cannot be negative", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        openingDueInput.isNotBlank() && openingPaisa != null && openingPaisa > Money.MAX_SINGLE_AMOUNT_PAISA ->
                            Text("Amount is too large", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        openingDueInput.isNotBlank() && evalOpening.hasOperators && openingPaisa != null ->
                            Text(
                                "= ${Money.formatAmount(openingPaisa)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        else -> Text(
                            "Carry over any existing balance from old notes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                inputModifier = Modifier.testTag("ledger_opening_due_input")
            )

            DueBookTextField(
                value = phone,
                onValueChange = { if (it.length <= DueBookRepository.MAX_PHONE_LENGTH) phone = it },
                label = "Phone number (optional)",
                placeholder = "For quick contact reference",
                leadingIcon = AppIcons.Phone,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                inputModifier = Modifier.testTag("ledger_phone_input")
            )

            DueBookTextField(
                value = address,
                onValueChange = { if (it.length <= DueBookRepository.MAX_ADDRESS_LENGTH) address = it },
                label = "Address (optional)",
                placeholder = "e.g. House 12, Market Road",
                leadingIcon = AppIcons.Location,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                inputModifier = Modifier.testTag("ledger_address_input")
            )

            DueBookTextField(
                value = note,
                onValueChange = { if (it.length <= DueBookRepository.MAX_NOTE_LENGTH) note = it },
                label = "Note (optional)",
                placeholder = "e.g. Monthly groceries, settles on 1st",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                inputModifier = Modifier.testTag("ledger_note_input")
            )

            Spacer(modifier = Modifier.height(2.dp))

            DueBookButton(
                onClick = {
                    val safeOpeningPaisa = openingPaisa ?: return@DueBookButton
                    onSave(
                        name.trim(),
                        category,
                        safeOpeningPaisa,
                        phone.trim().ifEmpty { null },
                        address.trim().ifEmpty { null },
                        note.trim().ifEmpty { null }
                    )
                },
                enabled = isNameValid && isOpeningValid,
                isLoading = isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_ledger_button")
            ) {
                Text(
                    text = if (editingLedger == null) "Create Account" else "Save Changes",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
