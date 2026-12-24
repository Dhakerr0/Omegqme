package com.example.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Centralized spacing, sizing, radii, and layout tokens for omegame.
 * Built on a disciplined 4dp/8dp grid with generous negative space.
 */
object DsSpace {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object DsRadius {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val pill = 999.dp
}

object DsStroke {
    val hairline = 1.dp
}

object DsSize {
    val touchTarget = 48.dp
    val ctaHeight = 52.dp
    val compactButton = 48.dp
    val iconSm = 16.dp
    val iconMd = 20.dp
    val iconLg = 24.dp
}

object DsLayout {
    val screenGutter = 16.dp
    val contentMaxWidth = 680.dp
    val authMaxWidth = 440.dp
    val wideBreakpoint = 600.dp
}
