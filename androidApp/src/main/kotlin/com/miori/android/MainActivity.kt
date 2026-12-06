package com.miori.android

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.webview.PlatformWebViewContext
import com.miori.feature.comic.local.PlatformFileContext
import com.miori.feature.comic.reader.VolumeKeyDirection
import com.miori.feature.comic.reader.VolumeKeyEventBus
import com.miori.shared.App
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.init

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FileKit.init(this)
        enableEdgeToEdge()
        val appContext = applicationContext
        setContent {
            App(
                platformName = "android",
                databaseContext = PlatformDatabaseContext(appContext),
                fileContext = PlatformFileContext(appContext),
                networkContext = PlatformNetworkContext(appContext),
                webViewContext = PlatformWebViewContext(appContext),
                onDarkThemeChanged = { isDark ->
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !isDark
                        isAppearanceLightNavigationBars = !isDark
                    }
                },
                backHandler = { enabled, onBack ->
                    BackHandler(enabled = enabled, onBack = onBack)
                },
            )
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (VolumeKeyEventBus.isIntercepting) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    if (VolumeKeyEventBus.emit(VolumeKeyDirection.UP)) return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (VolumeKeyEventBus.emit(VolumeKeyDirection.DOWN)) return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
