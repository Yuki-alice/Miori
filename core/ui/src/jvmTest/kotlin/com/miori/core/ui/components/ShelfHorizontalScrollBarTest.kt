package com.miori.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.ui.theme.AppRootTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ShelfHorizontalScrollBarTest {
    @Test
    fun trackClickUsesCurrentPositionAfterScrolling() = withShelf { scene, listState ->
        scene.tapTrack(x = 300f)
        scene.render(32_000_000L).close()
        assertTrue(listState.firstVisibleItemIndex > 0, "The track should scroll toward the end")

        scene.tapTrack(x = 20f)
        scene.render(64_000_000L).close()
        assertEquals(0, listState.firstVisibleItemIndex, "A second click should return to the beginning")
        assertEquals(0, listState.firstVisibleItemScrollOffset)
    }

    @Test
    fun draggingTrackMovesShelf() = withShelf { scene, listState ->
        scene.sendPointerEvent(PointerEventType.Press, Offset(35f, 68f), type = PointerType.Touch)
        scene.sendPointerEvent(PointerEventType.Move, Offset(95f, 68f), type = PointerType.Touch)
        scene.sendPointerEvent(PointerEventType.Move, Offset(160f, 68f), type = PointerType.Touch)
        scene.sendPointerEvent(PointerEventType.Release, Offset(160f, 68f), type = PointerType.Touch)
        scene.render(32_000_000L).close()

        assertTrue(listState.firstVisibleItemIndex > 0, "The shelf should follow the drag")
    }

    private fun withShelf(verify: (ImageComposeScene, LazyListState) -> Unit) {
        val listState = LazyListState()
        val scene = ImageComposeScene(width = 320, height = 100, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                Column {
                    LazyRow(state = listState) {
                        items(12) { Box(Modifier.size(width = 80.dp, height = 60.dp)) }
                    }
                    ShelfHorizontalScrollBar(listState)
                }
            }
        }

        try {
            scene.render(0L).close()
            scene.render(16_000_000L).close()
            verify(scene, listState)
        } finally {
            scene.close()
        }
    }

    private fun ImageComposeScene.tapTrack(x: Float) {
        val position = Offset(x, 68f)
        sendPointerEvent(PointerEventType.Press, position, type = PointerType.Touch)
        sendPointerEvent(PointerEventType.Release, position, type = PointerType.Touch)
    }
}
