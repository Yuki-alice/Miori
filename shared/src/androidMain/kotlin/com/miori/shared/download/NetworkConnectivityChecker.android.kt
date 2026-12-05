package com.miori.shared.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.miori.feature.comic.local.PlatformFileContext

actual class NetworkConnectivityChecker actual constructor(
    private val context: PlatformFileContext,
) {
    actual fun isUnmeteredOrWifi(): Boolean {
        val cm = context.androidContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}
