package com.miori.shared.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.max

@Immutable
enum class WindowSizeTier {
    COMPACT,
    MEDIUM,
    EXPANDED;

    companion object {
        fun fromWidth(width: Dp): WindowSizeTier = when {
            width < 600.dp -> COMPACT
            width <= 1024.dp -> MEDIUM
            else -> EXPANDED
        }
    }
}

/**
 * Deterministic grid column calculator replacing manual column sliders with consistent
 * card density across Compact mobile, foldable Medium, and Expanded tablet/Desktop windows.
 */
object ResponsiveGridMatrix {

    fun calculateColumns(
        availableWidthDp: Float,
        compactCards: Boolean = false,
        horizontalPaddingDp: Float = 32f,
        spacingDp: Float = 12f,
    ): Int {
        val idealWidth = if (compactCards) 122f else 144f
        val netWidth = (availableWidthDp - horizontalPaddingDp).coerceAtLeast(idealWidth)
        val raw = floor(((netWidth + spacingDp) / (idealWidth + spacingDp)).toDouble()).toInt()
        return max(2, raw)
    }
}
