package com.duebook.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SemanticFinanceColors(
    val dueText: Color,
    val dueContainer: Color,
    val onDueContainer: Color,
    val dueActionBg: Color,
    val paidText: Color,
    val paidContainer: Color,
    val onPaidContainer: Color,
    val paidActionBg: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val hairline: Color
)

private val LightFinanceColors = SemanticFinanceColors(
    dueText = DueRose,
    dueContainer = DueContainer,
    onDueContainer = OnDueContainer,
    dueActionBg = DueRose,
    paidText = PaidEmerald,
    paidContainer = PaidContainer,
    onPaidContainer = OnPaidContainer,
    paidActionBg = PaidEmerald,
    heroStart = IndigoPrimary,
    heroEnd = SkySecondary,
    hairline = HairlineBorder
)

private val DarkFinanceColors = SemanticFinanceColors(
    dueText = DarkDue,
    dueContainer = DarkDueContainer,
    onDueContainer = DarkDue,
    dueActionBg = DueRose,
    paidText = DarkPaid,
    paidContainer = DarkPaidContainer,
    onPaidContainer = DarkPaid,
    paidActionBg = PaidEmerald,
    heroStart = Color(0xFF2843B8),
    heroEnd = Color(0xFF0E6896),
    hairline = DarkOutline
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = OnIndigoContainer,
    secondary = SkySecondary,
    onSecondary = Color.White,
    secondaryContainer = SkySecondaryContainer,
    onSecondaryContainer = OnSkySecondaryContainer,
    tertiary = DueRose,
    onTertiary = Color.White,
    tertiaryContainer = DueContainer,
    onTertiaryContainer = OnDueContainer,
    background = AlabasterBg,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftSlate,
    onSurfaceVariant = InkSecondary,
    outline = HairlineBorder,
    outlineVariant = Color(0xFFE9ECF4),
    inverseSurface = LightSnackbarBg,
    inverseOnSurface = LightSnackbarText,
    inversePrimary = DarkPrimary,
    error = DueRose,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkDue,
    onTertiary = Color(0xFF4C0519),
    tertiaryContainer = DarkDueContainer,
    onTertiaryContainer = DarkDue,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF232C44),
    inverseSurface = DarkSnackbarBg,
    inverseOnSurface = DarkSnackbarText,
    inversePrimary = DarkPrimary,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val DueBookShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun DueBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val financeColors = if (darkTheme) DarkFinanceColors else LightFinanceColors

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = DueBookShapes,
            content = content
        )
    }
}
