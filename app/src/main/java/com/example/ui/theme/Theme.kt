package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class OmegameThemeOption(
    val id: String,
    val name: String,
    val subtitle: String,
    val coinCost: Long,
    val isLight: Boolean,
    val previewSurface: Color,
    val previewAccent: Color,
)

object OmegameThemes {
    val DEFAULT_ID = "mint"
    val FREE_IDS = setOf("mint", "steel", "slate_light")

    val all: List<OmegameThemeOption> = listOf(
        OmegameThemeOption(
            id = "mint",
            name = "Omegame Mint",
            subtitle = "Matte charcoal & calm mint",
            coinCost = 0L,
            isLight = false,
            previewSurface = CanvasBase,
            previewAccent = BrandMint,
        ),
        OmegameThemeOption(
            id = "steel",
            name = "Arctic Steel",
            subtitle = "Slate charcoal & crisp blue",
            coinCost = 0L,
            isLight = false,
            previewSurface = CanvasBase,
            previewAccent = AccentSteel,
        ),
        OmegameThemeOption(
            id = "slate_light",
            name = "Paper Slate",
            subtitle = "Clean daylight matte theme",
            coinCost = 0L,
            isLight = true,
            previewSurface = Color(0xFFF4F6F9),
            previewAccent = Color(0xFF0E8A5E),
        ),
        OmegameThemeOption(
            id = "amber",
            name = "Solar Amber",
            subtitle = "Obsidian base & warm gold",
            coinCost = 150L,
            isLight = false,
            previewSurface = Color(0xFF100E0B),
            previewAccent = StatusAmber,
        ),
        OmegameThemeOption(
            id = "crimson",
            name = "Obsidian Crimson",
            subtitle = "Carbon dark & muted coral",
            coinCost = 200L,
            isLight = false,
            previewSurface = Color(0xFF110D0E),
            previewAccent = StatusCoral,
        ),
        OmegameThemeOption(
            id = "emerald",
            name = "Emerald Vault",
            subtitle = "Deep forest matte & bright emerald",
            coinCost = 250L,
            isLight = false,
            previewSurface = Color(0xFF0A110E),
            previewAccent = Color(0xFF10B981),
        ),
        OmegameThemeOption(
            id = "cobalt",
            name = "Cobalt Night",
            subtitle = "Midnight slate & electric sky",
            coinCost = 300L,
            isLight = false,
            previewSurface = Color(0xFF0B0E14),
            previewAccent = Color(0xFF4C9AFF),
        ),
        OmegameThemeOption(
            id = "copper",
            name = "Forged Copper",
            subtitle = "Warm charcoal & burnished bronze",
            coinCost = 350L,
            isLight = false,
            previewSurface = Color(0xFF120E0C),
            previewAccent = Color(0xFFE07A5F),
        ),
        OmegameThemeOption(
            id = "mono",
            name = "Stealth Mono",
            subtitle = "Pure obsidian & stark silver",
            coinCost = 400L,
            isLight = false,
            previewSurface = Color(0xFF09090B),
            previewAccent = Color(0xFFE4E4E7),
        ),
    )

    fun byId(id: String): OmegameThemeOption = all.firstOrNull { it.id == id } ?: all.first()
}

private val MintDarkScheme = darkColorScheme(
    primary = BrandMint,
    onPrimary = InkOnMint,
    primaryContainer = BrandMintMuted,
    onPrimaryContainer = BrandMint,
    secondary = AccentSteel,
    onSecondary = InkOnSteel,
    secondaryContainer = AccentSteelMuted,
    onSecondaryContainer = AccentSteel,
    tertiary = StatusAmber,
    onTertiary = InkOnAmber,
    tertiaryContainer = StatusAmberMuted,
    onTertiaryContainer = StatusAmber,
    error = StatusCoral,
    onError = StatusCoralMuted,
    errorContainer = StatusCoralMuted,
    onErrorContainer = StatusCoral,
    background = CanvasBase,
    onBackground = InkPrimary,
    surface = SurfaceFlat,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceRaised,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = CanvasBase,
    surfaceContainerLow = SurfaceFlat,
    surfaceContainer = SurfaceRaised,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = BorderHairline,
    outline = BorderHairline,
    outlineVariant = BorderSubtle,
)

private val SteelDarkScheme = MintDarkScheme.copy(
    primary = AccentSteel,
    onPrimary = InkOnSteel,
    primaryContainer = AccentSteelMuted,
    onPrimaryContainer = AccentSteel,
    secondary = BrandMint,
    onSecondary = InkOnMint,
    secondaryContainer = BrandMintMuted,
    onSecondaryContainer = BrandMint,
)

private val AmberDarkScheme = MintDarkScheme.copy(
    background = Color(0xFF100E0B),
    surface = Color(0xFF171410),
    surfaceVariant = Color(0xFF201B15),
    surfaceContainerLowest = Color(0xFF100E0B),
    surfaceContainerLow = Color(0xFF171410),
    surfaceContainer = Color(0xFF201B15),
    surfaceContainerHigh = Color(0xFF2A231B),
    outline = Color(0xFF3A3126),
    outlineVariant = Color(0xFF2A221A),
    primary = StatusAmber,
    onPrimary = InkOnAmber,
    primaryContainer = StatusAmberMuted,
    onPrimaryContainer = StatusAmber,
    secondary = BrandMint,
    onSecondary = InkOnMint,
    secondaryContainer = BrandMintMuted,
    onSecondaryContainer = BrandMint,
)

