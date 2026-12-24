package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom geometric icons crafted specifically for omegame on a 24x24 optical grid.
 */
object OmegameIcons {

    /** Minimalist omega-gate mark representing the omegame unified library & vault. */
    val BrandMark: ImageVector by lazy {
        ImageVector.Builder(
            name = "OmegameBrandMark",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Square,
                strokeLineJoin = StrokeJoin.Miter,
            ) {
                moveTo(4f, 19f)
                lineTo(9f, 19f)
                lineTo(9f, 15.8f)
                arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15f, 15.8f)
                lineTo(15f, 19f)
                lineTo(20f, 19f)
            }
            path(
                fill = SolidColor(Color.White),
            ) {
                moveTo(10.5f, 11.5f)
                lineTo(13.5f, 11.5f)
                lineTo(12f, 14f)
                close()
            }
        }.build()
    }

    /** Crisp geometric price-tag mark for 100%-off game drops. */
    val DropTag: ImageVector by lazy {
        ImageVector.Builder(
            name = "OmegameDropTag",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 5f)
                lineTo(12.5f, 5f)
                lineTo(20f, 12.5f)
                lineTo(12.5f, 20f)
                lineTo(5f, 12.5f)
                lineTo(5f, 5f)
                close()
            }
            path(
                fill = SolidColor(Color.White),
            ) {
                moveTo(8.5f, 8.5f)
                arcTo(1.1f, 1.1f, 0f, true, true, 8.49f, 8.5f)
                close()
            }
        }.build()
    }

    /** Sharp shield-key emblem indicating verified authorized storefronts only. */
    val VerifiedStore: ImageVector by lazy {
        ImageVector.Builder(
            name = "OmegameVerifiedStore",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                lineTo(19f, 12.5f)
                curveTo(19f, 16.5f, 15.8f, 19.6f, 12f, 21f)
                curveTo(8.2f, 19.6f, 5f, 16.5f, 5f, 12.5f)
                lineTo(5f, 6f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15.2f, 9.8f)
            }
        }.build()
    }

    /** Downward step arrow indicating a historical price low. */
    val LowPriceMark: ImageVector by lazy {
        ImageVector.Builder(
            name = "OmegameLowPrice",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 8f)
                lineTo(9.5f, 13.5f)
                lineTo(13.5f, 9.5f)
                lineTo(20f, 16f)
                moveTo(15f, 16f)
                lineTo(20f, 16f)
                lineTo(20f, 11f)
            }
        }.build()
    }
}
