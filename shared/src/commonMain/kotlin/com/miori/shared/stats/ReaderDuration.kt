package com.miori.shared.stats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.miori.core.database.repository.ReadingStatsRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

@Composable
internal fun TrackReaderDuration(mediaId: String, active: Boolean) {
    val repository: ReadingStatsRepository = koinInject()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val isActive by rememberUpdatedState(active)
    LaunchedEffect(mediaId, lifecycle, repository) {
        val reading = combine(lifecycle.currentStateFlow, snapshotFlow { isActive }) { state, visible ->
            state == Lifecycle.State.RESUMED && visible
        }
        recordReaderDuration(reading) { seconds -> repository.recordDuration(mediaId, seconds) }
    }
}

internal suspend fun recordReaderDuration(
    active: Flow<Boolean>,
    timeSource: TimeSource = TimeSource.Monotonic,
    record: suspend (Long) -> Unit,
) {
    active.distinctUntilChanged().collectLatest { reading ->
        if (!reading) return@collectLatest
        val started = timeSource.markNow()
        var accounted = 0L

        suspend fun flush() {
            val elapsed = started.elapsedNow().inWholeSeconds
            val delta = elapsed - accounted
            if (delta <= 0L) return
            withContext(NonCancellable) {
                if (runCatching { record(delta) }.isSuccess) accounted = elapsed
            }
        }

        try {
            while (true) {
                delay(30.seconds)
                flush()
            }
        } finally {
            flush()
        }
    }
}
