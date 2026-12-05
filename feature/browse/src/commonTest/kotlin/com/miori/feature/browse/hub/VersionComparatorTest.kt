package com.miori.feature.browse.hub

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VersionComparatorTest {

    @Test
    fun `detects newer semantic and multi-segment plugin versions`() {
        assertTrue(VersionComparator.isNewer("1.2.0", "1.1.9"))
        assertTrue(VersionComparator.isNewer("v2.0.0", "1.9.99"))
        assertTrue(VersionComparator.isNewer("1.0.1", "1.0"))
        assertFalse(VersionComparator.isNewer("1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewer("0.9.5", "1.0.0"))
    }
}
