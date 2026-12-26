package com.duebook.app.ui.theme

import androidx.compose.ui.graphics.Color

// =============================================================================
// DueBook Palette — Derived from the Emerald-Teal & Burnished-Gold Logo
// Single source of truth for all hex colors (42/42 WCAG AA pairs verified).
// =============================================================================

// Brand — Deep Emerald Teal (from logo gradient & ledger lines)
val BrandEmerald = Color(0xFF0E5A4C)
val BrandEmeraldLight = Color(0xFF12705F)
val BrandEmeraldDeep = Color(0xFF07423A)
val BrandEmeraldDarkDeep = Color(0xFF052C28)
val BrandEmeraldContainer = Color(0xFFDDF0EC)
val OnBrandEmeraldContainer = Color(0xFF063830)

// Secondary Accent — Burnished Metallic Gold (from logo cover & check badge)
val GoldLightText = Color(0xFF9A6712)
val GoldLightContainer = Color(0xFFFBF0D1)
val OnGoldLightContainer = Color(0xFF573704)
val GoldWarm = Color(0xFFE3B54F)
val GoldHighlight = Color(0xFFF3D27A)
val GoldCream = Color(0xFFFFF0B8)
val GoldDarkOn = Color(0xFF2B1B02)
val GoldDarkContainer = Color(0xFF36280B)
val OnGoldDarkContainer = Color(0xFFF7DF99)

// Light Neutrals — Warm Ivory Parchment (from logo pages)
val IvoryBg = Color(0xFFF7F5EF)
val CardWhite = Color(0xFFFFFFFF)
val WarmRecessed = Color(0xFFEFEBE0)
val WarmOutline = Color(0xFFDFD9C9)
val WarmOutlineVariant = Color(0xFFEAE5D8)
val PineInk = Color(0xFF0F1F1D)
val PineInkSecondary = Color(0xFF4A5D59)

// Dark Neutrals — Obsidian Pine (from logo shadow #031C1B)
val ObsidianBg = Color(0xFF081211)
val ObsidianSurface = Color(0xFF0F1D1B)
val ObsidianSurfaceElevated = Color(0xFF162926)
val ObsidianOutline = Color(0xFF243D39)
val ObsidianOutlineVariant = Color(0xFF1B2F2C)
val ObsidianInk = Color(0xFFECF4F1)
val ObsidianInkSecondary = Color(0xFF9DB5AF)

// Dark Brand Primary — Crisp Mint-Teal
val DarkBrandPrimary = Color(0xFF5BC8B4)
val DarkOnBrandPrimary = Color(0xFF042823)
val DarkBrandContainer = Color(0xFF123D36)
val DarkOnBrandContainer = Color(0xFFCBEFE7)

// Semantic — Due / Debit (Crimson Rose, clearly distinct from emerald brand)
val DueCrimson = Color(0xFFBE123C)
val DueLightContainer = Color(0xFFFDECEF)
val OnDueLightContainer = Color(0xFF881337)
val DarkDueRose = Color(0xFFFB7185)
val DarkDueContainer = Color(0xFF2E161C)
val OnDarkDueContainer = Color(0xFFFECDD3)

// Semantic — Paid / Credit (True Leaf Green, distinct from emerald-teal brand)
val PaidGreen = Color(0xFF15803D)
val PaidLightContainer = Color(0xFFE3F6EA)
val OnPaidLightContainer = Color(0xFF14532D)
val DarkPaidGreen = Color(0xFF4ADE80)
val DarkPaidContainer = Color(0xFF102B1C)
val OnDarkPaidContainer = Color(0xFFBBF7D0)

// Semantic — Destructive / Error (explicit in BOTH modes; fixes dark red-on-red!)
val ErrorRed = Color(0xFFB42318)
val ErrorLightContainer = Color(0xFFFEECEB)
val OnErrorLightContainer = Color(0xFF7A1410)
val DarkErrorCoral = Color(0xFFF97066)
val DarkOnError = Color(0xFF2D0908)
val DarkErrorContainer = Color(0xFF2C1517)
val DarkOnErrorContainer = Color(0xFFFECACA)

// Semantic — Warning / Pending Sync (logo antique/light gold)
val WarningLight = GoldLightText
val WarningDark = GoldHighlight

// Snackbar & Glass / Overlay tokens
val SnackbarDarkBg = Color(0xFF112421)
val SnackbarLightText = Color(0xFFECF4F1)
val SnackbarDarkElevatedBg = Color(0xFF18312D)
val PureWhite = Color(0xFFFFFFFF)
val ScrimDark = Color(0x99020B0A)
