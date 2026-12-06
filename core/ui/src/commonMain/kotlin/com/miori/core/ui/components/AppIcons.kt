package com.miori.core.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom crisp vector icons for domain destinations missing from the standard Miuix extended set.
 */
object AppIcons {
    /**
     * Bookshelf icon with standing books to visually distinguish the Library tab from the Profile person icon.
     */
    val LibraryBookshelf: ImageVector by lazy {
        ImageVector.Builder(
            name = "LibraryBookshelf",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            val stroke = SolidColor(Color.Black)
            // Left standing book
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 5.5f)
                lineTo(8.5f, 5.5f)
                lineTo(8.5f, 18.5f)
                lineTo(4.5f, 18.5f)
                close()
            }
            // Middle standing book
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.5f, 4.5f)
                lineTo(12.8f, 4.5f)
                lineTo(12.8f, 18.5f)
                lineTo(8.5f, 18.5f)
                close()
            }
            // Right slightly leaning book
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(13.8f, 6.2f)
                lineTo(17.7f, 5.2f)
                lineTo(20.6f, 17.6f)
                lineTo(16.7f, 18.5f)
                close()
            }
            // Shelf baseline
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3f, 20.2f)
                lineTo(21f, 20.2f)
            }
        }.build()
    }
}
