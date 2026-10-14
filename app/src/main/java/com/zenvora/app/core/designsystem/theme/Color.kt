package com.zenvora.app.core.designsystem.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ==========================================
// ZENVORA CORE BRAND & GRADIENTS (DESIGN.md)
val PrimaryAccent = Color(0xFF2D5FD8)          // Royal Blue
val SecondaryAccent = Color(0xFF4FC3F0)        // Sky Cyan
val RoyalBlue = PrimaryAccent
val SkyCyan = SecondaryAccent

val BrandSignatureGradient = Brush.linearGradient(
    colors = listOf(PrimaryAccent, SecondaryAccent)
)

// Legacy Brand Aliases
val ZenvoraBlue = Color(0xFF1E3A8A)           // Deep Zenvora Navy Blue
val ZenvoraElectricBlue = PrimaryAccent       // Electric Accent Blue (#2D5FD8)
val ZenvoraCyan = SecondaryAccent             // Cyan Accent (#4FC3F0)
val ZenvoraTeal = Color(0xFF0D9488)           // Teal Accent
val ZenvoraViolet = Color(0xFF7C3AED)         // Soft Violet / Purple Accent
val ZenvoraIndigo = Color(0xFF6366F1)         // Indigo Subtle Tone
val ZenvoraEmerald = Color(0xFF10B981)        // Controlled Emerald Success
val ZenvoraAmber = Color(0xFFF59E0B)          // Warm Amber Warning
val ZenvoraCoral = Color(0xFFEF4444)          // Coral / Red PDF Accent

// ==========================================
// MATERIAL 3 SPECIFICATION TOKENS (DESIGN.md)
// ==========================================
val M3Surface = Color(0xFFFAF8FF)
val M3SurfaceDim = Color(0xFFCFD9FD)
val M3SurfaceBright = Color(0xFFFAF8FF)
val M3SurfaceContainerLowest = Color(0xFFFFFFFF)
val M3SurfaceContainerLow = Color(0xFFF2F3FF)
val M3SurfaceContainer = Color(0xFFEAEDFF)
val M3SurfaceContainerHigh = Color(0xFFE2E7FF)
val M3SurfaceContainerHighest = Color(0xFFDAE2FF)

val M3OnSurface = Color(0xFF101A35)
val M3OnSurfaceVariant = Color(0xFF434654)
val M3InverseSurface = Color(0xFF26304B)
val M3InverseOnSurface = Color(0xFFEEF0FF)

val M3Outline = Color(0xFF737685)
val M3OutlineVariant = Color(0xFFC3C6D6)
val M3SurfaceTint = Color(0xFF1F55CE)

val M3Primary = Color(0xFF0045BC)
val M3OnPrimary = Color(0xFFFFFFFF)
val M3PrimaryContainer = Color(0xFF2D5FD8)
val M3OnPrimaryContainer = Color(0xFFE2E6FF)
val M3InversePrimary = Color(0xFFB4C5FF)

val M3Secondary = Color(0xFF006684)
val M3OnSecondary = Color(0xFFFFFFFF)
val M3SecondaryContainer = Color(0xFF5FD0FE)
val M3OnSecondaryContainer = Color(0xFF005872)

val M3Tertiary = Color(0xFF005C3E)
val M3OnTertiary = Color(0xFFFFFFFF)
val M3TertiaryContainer = Color(0xFF007751)
val M3OnTertiaryContainer = Color(0xFF83FFC6)

val M3Error = Color(0xFFBA1A1A)
val M3OnError = Color(0xFFFFFFFF)
val M3ErrorContainer = Color(0xFFFFDAD6)
val M3OnErrorContainer = Color(0xFF93000A)

