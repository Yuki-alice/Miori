package com.miori.core.ui.layout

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
 * Determines when the app shell switches from bottom navigation to a slim side NavigationRail
 * and uses compact SmallTopAppBar headers (aligned with Android large-screen tablet ergonomics).
 */
fun shouldUseNavigationRail(widthDp: Float, heightDp: Float): Boolean =
    widthDp >= 840f || (widthDp >= 600f && heightDp > 0f && heightDp / widthDp < 1.2f)

fun shouldUseNavigationRail(width: Dp, height: Dp): Boolean =
    shouldUseNavigationRail(width.value, height.value)

/**
 * Deterministic grid and multi-column list calculator across Compact phone, Medium foldable/tablet,
 * and Expanded Desktop viewports.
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

    /**
     * Multi-column list count for History, Updates, Downloads, and Categories on wide screens.
     */
    fun calculateListColumns(availableWidthDp: Float): Int = when {
        availableWidthDp < 640f -> 1
        availableWidthDp < 1080f -> 2
        else -> 3
    }
}
