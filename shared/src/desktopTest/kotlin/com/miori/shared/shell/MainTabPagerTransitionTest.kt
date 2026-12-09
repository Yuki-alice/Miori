package com.miori.shared.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.miori.core.ui.navigation.rememberSelectionCoordinator
import com.miori.shared.MainTabPager
import org.jetbrains.skia.Bitmap
import top.yukonga.miuix.kmp.basic.Text
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class MainTabPagerTransitionTest {
    @Test
    fun adjacentAndFarClicksKeepEveryFrameOpaqueWithoutShowingTheMiddlePage() {
        Frames().use { host ->
            host.settle()
            val library = pageColors[0].toArgb()
            val explore = pageColors[1].toArgb()
            val profile = pageColors[2].toArgb()

            host.click(1)
            assertEquals(listOf(1), host.events, "Navigation indication and callback update immediately")
            val adjacent = host.sample(15)
            assertTrue(adjacent.all { it == library || it == explore }, "Unexpected adjacent frames: $adjacent")
            assertEquals(explore, adjacent.last())
            assertTrue(host.isSelected(1))

            host.click(0)
            assertEquals(library, host.sample(15).last())
            host.click(2)
            val far = host.sample(15)
            assertTrue(far.all { it == library || it == profile }, "Backdrop or middle page displayed: $far")
            assertEquals(profile, far.last())
            assertTrue(host.isSelected(2))
            assertEquals(listOf(1, 0, 2), host.events)
        }
    }

    @Test
    fun rapidRequestsAndTouchSwipeSettleWithNoBackdropAndRestorePageScroll() {
        Frames().use { host ->
            host.settle()
            host.scrollLibrary(112f)
            host.settle(30)
            val scrollBefore = assertNotNull(host.scrollPositions[0])
            assertTrue(scrollBefore > 0)

            host.click(1)
            host.click(2)
            val rapid = host.sample(15)
            assertTrue(rapid.all { it == pageColors[0].toArgb() || it == pageColors[2].toArgb() }, "Unexpected rapid frames: $rapid")
            assertTrue(host.isSelected(2))
            assertEquals(pageColors[2].toArgb(), rapid.last())

            val swipe = host.swipeTowardPriorPage()
            assertFalse(backdrop.toArgb() in swipe)
            assertTrue(host.isSelected(1))
            assertEquals(pageColors[1].toArgb(), swipe.last())
            assertEquals(listOf(1, 2, 1), host.events)

            host.click(0)
            assertEquals(pageColors[0].toArgb(), host.sample(15).last())
            assertEquals(scrollBefore, host.scrollPositions[0])
            assertEquals(listOf(1, 2, 1, 0), host.events)
        }
    }

    private class Frames : AutoCloseable {
        val events = mutableListOf<Int>()
        val scrollPositions = mutableMapOf<Int, Int>()
        private var time = 100_000_000L
        private val scene = ImageComposeScene(width = 320, height = 300, density = Density(1f)) {
            val pager = rememberPagerState(pageCount = { 3 })
            val coordinator = rememberSelectionCoordinator(pager) { events += it }
            Box(Modifier.fillMaxSize().background(backdrop)) {
                MainTabPager(state = pager, contentPadding = PaddingValues()) { page ->
                    Box(Modifier.fillMaxSize().background(pageColors[page])) {
                        val scroll = rememberScrollState()
                        val position = scroll.value
                        SideEffect { scrollPositions[page] = position }
                        Column(
                            Modifier.width(86.dp).height(160.dp).testTag("scroll-$page").verticalScroll(scroll),
                        ) {
                            repeat(12) { Text("Item $it", Modifier.height(32.dp)) }
                        }
                    }
                }
                Row(Modifier.align(Alignment.BottomCenter)) {
                    repeat(3) { page ->
                        Text(
                            text = "Tab $page",
                            modifier = Modifier.selectable(
                                selected = coordinator.selectedIndex == page,
                                role = Role.Tab,
                                onClick = { coordinator.select(page) },
                            ),
                        )
                    }
                }
            }
        }

        private fun nodes() = scene.semanticsOwners.flatMap { it.getAllSemanticsNodes(mergingEnabled = true) }

        private fun tab(page: Int) = assertNotNull(nodes().firstOrNull { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Tab $page" } == true
        })

        fun click(page: Int) {
            val action = assertNotNull(tab(page).config.getOrNull(SemanticsActions.OnClick)?.action)
            assertTrue(action())
        }

        fun isSelected(page: Int) = tab(page).config.getOrNull(SemanticsProperties.Selected) == true

        fun settle(frames: Int = 12) {
            repeat(frames) {
                scene.render(time).close()
                time += frameNanos
            }
        }

        fun scrollLibrary(distance: Float) {
            val scrollAction = assertNotNull(nodes().firstNotNullOfOrNull {
                if (it.config.getOrNull(SemanticsProperties.TestTag) == "scroll-0") {
                    it.config.getOrNull(SemanticsActions.ScrollBy)?.action
                } else null
            })
            assertTrue(scrollAction(0f, distance))
        }

        fun sample(frames: Int): List<Int> = List(frames) {
            scene.render(time).use { image ->
                time += frameNanos
                Bitmap.makeFromImage(image).use { bitmap -> bitmap.getColor(175, 180) }
            }
        }

        fun swipeTowardPriorPage(): List<Int> = buildList {
            fun pointer(type: PointerEventType, x: Float) {
                scene.sendPointerEvent(
                    type,
                    Offset(x, 175f),
                    type = PointerType.Touch,
                    timeMillis = time / 1_000_000,
                )
                addAll(sample(1))
            }
            pointer(PointerEventType.Press, 55f)
            repeat(11) { pointer(PointerEventType.Move, 55f + 21f * (it + 1)) }
            pointer(PointerEventType.Release, 286f)
            addAll(sample(39))
        }

        override fun close() = scene.close()
    }

    private companion object {
        const val frameNanos = 16_666_667L
        val backdrop = Color(0xFFFFFF00)
        val pageColors = listOf(Color(0xFFB22D45), Color(0xFF1C5B99), Color(0xFF158449))
    }
}