// ==========================================
// SURFACES & THEMING MODES (DESIGN.md)
// ==========================================
// Light Mode Canvas & Surfaces (Level 0, 1, 2)
val LightCanvas = Color(0xFFF6F8FC)            // Cool Off-White Canvas (Level 0)
val LightSurfaceCard = Color(0xFFFFFFFF)       // Surface Card (Level 1)
val LightSurfaceElevated = Color(0xFFFFFFFF)   // Elevated Surface (Level 2)
val LightBorder = Color(0xFFE2E8F0)            // Border base
val LightBorderTranslucent = Color(0xCCE2E8F0) // 1px solid rgba(226, 232, 240, 0.8)
val LightTextPrimary = Color(0xFF1B2540)       // Deep Navy
val LightTextSecondary = Color(0xFF64708A)     // Slate
val LightTextTertiary = Color(0xFF94A3B8)      // Slate 400

// Dark Mode Canvas & Surfaces (Level 0, 1, 2, 3)
val DarkCanvas = Color(0xFF0E1424)             // Deep Space Navy (Level 0)
val DarkSurfaceCard = Color(0xFF161D33)        // Dark Surface Container (Level 1)
val DarkSurfaceActive = Color(0xFF1B2540)      // Active / Scrolled App Bar (Level 2)
val DarkSurfaceElevated = Color(0xFF1F2947)    // Elevated Modal / Bottom Sheet (Level 3)
val DarkBorder = Color(0x0DFFFFFF)             // 1px solid rgba(255, 255, 255, 0.05)
val DarkBorderHighlight = Color(0x14FFFFFF)    // Top highlight border
val DarkTextPrimary = Color(0xFFF8FAFC)        // Crisp white slate 50
val DarkTextSecondary = Color(0xFF94A3B8)      // Slate 400
val DarkTextTertiary = Color(0xFF64748B)       // Slate 500

// Aliases for consistent naming
val TextPrimaryLight = LightTextPrimary
val TextSecondaryLight = LightTextSecondary
val TextTertiaryLight = LightTextTertiary
val TextPrimaryDark = DarkTextPrimary
val TextSecondaryDark = DarkTextSecondary
val TextTertiaryDark = DarkTextTertiary

// Atmospheric Occlusion Shadows (DESIGN.md)
val ShadowOcclusionLight = Color(0x142D5FD8)   // rgba(45, 95, 216, 0.08)
val ShadowOcclusionDark = Color(0x99000000)    // rgba(0, 0, 0, 0.6)

// ==========================================
// CATEGORICAL DOCUMENT CHIPS & BADGES (DESIGN.md)
// ==========================================
val CategoryIdentity = Color(0xFF2D5FD8)       // Blue (Identity & Legal)
val CategoryFinance = Color(0xFF10B981)        // Emerald (Finance & Taxes)
val CategoryEducation = Color(0xFF8B5CF6)      // Violet (Education & Diplomas)
val CategoryBusiness = Color(0xFFF59E0B)       // Amber (Business & Contracts)
val CategoryCertificates = Color(0xFF0D9488)   // Teal (Certificates & Licenses)
val CategoryUnsorted = Color(0xFF64748B)       // Slate (Unsorted / Other)

// Semantic State System (DESIGN.md)
val SemanticSuccess = Color(0xFF22C55E)
val SemanticWarning = Color(0xFFF59E0B)
val SemanticError = Color(0xFFEF4444)

// Document Type Accents (compatible with existing code)
val DocAccentPdf = Color(0xFFE11D48)
val DocAccentImage = CategoryEducation
val DocAccentIdentity = CategoryIdentity
val DocAccentEducation = CategoryEducation
val DocAccentFinance = CategoryFinance
val DocAccentBusiness = CategoryBusiness
val DocAccentGovernment = Color(0xFF0284C7)
val DocAccentCertificate = CategoryCertificates
val DocAccentReceipt = CategoryFinance
val DocAccentMedical = Color(0xFFEF4444)
val DocAccentOther = CategoryUnsorted

// Legacy/Compatibility Bindings
val LightBackground = LightCanvas
val LightBackgroundSubtle = Color(0xFFF1F5F9)
val LightSurface = LightSurfaceCard
val LightGlassSurface = Color(0xF2FFFFFF)
val LightGlassSurfaceElevated = Color(0xFAFFFFFF)
val LightGlassBorder = LightBorderTranslucent
val LightGlassBorderHighlight = Color(0x66CBD5E1)

