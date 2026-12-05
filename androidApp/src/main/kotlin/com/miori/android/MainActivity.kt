package com.miori.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.miori.core.database.PlatformDatabaseContext
import com.miori.core.network.PlatformNetworkContext
import com.miori.core.webview.PlatformWebViewContext
import com.miori.feature.comic.local.PlatformFileContext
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
            )
        }
    }
}
