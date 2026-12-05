package com.miori.desktop

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.webview.PlatformWebViewContext
import com.miori.feature.comic.local.PlatformFileContext
import com.miori.shared.App

fun main() = application {
    val windowState = rememberWindowState(
        size = DpSize(1160.dp, 760.dp),
        position = WindowPosition.Aligned(Alignment.Center),
    )
    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Miori",
    ) {
        App(
            platformName = "desktop",
            databaseContext = PlatformDatabaseContext(),
            fileContext = PlatformFileContext(),
            networkContext = PlatformNetworkContext(),
            webViewContext = PlatformWebViewContext(),
        )
    }
}
