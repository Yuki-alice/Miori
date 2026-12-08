package com.miori.core.ui.layout

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.CoverGridDensity
import com.miori.core.ui.theme.AppSpacing
import kotlin.math.floor
import kotlin.math.max

/** A width with separate thresholds for first measurement, entering and leaving a layout. */
@Immutable
class WidthBreakpoint internal constructor(
    private val initial: Dp,
    private val exit: Dp,
    private val enter: Dp = initial,
    private val inclusive: Boolean = true,
) {
    fun isReached(width: Dp, wasReached: Boolean? = null): Boolean {
        if (wasReached == true) return width >= exit
        val threshold = if (wasReached == false) enter else initial
        return if (inclusive) width >= threshold else width > threshold
    }
}

/** Breakpoints for layout changes, independent of the maximum content widths. */
object WindowBreakpoints {
    /** First adaptive window tier, also the floor for a landscape navigation rail. */
    val MediumTier = WidthBreakpoint(initial = 600.dp, exit = 576.dp)

    /** Large-window tier for detail panes and larger minimum cover widths. */
    val ExpandedTier = WidthBreakpoint(initial = 1024.dp, exit = 1000.dp, inclusive = false)

    /** First threshold for extra columns on list pages. */
    val TwoColumnList = WidthBreakpoint(initial = 640.dp, exit = 616.dp)

    /** Second threshold for extra columns on list pages. */
    val ThreeColumnList = WidthBreakpoint(initial = 1080.dp, exit = 1056.dp)

    /** Wider controls shared by comic and novel readers. */
    val ReaderControls = WidthBreakpoint(initial = 720.dp, exit = 696.dp)

    /** Secondary pane on the reading statistics page. */
    val ReadingStatsColumns = WidthBreakpoint(initial = 820.dp, exit = 796.dp)

    /** Separate panes on Profile and Settings, and rail regardless of aspect ratio. */
    val TwoPane = WidthBreakpoint(initial = 840.dp, exit = 816.dp)

    /** Larger directory pane within the split settings layout. */
    val WideSettingsDirectory = WidthBreakpoint(initial = 1040.dp, exit = 1016.dp)

    /** Automatic expansion of a collapsible rail once its wide layout is already active. */
    val RailExpansion = WidthBreakpoint(initial = 1200.dp, exit = 1160.dp, enter = 1280.dp)

    /** First-measurement height-to-width threshold for landscape navigation. */
    internal const val RailLandscapeRatio = 1.2f

    /** Height-to-width threshold to start using the rail after a resize. */
    internal const val RailLandscapeEnterRatio = 1.15f

    /** Height-to-width threshold to return to bottom navigation after a resize. */
    internal const val RailLandscapeExitRatio = 1.25f
}

@Composable
private fun rememberHysteresis(calculate: (Boolean?) -> Boolean): Boolean {
    val previous = remember { mutableStateOf<Boolean?>(null) }
    val latestCalculation by rememberUpdatedState(calculate)
    val reached by remember {
        derivedStateOf(structuralEqualityPolicy()) { latestCalculation(previous.value) }
    }
    if (reached != previous.value) {
        SideEffect { previous.value = reached }
    }
    return reached
}

@Composable
fun rememberBreakpointReached(width: Dp, breakpoint: WidthBreakpoint): Boolean =
    rememberHysteresis { previous -> breakpoint.isReached(width, previous) }

@Immutable
enum class WindowSizeTier {
    COMPACT,
    MEDIUM,
    EXPANDED;

    companion object {
        fun fromWidth(width: Dp): WindowSizeTier = when {
            WindowBreakpoints.ExpandedTier.isReached(width) -> EXPANDED
            WindowBreakpoints.MediumTier.isReached(width) -> MEDIUM
            else -> COMPACT
        }
    }
}

@Composable
fun rememberWindowSizeTier(width: Dp): WindowSizeTier {
    val medium = rememberBreakpointReached(width, WindowBreakpoints.MediumTier)
    val expanded = rememberBreakpointReached(width, WindowBreakpoints.ExpandedTier)
    return when {
        expanded -> WindowSizeTier.EXPANDED
        medium -> WindowSizeTier.MEDIUM
        else -> WindowSizeTier.COMPACT
    }
}

/**
 * Determines when the app shell switches from bottom navigation to a slim side NavigationRail
 * and uses compact SmallTopAppBar headers (aligned with Android large-screen tablet ergonomics).
 */