val DarkBackground = DarkCanvas
val DarkBackgroundSubtle = Color(0xFF0F172A)
val DarkSurface = DarkSurfaceCard
val DarkGlassSurface = Color(0xD9162238)
val DarkGlassSurfaceElevated = Color(0xF21C2B45)
val DarkGlassBorder = Color(0x33475569)
val DarkGlassBorderHighlight = Color(0x6664748B)

val AmbientGlowBlue = Color(0x1F2563EB)
val AmbientGlowViolet = Color(0x1F7C3AED)
val AmbientGlowCyan = Color(0x1A06B6D4)

val GlassOverlayDark = DarkGlassSurface
val GlassOverlayLight = LightGlassSurface
val SlatePrimary = PrimaryAccent
val SlatePrimaryVariant = Color(0xFF1E3A8A)
val SlateAccent = SecondaryAccent
val SlateBackgroundLight = LightBackground
val SlateSurfaceLight = LightSurface
val SlateSurfaceVariantLight = LightBackgroundSubtle
val SlateTextPrimaryLight = LightTextPrimary
val SlateTextSecondaryLight = LightTextSecondary
val SlateBorderLight = LightGlassBorder
val SlateBackgroundDark = DarkBackground
val SlateSurfaceDark = DarkSurface
val SlateSurfaceVariantDark = DarkBackgroundSubtle
val SlateTextPrimaryDark = DarkTextPrimary
val SlateTextSecondaryDark = DarkTextSecondary
val SlateBorderDark = DarkGlassBorder
val StatusSuccess = SemanticSuccess
val StatusWarning = SemanticWarning
val StatusError = SemanticError
val StatusInfo = PrimaryAccent
val DocAccentSuccess = SemanticSuccess

val CategoryAccentIdentity = CategoryIdentity
val CategoryAccentEducation = CategoryEducation
val CategoryAccentFinance = CategoryFinance
val CategoryAccentBusiness = CategoryBusiness
val CategoryAccentGovernment = DocAccentGovernment
val CategoryAccentLegal = Color(0xFF4F46E5)
val CategoryAccentMedical = DocAccentMedical
val CategoryAccentTax = CategoryCertificates
val CategoryAccentPersonal = Color(0xFFEC4899)
val CategoryAccentOther = CategoryUnsorted

fun getCategoryAccentColor(categoryId: String?): Color {
    if (categoryId == null) return CategoryUnsorted
    return when (categoryId.lowercase()) {
        "identity" -> CategoryAccentIdentity
        "education" -> CategoryAccentEducation
        "finance" -> CategoryAccentFinance
        "business" -> CategoryAccentBusiness
        "government" -> CategoryAccentGovernment
        "legal" -> CategoryAccentLegal
        "medical" -> CategoryAccentMedical
        "tax" -> CategoryAccentTax
        "personal" -> CategoryAccentPersonal
        "certificate" -> DocAccentCertificate
        "receipt" -> DocAccentReceipt
        "pdf" -> DocAccentPdf
        "image" -> DocAccentImage
        else -> CategoryAccentOther
    }
}

object ZenvoraColors {
    val Primary = PrimaryAccent
    val Secondary = SecondaryAccent
    val RoyalBlue = com.zenvora.app.core.designsystem.theme.RoyalBlue
    val SkyCyan = com.zenvora.app.core.designsystem.theme.SkyCyan
    val SignatureGradient = BrandSignatureGradient

    // Surfaces
    val CanvasLight = LightCanvas
    val CanvasDark = DarkCanvas
    val CardLight = LightSurfaceCard
    val CardDark = DarkSurfaceCard
    val ElevatedLight = LightSurfaceElevated
    val ElevatedDark = DarkSurfaceElevated

    // Text
    val TextPrimaryLight = LightTextPrimary
    val TextSecondaryLight = LightTextSecondary
    val TextTertiaryLight = LightTextTertiary
    val TextPrimaryDark = DarkTextPrimary
    val TextSecondaryDark = DarkTextSecondary
    val TextTertiaryDark = DarkTextTertiary

    // Semantic
    val Success = SemanticSuccess
    val Warning = SemanticWarning
    val Error = SemanticError

