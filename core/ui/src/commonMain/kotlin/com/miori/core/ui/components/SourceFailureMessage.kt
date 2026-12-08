package com.miori.core.ui.components

import androidx.compose.runtime.Composable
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
import org.jetbrains.compose.resources.stringResource

@Composable
fun SourceFailure.message(retryAfterMs: Long? = null): String {
    val seconds = retrySeconds(retryAfterMs)
    return if (this == SourceFailure.RATE_LIMITED && seconds != null) {
        stringResource(Res.string.source_failure_rate_limit_wait, seconds)
    } else {
        stringResource(messageResource)
    }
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