fun shouldUseNavigationRail(widthDp: Float, heightDp: Float, wasUsingRail: Boolean? = null): Boolean {
    val landscapeRatio = when (wasUsingRail) {
        true -> WindowBreakpoints.RailLandscapeExitRatio
        false -> WindowBreakpoints.RailLandscapeEnterRatio
        null -> WindowBreakpoints.RailLandscapeRatio
    }
    val width = widthDp.dp
    return WindowBreakpoints.TwoPane.isReached(width, wasUsingRail) ||
        (WindowBreakpoints.MediumTier.isReached(width, wasUsingRail) &&
            heightDp > 0f && heightDp / widthDp < landscapeRatio)
}

fun shouldUseNavigationRail(width: Dp, height: Dp): Boolean =
    shouldUseNavigationRail(width.value, height.value)

@Composable
fun rememberUseNavigationRail(width: Dp, height: Dp): Boolean =
    rememberHysteresis { previous -> shouldUseNavigationRail(width.value, height.value, previous) }

/**
 * Cover grid sizing for the library and single-source catalogs.
 *
 * Uses [GridCells.Adaptive] so the column count follows the *measured* content width instead of
 * being derived from the window, and raises the minimum cover width as the viewport grows: wide
 * windows get fewer, larger covers rather than an ever-growing row of shrinking ones.
 */
object CoverGridDefaults {

    val compactMinCoverSize = 128.dp
    const val standardAspectRatio = 0.72f
    const val compactAspectRatio = 2f / 3f

    fun minCoverSize(
        tier: WindowSizeTier,
        compactCards: Boolean = false,
        density: CoverGridDensity = CoverGridDensity.STANDARD,
    ): Dp {
        if (density == CoverGridDensity.COMPACT) return compactMinCoverSize
        return when (tier) {
            WindowSizeTier.COMPACT -> if (compactCards) 100.dp else 112.dp
            WindowSizeTier.MEDIUM -> if (compactCards) 116.dp else 132.dp
            WindowSizeTier.EXPANDED -> if (compactCards) 136.dp else 152.dp
        }
    }

    fun cells(
        tier: WindowSizeTier,
        compactCards: Boolean = false,
        density: CoverGridDensity = CoverGridDensity.STANDARD,
    ): GridCells = GridCells.Adaptive(minSize = minCoverSize(tier, compactCards, density))

    fun horizontalGap(density: CoverGridDensity): Dp =
        if (density == CoverGridDensity.COMPACT) AppSpacing.xs else AppSpacing.m

    fun verticalGap(density: CoverGridDensity): Dp =
        if (density == CoverGridDensity.COMPACT) AppSpacing.compact else AppSpacing.l

    fun aspectRatio(density: CoverGridDensity): Float =
        if (density == CoverGridDensity.COMPACT) compactAspectRatio else standardAspectRatio
}

/**
 * Width tier of the hosting window, provided once at the app root so screens and shared components
 * can resolve adaptive paddings and grid sizes without threading `maxWidth` through every call.
 * Defaults to [WindowSizeTier.COMPACT] so isolated previews and tests stay phone-sized.
 */
val LocalWindowSizeTier = compositionLocalOf { WindowSizeTier.COMPACT }

val LocalCoverGridDensity = compositionLocalOf { CoverGridDensity.STANDARD }

/**
 * Horizontal page inset. Phones hug the screen edge; tablets and desktop get noticeably more air
 * so the capped content column does not look like it is floating in a gutter.
 */
val WindowSizeTier.paneHorizontalPadding: Dp
    get() = if (this == WindowSizeTier.COMPACT) AppSpacing.l else AppSpacing.xxl

/** Inset for card rows nested inside a pane, one step tighter than the pane itself. */
val WindowSizeTier.cardHorizontalPadding: Dp
    get() = if (this == WindowSizeTier.COMPACT) AppSpacing.l else AppSpacing.xl

/**
 * Multi-column list count for History, Updates, Downloads, and Categories on wide screens.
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

    fun calculateListColumns(availableWidthDp: Float): Int = when {
        WindowBreakpoints.ThreeColumnList.isReached(availableWidthDp.dp) -> 3
        WindowBreakpoints.TwoColumnList.isReached(availableWidthDp.dp) -> 2
        else -> 1
    }

    @Composable
    fun rememberListColumns(width: Dp): Int {
        val twoColumns = rememberBreakpointReached(width, WindowBreakpoints.TwoColumnList)
        val threeColumns = rememberBreakpointReached(width, WindowBreakpoints.ThreeColumnList)
        return when {
            threeColumns -> 3
            twoColumns -> 2
            else -> 1
        }
    }
}
