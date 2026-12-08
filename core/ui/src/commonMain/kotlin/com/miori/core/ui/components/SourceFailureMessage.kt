package com.miori.core.ui.components

import com.miori.core.model.SourceFailure
import com.miori.core.ui.resources.Res
import com.miori.core.ui.resources.source_failure_cache
import com.miori.core.ui.resources.source_failure_challenge
import com.miori.core.ui.resources.source_failure_network
import com.miori.core.ui.resources.source_failure_rate_limit
import com.miori.core.ui.resources.source_failure_rate_limit_wait
import com.miori.core.ui.resources.source_failure_sign_in
import com.miori.core.ui.resources.source_failure_unavailable
import com.miori.core.ui.resources.source_failure_unexpected
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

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

suspend fun SourceFailure.resolveMessage(retryAfterMs: Long? = null): String {
    val seconds = retrySeconds(retryAfterMs)
    return if (this == SourceFailure.RATE_LIMITED && seconds != null) {
        getString(Res.string.source_failure_rate_limit_wait, seconds)
    } else {
        getString(messageResource)
    }
}

private fun retrySeconds(retryAfterMs: Long?): Long? =
    retryAfterMs?.takeIf { it in 1L..86_400_000L }?.let { (it + 999) / 1_000 }

private val SourceFailure.messageResource: StringResource
    get() = when (this) {
        SourceFailure.SIGN_IN_REQUIRED -> Res.string.source_failure_sign_in
        SourceFailure.CHALLENGE_REQUIRED -> Res.string.source_failure_challenge
        SourceFailure.RATE_LIMITED -> Res.string.source_failure_rate_limit
        SourceFailure.NETWORK_UNAVAILABLE -> Res.string.source_failure_network
        SourceFailure.SOURCE_UNAVAILABLE -> Res.string.source_failure_unavailable
        SourceFailure.CACHE_MISSING -> Res.string.source_failure_cache
        SourceFailure.UNEXPECTED -> Res.string.source_failure_unexpected
    }
