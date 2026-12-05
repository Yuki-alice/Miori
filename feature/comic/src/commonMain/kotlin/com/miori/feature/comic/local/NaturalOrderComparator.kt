package com.miori.feature.comic.local

/**
 * Natural human sorting comparator (e.g. "Ch 2" < "Ch 10", "2.jpg" < "10.jpg").
 */
object NaturalOrderComparator : Comparator<String> {

    override fun compare(a: String, b: String): Int {
        var ia = 0
        var ib = 0
        val lenA = a.length
        val lenB = b.length

        while (ia < lenA && ib < lenB) {
            val ca = a[ia]
            val cb = b[ib]

            if (ca.isDigit() && cb.isDigit()) {
                val startA = ia
                val startB = ib
                while (ia < lenA && a[ia].isDigit()) ia++
                while (ib < lenB && b[ib].isDigit()) ib++

                val numA = a.substring(startA, ia).trimStart('0')
                val numB = b.substring(startB, ib).trimStart('0')

                if (numA.length != numB.length) {
                    return numA.length.compareTo(numB.length)
                }
                val cmp = numA.compareTo(numB)
                if (cmp != 0) return cmp

                // Tie-break equal numeric values by leading-zero length (e.g. "01" vs "1")
                val rawLenCmp = (ia - startA).compareTo(ib - startB)
                if (rawLenCmp != 0) return rawLenCmp
            } else {
                val lowerCmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (lowerCmp != 0) return lowerCmp
                ia++
                ib++
            }
        }
        return (lenA - ia).compareTo(lenB - ib)
    }
}
