package com.miori.shared.download

import com.miori.core.storage.PlatformFileContext

expect class NetworkConnectivityChecker(context: PlatformFileContext) {
    fun isUnmeteredOrWifi(): Boolean
}
