package com.duebook.app.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import com.duebook.app.model.LedgerCategory

fun LedgerCategory.icon(): ImageVector = when (this) {
    LedgerCategory.SHOP -> AppIcons.Storefront
    LedgerCategory.PERSON -> AppIcons.Person
    LedgerCategory.PHARMACY -> AppIcons.Pharmacy
    LedgerCategory.FOOD -> AppIcons.Food
    LedgerCategory.UTILITY -> AppIcons.Utility
    LedgerCategory.OTHER -> AppIcons.Wallet
}
