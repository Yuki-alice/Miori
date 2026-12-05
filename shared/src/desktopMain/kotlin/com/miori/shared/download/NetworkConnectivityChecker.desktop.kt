package com.miori.shared.download

import com.miori.feature.comic.local.PlatformFileContext

actual class NetworkConnectivityChecker actual constructor(
    private val context: PlatformFileContext,
) {
    actual fun isUnmeteredOrWifi(): Boolean = true
}
