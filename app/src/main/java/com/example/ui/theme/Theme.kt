package com.example.ui.theme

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
    val paidText: Color,
    val paidContainer: Color,
    val onPaidContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val hairline: Color
)

private val LightFinanceColors = SemanticFinanceColors(
    dueText = DueTerracotta,
    dueContainer = DueContainer,
    onDueContainer = OnDueContainer,
    paidText = PaidSage,
    paidContainer = PaidContainer,
    onPaidContainer = OnPaidContainer,
    heroStart = EmeraldPrimary,
    heroEnd = EmeraldPrimaryDark,
    hairline = HairlineBorder
)

private val DarkFinanceColors = SemanticFinanceColors(
    dueText = DarkDue,
    dueContainer = DarkDueContainer,
    onDueContainer = DarkDue,
    paidText = DarkPaid,
    paidContainer = DarkPaidContainer,
    onPaidContainer = DarkPaid,
    heroStart = Color(0xFF14594B),
    heroEnd = Color(0xFF0C362D),
    hairline = DarkOutline
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = GoldAccent,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = Color(0xFF6B3C03),
    tertiary = DueTerracotta,
    onTertiary = Color.White,
    tertiaryContainer = DueContainer,
    onTertiaryContainer = OnDueContainer,
    background = WarmCream,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftPaper,
    onSurfaceVariant = InkSecondary,
    outline = HairlineBorder,
    outlineVariant = Color(0xFFECE9E2),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = Color(0xFFF3B75E),
    onSecondary = Color(0xFF422800),
    secondaryContainer = Color(0xFF5D3A03),
    onSecondaryContainer = Color(0xFFFFDFB0),
    tertiary = DarkDue,
    onTertiary = Color(0xFF4A1805),
    tertiaryContainer = DarkDueContainer,
    onTertiaryContainer = DarkDue,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF23302C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val DueBookShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
