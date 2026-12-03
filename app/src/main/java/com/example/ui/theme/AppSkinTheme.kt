package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * AppSkinTheme definition with distinct visual identities and color palettes.
 * Default Slate matches the crisp Modern Light aesthetic.
 */
enum class AppSkinTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val primaryColor: Color,
    val surfaceColor: Color,
    val isDark: Boolean
) {
    DEFAULT_SLATE(
        id = "slate",
        title = "Modern Light",
        subtitle = "Clean minimalist white & modern contrast",
        badgeLabel = "ML",
        primaryColor = Color(0xFF0D0D0D),
        surfaceColor = Color(0xFFFFFFFF),
        isDark = false
    ),
    MIDNIGHT_CYBER(
        id = "midnight_cyber",
        title = "Midnight Cyber",
        subtitle = "Deep dark surface with neon cyan accents",
        badgeLabel = "MC",
        primaryColor = Color(0xFF06B6D4),
        surfaceColor = Color(0xFF0F172A),
        isDark = true
    ),
    EMERALD_MINT(
        id = "emerald_mint",
        title = "Emerald Forest",
        subtitle = "Fresh emerald green & calming contrast",
        badgeLabel = "EF",
        primaryColor = Color(0xFF059669),
        surfaceColor = Color(0xFFF0FDF4),
        isDark = false
    ),
    ROYAL_AMETHYST(
        id = "royal_amethyst",
        title = "Royal Amethyst",
        subtitle = "Rich luxury purple with refined character",
        badgeLabel = "RA",
        primaryColor = Color(0xFF7C3AED),
        surfaceColor = Color(0xFFFAF5FF),
        isDark = false
    ),
    SUNSET_EMBER(
        id = "sunset_ember",
        title = "Sunset Amber",
        subtitle = "Warm sunset orange & coral tones",
        badgeLabel = "SA",
        primaryColor = Color(0xFFEA580C),
        surfaceColor = Color(0xFFFFF7ED),
        isDark = false
    ),
    AMOLED_NOIR(
        id = "amoled_noir",
        title = "Modern Dark (AMOLED)",
        subtitle = "Sleek pure black & battery friendly",
        badgeLabel = "AD",
        primaryColor = Color(0xFFECECEC),
        surfaceColor = Color(0xFF000000),
        isDark = true
    );

    companion object {
        fun fromId(id: String): AppSkinTheme {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT_SLATE
        }
    }
}

val ChatGptVoiceBlue = Color(0xFF2F6BFF)

/**
 * Generate Material3 ColorScheme based on the selected AppSkinTheme.
 */
