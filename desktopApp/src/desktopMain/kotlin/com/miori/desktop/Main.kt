package com.miori.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.webview.PlatformWebViewContext
import com.miori.desktop.DesktopWindowStateStore.toInitialPosition
import com.miori.desktop.DesktopWindowStateStore.toInitialSize
import com.miori.feature.comic.local.PlatformFileContext
import com.miori.shared.App
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(FlowPreview::class)
fun main() = application {
    val saved = remember { DesktopWindowStateStore.load() }
    val windowState = rememberWindowState(
        size = saved.toInitialSize(),
        position = saved.toInitialPosition(),
        placement = if (saved.maximized) WindowPlacement.Maximized else WindowPlacement.Floating,
    )

    val toggleFullscreen: () -> Unit = {
        windowState.placement = if (windowState.placement == WindowPlacement.Fullscreen) {
            WindowPlacement.Floating
        } else {
            WindowPlacement.Fullscreen
        }
    }

    LaunchedEffect(windowState) {
        snapshotFlow { Triple(windowState.size, windowState.position, windowState.placement) }
            .distinctUntilChanged()
            .debounce(400)
            .collect { DesktopWindowStateStore.save(windowState) }
    }

    Window(
        onCloseRequest = {
            DesktopWindowStateStore.save(windowState)
            exitApplication()
        },
        state = windowState,
        title = "Miori",
        onPreviewKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown && event.key == Key.F11) {
                toggleFullscreen()
                true
            } else {
                false
            }
        },
    ) {
        App(
            platformName = "desktop",
            databaseContext = PlatformDatabaseContext(),
            fileContext = PlatformFileContext(),
            networkContext = PlatformNetworkContext(),
            webViewContext = PlatformWebViewContext(),
            onToggleFullscreen = toggleFullscreen,
        )
    }
}
