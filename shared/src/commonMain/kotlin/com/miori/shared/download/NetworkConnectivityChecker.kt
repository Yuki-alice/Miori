package com.miori.shared.download

import com.miori.feature.comic.local.PlatformFileContext

expect class NetworkConnectivityChecker(context: PlatformFileContext) {
    fun isUnmeteredOrWifi(): Boolean
}
