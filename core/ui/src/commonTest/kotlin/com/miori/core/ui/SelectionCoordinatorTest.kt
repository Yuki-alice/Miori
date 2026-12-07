package com.miori.core.ui

import androidx.compose.animation.core.AnimationSpec
import com.miori.core.ui.navigation.SelectionCoordinator
import com.miori.core.ui.navigation.SelectionPagerTarget
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class FakePagerTarget(
    override val pageCount: Int,
    initialPage: Int = 0,
) : SelectionPagerTarget {
    override var currentPage: Int = initialPage
    var scrollCalls: Int = 0
    var animateCalls: Int = 0
    var pendingGate: CompletableDeferred<Unit>? = null

    override suspend fun scrollToPage(page: Int) {
        scrollCalls++
        pendingGate?.await()
        currentPage = page
    }

    override suspend fun animateScrollToPage(page: Int, animationSpec: AnimationSpec<Float>) {
        animateCalls++
        pendingGate?.await()
        currentPage = page
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SelectionCoordinatorTest {
    @Test
    fun `select updates index synchronously and ignores out-of-range targets`() = runTest {
        val target = FakePagerTarget(pageCount = 3, initialPage = 0)
        val events = mutableListOf<Int>()
        val coordinator = SelectionCoordinator(target, this) { events += it }

        coordinator.select(-1)
        coordinator.select(3)
        assertEquals(0, coordinator.selectedIndex)
        assertTrue(events.isEmpty())

        coordinator.select(2)
        assertEquals(2, coordinator.selectedIndex)
        assertEquals(listOf(2), events)
        assertTrue(coordinator.isNavigating)

        advanceUntilIdle()
        assertFalse(coordinator.isNavigating)
        assertEquals(2, target.currentPage)
        assertEquals(1, target.scrollCalls)
        assertEquals(0, target.animateCalls)
    }

    @Test
    fun `two-page target uses animated scroll and stale cancelled job does not unlock newer select`() = runTest {
        val target = FakePagerTarget(pageCount = 2, initialPage = 0)
        val firstGate = CompletableDeferred<Unit>()
        target.pendingGate = firstGate
        val coordinator = SelectionCoordinator(target, this)

        coordinator.select(1)
        runCurrent()
        assertEquals(1, coordinator.selectedIndex)
        assertEquals(1, target.animateCalls)
        assertTrue(coordinator.isNavigating)

        // Rapidly supersede with page 0 before first animation completes
        target.pendingGate = null
        coordinator.select(0)
        assertEquals(0, coordinator.selectedIndex)

        firstGate.complete(Unit)
        advanceUntilIdle()
        assertFalse(coordinator.isNavigating)
        assertEquals(0, coordinator.selectedIndex)
        assertEquals(0, target.currentPage)
        assertEquals(1, target.animateCalls)
    }

    @Test
    fun `stale cancelled job does not clear intent lock of active newer navigation`() = runTest {
        val target = FakePagerTarget(pageCount = 3, initialPage = 0)
        val firstGate = CompletableDeferred<Unit>()
        val secondGate = CompletableDeferred<Unit>()
        target.pendingGate = firstGate
        val coordinator = SelectionCoordinator(target, this)

        coordinator.select(1)
        runCurrent()
        assertTrue(coordinator.isNavigating)

        target.pendingGate = secondGate
        coordinator.select(2)
        assertEquals(2, coordinator.selectedIndex)

        // Even after the first job's gate releases and finishes its finally block, lock remains active
        firstGate.complete(Unit)
        runCurrent()
        assertTrue(coordinator.isNavigating)
        assertEquals(2, coordinator.selectedIndex)

        secondGate.complete(Unit)
        advanceUntilIdle()
        assertFalse(coordinator.isNavigating)
        assertEquals(2, coordinator.selectedIndex)
        assertEquals(2, target.currentPage)
    }

    @Test
    fun `user drag takeover unlocks and syncs from currentPage`() = runTest {
        val target = FakePagerTarget(pageCount = 3, initialPage = 0)
        val gate = CompletableDeferred<Unit>()
        target.pendingGate = gate
        val coordinator = SelectionCoordinator(target, this)

        coordinator.select(2)
        assertTrue(coordinator.isNavigating)

        // Simulate user swipe settling on page 1
        target.currentPage = 1
        coordinator.onUserScrollTakeover()
        assertFalse(coordinator.isNavigating)
        assertEquals(1, coordinator.selectedIndex)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, coordinator.selectedIndex)
    }
}
