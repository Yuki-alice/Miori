package com.miori.feature.comic.reader

import androidx.compose.runtime.Immutable

@Immutable
sealed interface ReaderSpread {
    val primaryPageIndex: Int
    val pageIndices: List<Int>

    @Immutable
    data class Single(
        val pageIndex: Int,
    ) : ReaderSpread {
        override val primaryPageIndex: Int get() = pageIndex
        override val pageIndices: List<Int> get() = listOf(pageIndex)
    }

    @Immutable
    data class Pair(
        val leftPageIndex: Int,
        val rightPageIndex: Int,
        val logicalFirstIndex: Int,
    ) : ReaderSpread {
        override val primaryPageIndex: Int get() = logicalFirstIndex
        override val pageIndices: List<Int> get() = listOf(leftPageIndex, rightPageIndex)
    }
}

/**
 * Plans double-page spreads while keeping wide landscape spreads (`width > height`) solo
 * and ordering left/right panes according to [isRtl].
 */
object DoublePagePlanner {

    fun planSpreads(
        pageCount: Int,
        widePageIndices: Set<Int>,
        isRtl: Boolean,
    ): List<ReaderSpread> {
        if (pageCount <= 0) return emptyList()
        val spreads = mutableListOf<ReaderSpread>()
        var i = 0
        while (i < pageCount) {
            if (i in widePageIndices || i + 1 >= pageCount || (i + 1) in widePageIndices) {
                spreads.add(ReaderSpread.Single(i))
                i++
            } else {
                val first = i
                val second = i + 1
                spreads.add(
                    if (isRtl) {
                        ReaderSpread.Pair(leftPageIndex = second, rightPageIndex = first, logicalFirstIndex = first)
                    } else {
                        ReaderSpread.Pair(leftPageIndex = first, rightPageIndex = second, logicalFirstIndex = first)
                    },
                )
                i += 2
            }
        }
        return spreads
    }

    fun spreadIndexForPage(spreads: List<ReaderSpread>, pageIndex: Int): Int {
        val found = spreads.indexOfFirst { pageIndex in it.pageIndices }
        return if (found >= 0) found else 0
    }
}
