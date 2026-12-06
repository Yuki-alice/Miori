package com.miori.core.ui

import androidx.compose.ui.unit.dp
import com.miori.core.ui.components.SourceBadgeInfo
import com.miori.core.ui.components.resolveSourceIconUrl
import com.miori.core.ui.layout.ResponsiveGridMatrix
import com.miori.core.ui.layout.WindowSizeTier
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
    fun `computes grid and multi column list counts consistently`() {
        assertEquals(2, ResponsiveGridMatrix.calculateColumns(390f))
        assertTrue(ResponsiveGridMatrix.calculateColumns(760f) in 4..5)
        assertTrue(ResponsiveGridMatrix.calculateColumns(1280f) >= 7)

        assertEquals(1, ResponsiveGridMatrix.calculateListColumns(390f))
        assertEquals(2, ResponsiveGridMatrix.calculateListColumns(720f))
        assertEquals(3, ResponsiveGridMatrix.calculateListColumns(1200f))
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
