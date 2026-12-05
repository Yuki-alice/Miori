package com.miori.desktop

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class SavedWindowBounds(
    val widthDp: Float = 1160f,
    val heightDp: Float = 760f,
    val xDp: Float? = null,
    val yDp: Float? = null,
    val maximized: Boolean = false,
)

/**
 * Persists Desktop window size, position, and placement in `~/.miori/window.json`.
 */
object DesktopWindowStateStore {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private fun storeFile(): File {
        val dir = File(System.getProperty("user.home"), ".miori")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "window.json")
    }

    fun load(): SavedWindowBounds {
        val file = storeFile()
        if (!file.exists()) return SavedWindowBounds()
        return runCatching {
            val loaded = json.decodeFromString<SavedWindowBounds>(file.readText(Charsets.UTF_8))
            loaded.copy(
                widthDp = loaded.widthDp.coerceIn(480f, 3840f),
                heightDp = loaded.heightDp.coerceIn(520f, 2160f),
            )
        }.getOrDefault(SavedWindowBounds())
    }

    fun save(state: WindowState) {
        val pos = state.position
        val bounds = SavedWindowBounds(
            widthDp = state.size.width.value.coerceIn(480f, 3840f),
            heightDp = state.size.height.value.coerceIn(520f, 2160f),
            xDp = (pos as? WindowPosition.Absolute)?.x?.value,
            yDp = (pos as? WindowPosition.Absolute)?.y?.value,
            maximized = state.placement == WindowPlacement.Maximized,
        )
        runCatching {
            storeFile().writeText(json.encodeToString(bounds), Charsets.UTF_8)
        }
    }

    fun SavedWindowBounds.toInitialPosition(): WindowPosition =
        if (xDp != null && yDp != null && xDp >= -100f && yDp >= -100f) {
            WindowPosition.Absolute(xDp.dp, yDp.dp)
        } else {
            WindowPosition.Aligned(Alignment.Center)
        }

    fun SavedWindowBounds.toInitialSize(): DpSize = DpSize(widthDp.dp, heightDp.dp)
}
