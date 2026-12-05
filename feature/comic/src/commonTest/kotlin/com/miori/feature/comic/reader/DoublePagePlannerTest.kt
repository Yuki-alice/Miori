package com.miori.feature.comic.reader

import kotlin.test.Test
import kotlin.test.assertEquals

class DoublePagePlannerTest {

    @Test
    fun `pairs portrait pages and keeps wide spreads solo in ltr and rtl`() {
        val ltr = DoublePagePlanner.planSpreads(
            pageCount = 5,
            widePageIndices = setOf(2),
            isRtl = false,
        )
        assertEquals(
            listOf(
                ReaderSpread.Pair(leftPageIndex = 0, rightPageIndex = 1, logicalFirstIndex = 0),
                ReaderSpread.Single(2),
                ReaderSpread.Pair(leftPageIndex = 3, rightPageIndex = 4, logicalFirstIndex = 3),
            ),
            ltr,
        )

        val rtl = DoublePagePlanner.planSpreads(
            pageCount = 4,
            widePageIndices = setOf(1),
            isRtl = true,
        )
        assertEquals(
            listOf(
                ReaderSpread.Single(0),
                ReaderSpread.Single(1),
                ReaderSpread.Pair(leftPageIndex = 3, rightPageIndex = 2, logicalFirstIndex = 2),
            ),
            rtl,
        )
    }
}
