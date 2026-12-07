package com.miori.core.ui.components

import com.miori.core.model.SourceFailure

fun SourceFailure.message(retryAfterMs: Long? = null): String = when (this) {
    SourceFailure.SIGN_IN_REQUIRED -> "图源登录已失效，请重新登录。"
    SourceFailure.CHALLENGE_REQUIRED -> "需要完成图源安全验证。"
    SourceFailure.RATE_LIMITED -> {
        val seconds = retryAfterMs?.takeIf { it in 1L..86_400_000L }?.let { (it + 999) / 1_000 }
        if (seconds == null) "图源请求过于频繁，请稍后重试。"
        else "图源请求过于频繁，请等待 $seconds 秒后重试。"
    }
    SourceFailure.NETWORK_UNAVAILABLE -> "连接图源失败，请检查网络后重试。"
    SourceFailure.SOURCE_UNAVAILABLE -> "图源服务暂时不可用，请稍后重试。"
    SourceFailure.CACHE_MISSING -> "离线文件缺失或已损坏，请重新下载。"
    SourceFailure.UNEXPECTED -> "图源请求失败，请重试。"
}
