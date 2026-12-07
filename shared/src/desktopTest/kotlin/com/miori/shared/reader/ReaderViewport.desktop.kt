package com.miori.shared.reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

@OptIn(ExperimentalComposeUiApi::class)
internal actual suspend fun withReaderViewport(
    content: @Composable () -> Unit,
    verify: suspend ReaderViewport.() -> Unit,
) = withContext(Dispatchers.Swing) {
    val scene = ImageComposeScene(400, 700, coroutineContext = Dispatchers.Swing, content = content)
    val viewport = object : ReaderViewport {
        private var frame = 0L

        override fun resize(width: Int, height: Int) {
            scene.constraints = Constraints.fixed(width, height)
        }

        override suspend fun scrollDown() {
            scene.sendPointerEvent(
                PointerEventType.Scroll,
                position = Offset(150f, 250f),
                scrollDelta = Offset(0f, 4f),
                type = PointerType.Mouse,
            )
        }

        override suspend fun settle() {
            repeat(16) {
                scene.render(frame).close()
                frame += 16_000_000L
                yield()
            }
        }
    }
    try {
        viewport.verify()
    } finally {
        scene.close()
    }
}
