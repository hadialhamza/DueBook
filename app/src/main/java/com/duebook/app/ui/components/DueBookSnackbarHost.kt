package com.duebook.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.duebook.app.ui.theme.DueBookDimens
import com.duebook.app.ui.theme.LocalFinanceColors

/**
 * Branded emerald-pine SnackbarHost matching the new DueBook palette in both light & dark themes.
 */
@Composable
fun DueBookSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val finance = LocalFinanceColors.current
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        Snackbar(
            snackbarData = data,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            actionColor = finance.heroAccent,
            shape = RoundedCornerShape(DueBookDimens.RadiusControl)
        )
    }
}
