package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Unified Matte Charcoal Surface Hierarchy (zero glassmorphism)
val CanvasBase = Color(0xFF0C0F12)
val SurfaceFlat = Color(0xFF13181E)
val SurfaceRaised = Color(0xFF1A212A)
val SurfaceHigh = Color(0xFF222B36)
val BorderHairline = Color(0xFF25303D)
val BorderSubtle = Color(0xFF1C2530)

// Cohesive Restrained Brand & Semantic Accents (no neon glow)
val BrandMint = Color(0xFF2DD493)
val BrandMintMuted = Color(0xFF112A22)
val AccentSteel = Color(0xFF60A5FA)
val AccentSteelMuted = Color(0xFF122338)
val StatusAmber = Color(0xFFE5A93B)
val StatusAmberMuted = Color(0xFF2A2110)
val StatusCoral = Color(0xFFF87171)
val StatusCoralMuted = Color(0xFF2D1618)

// High-Contrast WCAG AA+ Ink Tokens
val InkPrimary = Color(0xFFE8EEF5)
val InkSecondary = Color(0xFF9AA8B8)
val InkTertiary = Color(0xFF7B8B9E)
val InkOnMint = Color(0xFF052016)
val InkOnSteel = Color(0xFF071A2E)
val InkOnAmber = Color(0xFF241803)

// Legacy aliases mapped onto the unified palette so all components stay cohesive
val ObsidianVoid = CanvasBase
val SlateSurface = SurfaceFlat
val SlateElevated = SurfaceRaised
val SlateHigh = SurfaceHigh
val SlateBorder = BorderHairline
val ElectricEmerald = BrandMint
val EmeraldDim = BrandMintMuted
val SignalCyan = AccentSteel
val CyanDim = AccentSteelMuted
val CountdownAmber = StatusAmber
val AmberDim = StatusAmberMuted
val CoralCrimson = StatusCoral
val CrimsonDim = StatusCoralMuted
val InkOnEmerald = InkOnMint
val InkOnCyan = InkOnSteel
val InkOnAmberAlias = InkOnAmber

// Restrained Storefront Accent Palette (desaturated, harmonious on matte dark surfaces)
val StoreSteam = Color(0xFF7EB4DA)
val StoreEpic = Color(0xFFC8D2DC)
val StoreGog = Color(0xFFB39AD9)
val StorePlayStation = Color(0xFF6EA3E6)
val StoreXbox = Color(0xFF5DC983)
val StoreNintendo = Color(0xFFE07A7A)
val StoreGooglePlay = Color(0xFF5CC8A4)
val StoreAppStore = Color(0xFF82B3EC)
