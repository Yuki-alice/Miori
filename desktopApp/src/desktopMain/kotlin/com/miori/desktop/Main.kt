package com.miori.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.storage.PlatformFileContext
import com.miori.core.ui.theme.AppSpacing
import com.miori.core.webview.PlatformWebViewContext
import com.miori.desktop.DesktopWindowStateStore.toInitialPosition
import com.miori.desktop.DesktopWindowStateStore.toInitialSize
import com.miori.shared.App
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.window.LocalMiuixWindowInfo
import top.yukonga.miuix.kmp.window.MiuixCaptionBar
import top.yukonga.miuix.kmp.window.MiuixWindow
import top.yukonga.miuix.kmp.window.MiuixWindowProperties
import top.yukonga.miuix.kmp.window.WindowDraggableArea
import top.yukonga.miuix.kmp.window.defaultCaptionBarHeight

@OptIn(FlowPreview::class, ExperimentalComposeUiApi::class)
fun main() = application {
    val saved = remember { DesktopWindowStateStore.load() }
    val windowState = rememberWindowState(
        size = saved.toInitialSize(),
        position = saved.toInitialPosition(),
        placement = if (saved.maximized) WindowPlacement.Maximized else WindowPlacement.Floating,
    )
    var isDarkTheme by remember { mutableStateOf(false) }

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

    MiuixTheme(colors = if (isDarkTheme) darkColorScheme() else lightColorScheme()) {
        val isFullscreen = windowState.placement == WindowPlacement.Fullscreen
        val defaultBarHeight = defaultCaptionBarHeight()
        val windowProperties = MiuixWindowProperties.default(
            minSize = DpSize(420.dp, 360.dp),
            captionBarHeight = if (isFullscreen) 0.dp else defaultBarHeight,
            captionButtonsVisible = !isFullscreen,
            captionButtonIsDarkTheme = isDarkTheme,
            backgroundIsDarkTheme = isDarkTheme,
        )

        MiuixWindow(
            onCloseRequest = {
                DesktopWindowStateStore.save(windowState)
                exitApplication()
            },
            state = windowState,
            title = "Miori",
            properties = windowProperties,
            onPreviewKeyEvent = { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.F11) {
                    toggleFullscreen()
                    true
                } else {
                    false
                }
            },
        ) {
            val captionBarHeight = LocalMiuixWindowInfo.current.captionBarHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface),
            ) {
                if (!isFullscreen && captionBarHeight > 0.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(captionBarHeight),
                    ) {
                        WindowDraggableArea()
                        MiuixCaptionBar {
                            Text(
                                text = "Miori",
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = FontWeight.SemiBold,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = AppSpacing.inset),
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    App(
                        platformName = "desktop",
                        databaseContext = PlatformDatabaseContext(),
                        fileContext = PlatformFileContext(),
                        networkContext = PlatformNetworkContext(),
                        webViewContext = PlatformWebViewContext(),
                        onToggleFullscreen = toggleFullscreen,
                        onDarkThemeChanged = { isDarkTheme = it },
                    )
                }
            }
        }
    }
}
