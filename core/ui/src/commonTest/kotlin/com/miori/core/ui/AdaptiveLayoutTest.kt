package com.miori.core.ui

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.dp
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.components.resolveSourceIconUrl
import com.miori.core.ui.layout.CoverGridDefaults
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.core.ui.layout.WindowBreakpoints
import com.miori.core.ui.layout.WindowSizeTier
import com.miori.core.ui.layout.cardHorizontalPadding
import com.miori.core.ui.layout.paneHorizontalPadding
import com.miori.core.ui.layout.shouldUseNavigationRail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdaptiveLayoutTest {

    @Test
    fun `maps width tiers deterministically across mobile tablet and desktop`() {
        assertEquals(WindowSizeTier.COMPACT, WindowSizeTier.fromWidth(390.dp))
        assertEquals(WindowSizeTier.MEDIUM, WindowSizeTier.fromWidth(760.dp))
        assertEquals(WindowSizeTier.EXPANDED, WindowSizeTier.fromWidth(1280.dp))
    }

    @Test
    fun `switches navigation rail only on wide or landscape tablet viewports`() {
        assertFalse(shouldUseNavigationRail(390f, 844f))
        assertFalse(shouldUseNavigationRail(720f, 1080f))
        assertTrue(shouldUseNavigationRail(720f, 680f))
        assertTrue(shouldUseNavigationRail(840f, 900f))
        assertTrue(shouldUseNavigationRail(1280f, 800f))
    }

    @Test
    fun `keeps rail expansion stable inside the resize dead band`() {
        val widths = listOf(1150, 1250, 1200, 1170, 1280, 1250, 1200, 1170, 1159)
        val states = widths.runningFold(false) { expanded, width ->
            WindowBreakpoints.RailExpansion.isReached(width.dp, expanded)
        }.drop(1)

        assertEquals(listOf(false, false, false, false, true, true, true, true, false), states)
    }

    @Test
    fun `keeps landscape rail while the aspect ratio stays in the dead band`() {
        val heights = listOf(870f, 824f, 860f, 885f, 904f, 865f)
        val states = heights.runningFold(false) { showingRail, height ->
            shouldUseNavigationRail(720f, height, showingRail)
        }.drop(1)

        assertEquals(listOf(false, true, true, true, false, false), states)
    }

    @Test
    fun `computes multi column list counts consistently`() {
        assertEquals(1, ResponsiveGridMatrix.calculateListColumns(390f))
        assertEquals(2, ResponsiveGridMatrix.calculateListColumns(720f))
        assertEquals(3, ResponsiveGridMatrix.calculateListColumns(1200f))
    }

    @Test
    fun `cover grid minimum width grows with the window tier`() {
        val compact = CoverGridDefaults.minCoverSize(WindowSizeTier.COMPACT)
        val medium = CoverGridDefaults.minCoverSize(WindowSizeTier.MEDIUM)
        val expanded = CoverGridDefaults.minCoverSize(WindowSizeTier.EXPANDED)
        assertTrue(compact < medium)
        assertTrue(medium < expanded)
        assertTrue(
            CoverGridDefaults.minCoverSize(WindowSizeTier.EXPANDED, compactCards = true) <
                CoverGridDefaults.minCoverSize(WindowSizeTier.EXPANDED, compactCards = false),
        )
    }

    @Test
    fun `cover grid cells stay adaptive on every tier`() {
        WindowSizeTier.entries.forEach { tier ->
            assertTrue(CoverGridDefaults.cells(tier) is GridCells.Adaptive)
        }
    }

    @Test
    fun `pane padding widens past the compact breakpoint`() {
        assertEquals(16.dp, WindowSizeTier.COMPACT.paneHorizontalPadding)
        assertEquals(24.dp, WindowSizeTier.MEDIUM.paneHorizontalPadding)
        assertEquals(24.dp, WindowSizeTier.EXPANDED.paneHorizontalPadding)
        assertEquals(16.dp, WindowSizeTier.COMPACT.cardHorizontalPadding)
        assertEquals(20.dp, WindowSizeTier.EXPANDED.cardHorizontalPadding)
    }

    @Test
    fun `resolves source icon url with local explicit and favicon fallback`() {
        assertNull(
            resolveSourceIconUrl(
                SourceBadgeInfo(
                    sourceId = "local",
                    displayName = "本地",
                    iconUrl = "https://example.com/icon.png",
                ),
            ),
        )
        assertEquals(
            "https://cdn.example.com/logo.png",
            resolveSourceIconUrl(
                SourceBadgeInfo(
                    sourceId = "com.example.source",
                    displayName = "Example",
                    iconUrl = "https://cdn.example.com/logo.png",
                    baseUrls = listOf("https://example.com"),
                ),
            ),
        )
        assertEquals(
            "https://example.com/favicon.ico",
            resolveSourceIconUrl(
                SourceBadgeInfo(
                    sourceId = "com.example.source",
                    displayName = "Example",
                    iconUrl = null,
                    baseUrls = listOf("https://example.com/books/list"),
                ),
            ),
        )
    }
}
