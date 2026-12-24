package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.LedgerCategory

fun LedgerCategory.icon(): ImageVector = when (this) {
    LedgerCategory.SHOP -> Icons.Rounded.Storefront
    LedgerCategory.PERSON -> Icons.Rounded.Person
    LedgerCategory.PHARMACY -> Icons.Rounded.LocalPharmacy
    LedgerCategory.FOOD -> Icons.Rounded.Restaurant
    LedgerCategory.UTILITY -> Icons.Rounded.Bolt
    LedgerCategory.OTHER -> Icons.Rounded.AccountBalanceWallet
}
