package com.miori.shared.ui

import androidx.compose.foundation.lazy.grid.GridCells
import com.miori.core.ui.layout.CoverGridDefaults
import com.miori.core.ui.layout.WindowSizeTier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ResponsiveGridMatrixTest {

    @Test
    fun `exposes multi column list counts through the shared typealias`() {
        assertEquals(1, ResponsiveGridMatrix.calculateListColumns(390f))
        assertEquals(2, ResponsiveGridMatrix.calculateListColumns(720f))
        assertEquals(3, ResponsiveGridMatrix.calculateListColumns(1200f))
    }

    @Test
    fun `cover grid floors cover width by window tier`() {
        assertEquals(112f, CoverGridDefaults.minCoverSize(WindowSizeTier.COMPACT).value)
        assertEquals(132f, CoverGridDefaults.minCoverSize(WindowSizeTier.MEDIUM).value)
        assertEquals(152f, CoverGridDefaults.minCoverSize(WindowSizeTier.EXPANDED).value)
        assertTrue(CoverGridDefaults.cells(WindowSizeTier.EXPANDED) is GridCells.Adaptive)
    }
}