fun getSkinColorScheme(skin: AppSkinTheme): ColorScheme {
    return when (skin) {
        AppSkinTheme.DEFAULT_SLATE -> lightColorScheme(
            primary = Color(0xFF0D0D0D),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF4F4F4),
            onPrimaryContainer = Color(0xFF0D0D0D),
            secondary = Color(0xFF2F6BFF),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEFF4FF),
            onSecondaryContainer = Color(0xFF1E40AF),
            background = Color(0xFFFFFFFF),
            onBackground = Color(0xFF0D0D0D),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0D0D0D),
            surfaceVariant = Color(0xFFF4F4F4),
            onSurfaceVariant = Color(0xFF5D5D5D),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFAFAFA),
            surfaceContainer = Color(0xFFF7F7F8),
            surfaceContainerHigh = Color(0xFFF1F1F3),
            surfaceContainerHighest = Color(0xFFEAEAEF),
            outline = Color(0xFFE2E2E5),
            outlineVariant = Color(0xFFECECEF)
        )
        AppSkinTheme.MIDNIGHT_CYBER -> darkColorScheme(
            primary = Color(0xFF06B6D4),
            onPrimary = Color(0xFF083344),
            primaryContainer = Color(0xFF164E63),
            onPrimaryContainer = Color(0xFFCFFAFE),
            secondary = Color(0xFF38BDF8),
            onSecondary = Color(0xFF082F49),
            background = Color(0xFF0B0F19),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF111827),
            onSurface = Color(0xFFF9FAFB),
            surfaceVariant = Color(0xFF1F2937),
            onSurfaceVariant = Color(0xFF9CA3AF),
            surfaceContainerLowest = Color(0xFF090D16),
            surfaceContainerLow = Color(0xFF0F172A),
            surfaceContainer = Color(0xFF151F33),
            surfaceContainerHigh = Color(0xFF1B2740),
            surfaceContainerHighest = Color(0xFF233252),
            outline = Color(0xFF334155),
            outlineVariant = Color(0xFF1E293B)
        )
        AppSkinTheme.EMERALD_MINT -> lightColorScheme(
            primary = Color(0xFF059669),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD1FAE5),
            onPrimaryContainer = Color(0xFF064E3B),
            background = Color(0xFFF9FCF9),
            onBackground = Color(0xFF064E3B),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF134E4A),
            surfaceVariant = Color(0xFFE6F4EA),
            onSurfaceVariant = Color(0xFF047857),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF3FBF6),
            surfaceContainer = Color(0xFFECF8F0),
            surfaceContainerHigh = Color(0xFFE3F3E8),
            surfaceContainerHighest = Color(0xFFD7EDE0),
            outline = Color(0xFFA7F3D0),
            outlineVariant = Color(0xFFD1FAE5)
        )
        AppSkinTheme.ROYAL_AMETHYST -> lightColorScheme(
            primary = Color(0xFF7C3AED),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEDE9FE),
            onPrimaryContainer = Color(0xFF4C1D95),
            background = Color(0xFFFAF8FF),
            onBackground = Color(0xFF2E1065),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF2E1065),
            surfaceVariant = Color(0xFFF3E8FF),
            onSurfaceVariant = Color(0xFF6D28D9),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFAF5FF),
            surfaceContainer = Color(0xFFF5EEFF),
            surfaceContainerHigh = Color(0xFFEDE4FF),
            surfaceContainerHighest = Color(0xFFE5D9FF),
            outline = Color(0xFFDDD6FE),
            outlineVariant = Color(0xFFEDE9FE)
        )
        AppSkinTheme.SUNSET_EMBER -> lightColorScheme(
            primary = Color(0xFFEA580C),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFEDD5),
            onPrimaryContainer = Color(0xFF7C2D12),
            background = Color(0xFFFFFDFB),
            onBackground = Color(0xFF431407),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF431407),
            surfaceVariant = Color(0xFFFFEAD5),
            onSurfaceVariant = Color(0xFFC2410C),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFF8F1),
            surfaceContainer = Color(0xFFFFF1E4),
            surfaceContainerHigh = Color(0xFFFFE9D6),
            surfaceContainerHighest = Color(0xFFFFE0C4),
            outline = Color(0xFFFED7AA),
            outlineVariant = Color(0xFFFFEDD5)
        )
        AppSkinTheme.AMOLED_NOIR -> darkColorScheme(
            primary = Color(0xFFECECEC),
            onPrimary = Color(0xFF0D0D0D),
            primaryContainer = Color(0xFF212121),
            onPrimaryContainer = Color(0xFFF8FAFC),
            secondary = Color(0xFF2F6BFF),
            onSecondary = Color(0xFFFFFFFF),
            background = Color(0xFF0D0D0D),
            onBackground = Color(0xFFECECEC),
            surface = Color(0xFF171717),
            onSurface = Color(0xFFF5F5F5),
            surfaceVariant = Color(0xFF212121),
            onSurfaceVariant = Color(0xFFA3A3A3),
            surfaceContainerLowest = Color(0xFF050505),
            surfaceContainerLow = Color(0xFF141414),
            surfaceContainer = Color(0xFF1B1B1B),
            surfaceContainerHigh = Color(0xFF232323),
            surfaceContainerHighest = Color(0xFF2B2B2B),
            outline = Color(0xFF2E2E2E),
            outlineVariant = Color(0xFF222222)
        )
    }
}
