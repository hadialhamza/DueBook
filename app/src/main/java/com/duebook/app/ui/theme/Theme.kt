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
    val destructiveActionBg: Color,
    val onActionText: Color,
    val warning: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val heroAccent: Color,
    val hairline: Color,
    val glassSurface: Color,
    val scrim: Color,
    val isDark: Boolean
)

private val LightFinanceColors = SemanticFinanceColors(
    dueText = DueCrimson,
    dueContainer = DueLightContainer,
    onDueContainer = OnDueLightContainer,
    dueActionBg = DueCrimson,
    paidText = PaidGreen,
    paidContainer = PaidLightContainer,
    onPaidContainer = OnPaidLightContainer,
    paidActionBg = PaidGreen,
    destructiveActionBg = ErrorRed,
    onActionText = PureWhite,
    warning = WarningLight,
    heroStart = BrandEmeraldLight,
    heroEnd = BrandEmeraldDeep,
    onHero = PureWhite,
    heroAccent = GoldHighlight,
    hairline = WarmOutline,
    glassSurface = IvoryBg.copy(alpha = 0.78f),
    scrim = ScrimDark,
    isDark = false
)

private val DarkFinanceColors = SemanticFinanceColors(
    dueText = DarkDueRose,
    dueContainer = DarkDueContainer,
    onDueContainer = OnDarkDueContainer,
    dueActionBg = DueCrimson,
    paidText = DarkPaidGreen,
    paidContainer = DarkPaidContainer,
    onPaidContainer = OnDarkPaidContainer,
    paidActionBg = PaidGreen,
    destructiveActionBg = ErrorRed,
    onActionText = PureWhite,
    warning = WarningDark,
    heroStart = BrandEmerald,
    heroEnd = BrandEmeraldDarkDeep,
    onHero = PureWhite,
    heroAccent = GoldHighlight,
    hairline = ObsidianOutline,
    glassSurface = ObsidianBg.copy(alpha = 0.76f),
    scrim = ScrimDark,
    isDark = true
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val LightColorScheme = lightColorScheme(
    primary = BrandEmerald,
    onPrimary = PureWhite,
    primaryContainer = BrandEmeraldContainer,
    onPrimaryContainer = OnBrandEmeraldContainer,
    secondary = GoldLightText,
    onSecondary = PureWhite,
    secondaryContainer = GoldLightContainer,
    onSecondaryContainer = OnGoldLightContainer,
    tertiary = DueCrimson,
    onTertiary = PureWhite,
    tertiaryContainer = DueLightContainer,
    onTertiaryContainer = OnDueLightContainer,
    background = IvoryBg,
    onBackground = PineInk,
    surface = CardWhite,
    onSurface = PineInk,
    surfaceVariant = WarmRecessed,
    onSurfaceVariant = PineInkSecondary,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    inverseSurface = SnackbarDarkBg,
    inverseOnSurface = SnackbarLightText,
    inversePrimary = GoldWarm,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorLightContainer,
    onErrorContainer = OnErrorLightContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkBrandPrimary,
    onPrimary = DarkOnBrandPrimary,
    primaryContainer = DarkBrandContainer,
    onPrimaryContainer = DarkOnBrandContainer,
    secondary = GoldWarm,
    onSecondary = GoldDarkOn,
    secondaryContainer = GoldDarkContainer,
    onSecondaryContainer = OnGoldDarkContainer,
    tertiary = DarkDueRose,
    onTertiary = OnDueLightContainer,
    tertiaryContainer = DarkDueContainer,
    onTertiaryContainer = OnDarkDueContainer,
    background = ObsidianBg,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianInkSecondary,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    inverseSurface = SnackbarDarkElevatedBg,
    inverseOnSurface = SnackbarLightText,
    inversePrimary = GoldHighlight,
    error = DarkErrorCoral,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

val DueBookShapes = Shapes(
    small = RoundedCornerShape(DueBookDimens.RadiusSmall),
    medium = RoundedCornerShape(DueBookDimens.RadiusControl),
    large = RoundedCornerShape(DueBookDimens.RadiusCard),
    extraLarge = RoundedCornerShape(DueBookDimens.RadiusSheet)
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
