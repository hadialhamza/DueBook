package com.duebook.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * Single source of truth for sizing, radii, spacing, and motion tokens across DueBook.
 */
object DueBookDimens {
    // Unified 3-step icon scale
    val IconSmall = 16.dp     // Pills, chips, buttons, inline metadata
    val IconMedium = 18.dp    // Input icons, card icons, keypad actions
    val IconLarge = 22.dp     // Top bar navigation/actions, FAB

    // Unified control heights
    val ChipHeight = 36.dp
    val ButtonHeight = 44.dp
    val TextFieldMinHeight = 50.dp
    val FabSize = 52.dp

    // Unified corner radii
    val RadiusSmall = 10.dp   // Icon boxes, keypad keys, pills
    val RadiusControl = 12.dp // Buttons, segmented toggles, text fields, popovers
    val RadiusCard = 16.dp    // All cards
    val RadiusSheet = 24.dp   // Bottom sheets & dialogs

    // Consistent spacing rhythm
    val ScreenPadding = 16.dp
    val CardPadding = 14.dp
    val SectionSpacing = 12.dp
    val ItemSpacing = 8.dp
    val ContentMaxWidth = 600.dp

    // Glass blur intensity (Haze)
    val GlassBlurRadius = 18.dp
}

object DueBookMotion {
    const val PRESS_SCALE = 0.968f
    const val NAV_DURATION_MS = 280
    const val SEARCH_EXPAND_MS = 280
    const val SEARCH_COLLAPSE_MS = 240
    const val NOTIF_ENTER_DURATION_MS = 420
    const val NOTIF_ENTER_FADE_MS = 320
    const val NOTIF_EXIT_DURATION_MS = 360
    const val NOTIF_EXIT_FADE_MS = 280
    const val NOTIF_EXIT_FADE_DELAY_MS = 70
    const val NOTIF_TEXT_ENTER_MS = 220
    const val NOTIF_TEXT_EXIT_MS = 180
    const val DIALOG_ENTER_MS = 240
    const val DIALOG_EXIT_MS = 190

    val PressSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val NavSlideSpec = tween<IntOffset>(durationMillis = NAV_DURATION_MS)
    val NavFadeSpec = tween<Float>(durationMillis = 220)
}
