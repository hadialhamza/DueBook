package com.duebook.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.duebook.app.model.LedgerCategory

fun LedgerCategory.icon(): ImageVector = when (this) {
    LedgerCategory.SHOP -> AppIcons.Storefront
    LedgerCategory.PERSON -> Icons.Rounded.Person
    LedgerCategory.PHARMACY -> AppIcons.LocalPharmacy
    LedgerCategory.FOOD -> AppIcons.Restaurant
    LedgerCategory.UTILITY -> AppIcons.Bolt
    LedgerCategory.OTHER -> AppIcons.AccountBalanceWallet
}
