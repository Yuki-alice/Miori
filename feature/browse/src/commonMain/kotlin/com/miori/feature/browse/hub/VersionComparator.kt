package com.miori.feature.browse.hub

/**
 * Compares plugin version strings (`x.y.z`, optional `v` prefix or pre-release suffix)
 * deterministically to detect available updates from repository indexes.
 */
object VersionComparator {

    fun isNewer(candidate: String, current: String): Boolean =
        compare(candidate, current) > 0

    fun compare(a: String, b: String): Int {
        val partsA = parseNumericSegments(a)
        val partsB = parseNumericSegments(b)
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return a.trim().compareTo(b.trim(), ignoreCase = true).takeIf { partsA == partsB } ?: 0
    }

    private fun parseNumericSegments(raw: String): List<Int> {
        val core = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return core.split('.').mapNotNull { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }
}
