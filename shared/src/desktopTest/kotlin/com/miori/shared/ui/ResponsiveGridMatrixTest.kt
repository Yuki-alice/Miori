package com.miori.shared.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ResponsiveGridMatrixTest {

    @Test
    fun `computes deterministic columns across mobile tablet and desktop widths`() {
        assertEquals(2, ResponsiveGridMatrix.calculateColumns(390f))
        val mediumCols = ResponsiveGridMatrix.calculateColumns(760f)
        assertTrue(mediumCols in 4..5)
        val expandedCols = ResponsiveGridMatrix.calculateColumns(1280f)
        assertTrue(expandedCols >= 7)
        assertTrue(
            ResponsiveGridMatrix.calculateColumns(900f, compactCards = true) >=
                ResponsiveGridMatrix.calculateColumns(900f, compactCards = false),
        )
    }
}
