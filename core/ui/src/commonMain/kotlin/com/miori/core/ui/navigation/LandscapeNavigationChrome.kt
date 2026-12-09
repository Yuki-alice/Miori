package com.miori.core.ui.navigation

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Coordinates landscape side-navigation clearance and collapsed-capsule top-bar obstruction
 * between the shell rail and nested page headers.
 */
@Immutable
class LandscapeNavigationChrome(
    val railStartInset: () -> Dp = { 0.dp },
    val centerObstructionStart: () -> Dp = { Dp.Unspecified },
    val titleAlpha: (() -> Float)? = null,
)

val LocalLandscapeNavigationChrome = staticCompositionLocalOf<LandscapeNavigationChrome?> { null }