private val CrimsonDarkScheme = MintDarkScheme.copy(
    background = Color(0xFF110D0E),
    surface = Color(0xFF181214),
    surfaceVariant = Color(0xFF22191C),
    surfaceContainerLowest = Color(0xFF110D0E),
    surfaceContainerLow = Color(0xFF181214),
    surfaceContainer = Color(0xFF22191C),
    surfaceContainerHigh = Color(0xFF2E2226),
    outline = Color(0xFF3F2E34),
    outlineVariant = Color(0xFF2D2025),
    primary = StatusCoral,
    onPrimary = Color(0xFF2A0808),
    primaryContainer = StatusCoralMuted,
    onPrimaryContainer = StatusCoral,
    secondary = AccentSteel,
    onSecondary = InkOnSteel,
    secondaryContainer = AccentSteelMuted,
    onSecondaryContainer = AccentSteel,
)

private val PaperLightScheme = lightColorScheme(
    primary = Color(0xFF0E8A5E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9F2E7),
    onPrimaryContainer = Color(0xFF084B33),
    secondary = Color(0xFF2563EB),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF4F6F9),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEAEEF4),
    onSurfaceVariant = Color(0xFF4B5563),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFEEF2F6),
    surfaceContainerHigh = Color(0xFFE5EAF0),
    surfaceContainerHighest = Color(0xFFD8E0E8),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
)

private val EmeraldDarkScheme = MintDarkScheme.copy(
    background = Color(0xFF0A110E),
    surface = Color(0xFF101A15),
    surfaceVariant = Color(0xFF16241D),
    surfaceContainerLowest = Color(0xFF0A110E),
    surfaceContainerLow = Color(0xFF101A15),
    surfaceContainer = Color(0xFF16241D),
    surfaceContainerHigh = Color(0xFF1D3027),
    outline = Color(0xFF284336),
    outlineVariant = Color(0xFF1F342A),
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF042218),
    primaryContainer = Color(0xFF0D2E22),
    onPrimaryContainer = Color(0xFF34D399),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF041C2B),
    secondaryContainer = Color(0xFF0E2A3A),
    onSecondaryContainer = Color(0xFF7DD3FC),
)

private val CobaltDarkScheme = MintDarkScheme.copy(
    background = Color(0xFF0B0E14),
    surface = Color(0xFF121722),
    surfaceVariant = Color(0xFF182030),
    surfaceContainerLowest = Color(0xFF0B0E14),
    surfaceContainerLow = Color(0xFF121722),
    surfaceContainer = Color(0xFF182030),
    surfaceContainerHigh = Color(0xFF202A3F),
    outline = Color(0xFF2C3A56),
    outlineVariant = Color(0xFF222D42),
    primary = Color(0xFF4C9AFF),
    onPrimary = Color(0xFF04162F),
    primaryContainer = Color(0xFF122645),
    onPrimaryContainer = Color(0xFF8AB8FF),
    secondary = BrandMint,
    onSecondary = InkOnMint,
    secondaryContainer = BrandMintMuted,
    onSecondaryContainer = BrandMint,
)

private val CopperDarkScheme = MintDarkScheme.copy(
    background = Color(0xFF120E0C),
    surface = Color(0xFF1A1411),
    surfaceVariant = Color(0xFF241C18),
    surfaceContainerLowest = Color(0xFF120E0C),
    surfaceContainerLow = Color(0xFF1A1411),
    surfaceContainer = Color(0xFF241C18),
    surfaceContainerHigh = Color(0xFF2F241F),
    outline = Color(0xFF42322B),
    outlineVariant = Color(0xFF322621),
    primary = Color(0xFFE07A5F),
    onPrimary = Color(0xFF2B0E07),
    primaryContainer = Color(0xFF381E17),
    onPrimaryContainer = Color(0xFFF2A089),
    secondary = StatusAmber,
    onSecondary = InkOnAmber,
    secondaryContainer = StatusAmberMuted,
    onSecondaryContainer = StatusAmber,
)

private val MonoDarkScheme = MintDarkScheme.copy(
    background = Color(0xFF09090B),
    surface = Color(0xFF121215),
    surfaceVariant = Color(0xFF1B1B20),
    surfaceContainerLowest = Color(0xFF09090B),
    surfaceContainerLow = Color(0xFF121215),
    surfaceContainer = Color(0xFF1B1B20),
    surfaceContainerHigh = Color(0xFF25252C),
    outline = Color(0xFF35353E),
    outlineVariant = Color(0xFF27272E),
    primary = Color(0xFFE4E4E7),
    onPrimary = Color(0xFF111113),
    primaryContainer = Color(0xFF27272C),
    onPrimaryContainer = Color(0xFFF4F4F5),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF111113),
    secondaryContainer = Color(0xFF202026),
    onSecondaryContainer = Color(0xFFD4D4D8),
)

val LootPulseShapes = Shapes(
    small = RoundedCornerShape(DsRadius.sm),
    medium = RoundedCornerShape(DsRadius.md),
    large = RoundedCornerShape(DsRadius.lg),
    extraLarge = RoundedCornerShape(DsRadius.lg),
)

@Composable
fun LootPulseTheme(
    themeId: String = OmegameThemes.DEFAULT_ID,
    content: @Composable () -> Unit,
) {
    val scheme = when (themeId) {
        "steel" -> SteelDarkScheme
        "slate_light" -> PaperLightScheme
        "amber" -> AmberDarkScheme
        "crimson" -> CrimsonDarkScheme
        "emerald" -> EmeraldDarkScheme
        "cobalt" -> CobaltDarkScheme
        "copper" -> CopperDarkScheme
        "mono" -> MonoDarkScheme
        else -> MintDarkScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = LootPulseTypography,
        shapes = LootPulseShapes,
        content = content,
    )
}