    // Categories
    val Identity = CategoryIdentity
    val Finance = CategoryFinance
    val Education = CategoryEducation
    val Business = CategoryBusiness
    val Certificates = CategoryCertificates
    val Unsorted = CategoryUnsorted
}

// ==========================================
// CENTRALIZED SEMANTIC COLOR PALETTE
// ==========================================
@androidx.compose.runtime.Immutable
data class ZenvoraColorScheme(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceElevated: Color,
    val surfaceActive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val border: Color,
    val borderHighlight: Color,
    val divider: Color,
    val primary: Color,
    val secondary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val inputBackground: Color,
    val inputBorder: Color,
    val inputPlaceholder: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color
) {
    val textMuted: Color get() = textTertiary
}

val ZenvoraLightColors = ZenvoraColorScheme(
    isDark = false,
    canvas = LightCanvas,                       // #F6F8FC Cool Off-White Canvas (Level 0)
    surface = Color(0xFFFFFFFF),                // #FFFFFF Surface Card (Level 1)
    surfaceVariant = Color(0xFFF1F5F9),         // #F1F5F9 Level 2 Secondary Surface
    surfaceElevated = Color(0xFFFFFFFF),        // #FFFFFF Level 3 Elevated Dialogs & Sheets
    surfaceActive = Color(0xFFE2E8F0),          // Level 2 Active States
    textPrimary = LightTextPrimary,             // #1B2540 Deep Crisp Navy
    textSecondary = LightTextSecondary,         // #64708A Slate
    textTertiary = LightTextTertiary,           // #94A3B8 Slate 400
    border = LightBorder,                       // #E2E8F0
    borderHighlight = Color(0xFFCBD5E1),        // Slightly darker border for contrast
    divider = Color(0xFFE2E8F0),
    primary = PrimaryAccent,                    // #2D5FD8 Royal Blue
    secondary = SecondaryAccent,                // #4FC3F0 Sky Cyan
    primaryContainer = Color(0xFFE2E6FF),
    onPrimaryContainer = PrimaryAccent,
    inputBackground = Color(0xFFFFFFFF),        // #FFFFFF Crisp input background
    inputBorder = LightBorder,                  // #E2E8F0
    inputPlaceholder = LightTextSecondary,      // #64708A
    success = SemanticSuccess,                  // #22C55E
    warning = SemanticWarning,                  // #F59E0B
    error = SemanticError,                      // #EF4444
    info = PrimaryAccent
)

val ZenvoraDarkColors = ZenvoraColorScheme(
    isDark = true,
    canvas = DarkCanvas,                        // #0E1424 Deep Space Navy Level 0
    surface = DarkSurfaceCard,                  // #161D33 Surface Container Level 1
    surfaceVariant = DarkSurfaceActive,         // #1B2540 Active Surface Level 2
    surfaceElevated = DarkSurfaceElevated,      // #1F2947 Elevated Surface Level 3
    surfaceActive = DarkSurfaceActive,          // #1B2540
    textPrimary = DarkTextPrimary,              // #F8FAFC Crisp white slate 50
    textSecondary = DarkTextSecondary,          // #94A3B8 Slate 400
    textTertiary = DarkTextTertiary,            // #64748B Slate 500
    border = Color(0x1FFFFFFF),                 // 12% white outline
    borderHighlight = Color(0x28FFFFFF),        // 16% white top highlight
    divider = Color(0x14FFFFFF),
    primary = PrimaryAccent,                    // #2D5FD8
    secondary = SecondaryAccent,                // #4FC3F0
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = Color(0xFFE2E6FF),
    inputBackground = DarkSurfaceCard,          // #161D33
    inputBorder = Color(0x28FFFFFF),
    inputPlaceholder = DarkTextSecondary,
    success = SemanticSuccess,
    warning = SemanticWarning,
    error = SemanticError,
    info = PrimaryAccent
)

val LocalZenvoraColors = androidx.compose.runtime.staticCompositionLocalOf<ZenvoraColorScheme> {
    ZenvoraLightColors
}

