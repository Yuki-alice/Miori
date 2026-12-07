package com.miori.core.ui.navigation

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Abstraction over [PagerState] allowing [SelectionCoordinator] to be unit-tested cleanly without
 * a Compose UI harness.
 */
interface SelectionPagerTarget {
    val currentPage: Int
    val pageCount: Int
    suspend fun scrollToPage(page: Int)
    suspend fun animateScrollToPage(page: Int, animationSpec: AnimationSpec<Float>)
}

private class ComposePagerTarget(
    private val pagerState: PagerState,
) : SelectionPagerTarget {
    override val currentPage: Int get() = pagerState.currentPage
    override val pageCount: Int get() = pagerState.pageCount
    override suspend fun scrollToPage(page: Int) = pagerState.scrollToPage(page)
    override suspend fun animateScrollToPage(page: Int, animationSpec: AnimationSpec<Float>) {
        pagerState.animateScrollToPage(page = page, animationSpec = animationSpec)
    }
}

/**
 * Single source of truth coordinating peer-tab bars/rails and a [HorizontalPager] with an
 * intent lock that prevents intermediate pager snapshots from bouncing the selected indicator back
 * during animated or rapid tab switches.
 */
@Stable
class SelectionCoordinator(
    private val target: SelectionPagerTarget,
    private val scope: CoroutineScope,
    private val onSelectionChanged: (Int) -> Unit = {},
) {
    var selectedIndex by mutableIntStateOf(
        if (target.pageCount > 0) target.currentPage.coerceIn(0, target.pageCount - 1) else 0,
    )
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var generation: Int = 0
    private var activeJob: Job? = null

    fun select(targetIndex: Int) {
        val count = target.pageCount
        if (count <= 0 || targetIndex !in 0 until count) return

        val token = ++generation
        activeJob?.cancel()

        if (selectedIndex != targetIndex) {
            selectedIndex = targetIndex
            onSelectionChanged(targetIndex)
        }

        if (target.currentPage == targetIndex) {
            isNavigating = false
            activeJob = null
            return
        }

        isNavigating = true
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                if (count == 2) {
                    target.animateScrollToPage(
                        page = targetIndex,
                        animationSpec = tween(durationMillis = TWO_PAGE_DURATION_MS, easing = EaseInOut),
                    )
                } else {
                    target.scrollToPage(targetIndex)
                }
            } finally {
                if (token == generation) {
                    isNavigating = false
                    val settled = target.currentPage.coerceIn(0, target.pageCount - 1)
                    if (selectedIndex != settled) {
                        selectedIndex = settled
                        onSelectionChanged(settled)
                    }
                    activeJob = null
                }
            }
        }
        activeJob = job
        job.start()
    }

    fun onUserScrollTakeover() {
        ++generation
        activeJob?.cancel()
        activeJob = null
        isNavigating = false
        syncFromCurrentPage()
    }

    fun syncFromCurrentPage() {
        if (isNavigating) return
        val count = target.pageCount
        if (count <= 0) return
        val current = target.currentPage.coerceIn(0, count - 1)
        if (selectedIndex != current) {
            selectedIndex = current
            onSelectionChanged(current)
        }
    }

    private companion object {
        const val TWO_PAGE_DURATION_MS = 300
    }
}

@Composable
fun rememberSelectionCoordinator(
    pagerState: PagerState,
    onSelectionChanged: (Int) -> Unit = {},
): SelectionCoordinator {
    val scope = rememberCoroutineScope()
    val currentOnSelectionChanged by rememberUpdatedState(onSelectionChanged)
    val coordinator = remember(pagerState, scope) {
        SelectionCoordinator(
            target = ComposePagerTarget(pagerState),
            scope = scope,
            onSelectionChanged = { idx -> currentOnSelectionChanged(idx) },
        )
    }

    LaunchedEffect(pagerState, coordinator) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { coordinator.syncFromCurrentPage() }
    }

    LaunchedEffect(pagerState, coordinator) {
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                coordinator.onUserScrollTakeover()
            }
        }
    }

    return coordinator
}
