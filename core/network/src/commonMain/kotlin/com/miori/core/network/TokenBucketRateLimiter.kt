package com.miori.core.network

import com.miori.core.model.RateLimitConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/**
 * Coroutine-safe sliding-window rate limiter enforcing [RateLimitConfig] per plugin source.
 */
class TokenBucketRateLimiter(
    private val permits: Int,
    private val periodMs: Long,
    private val clockMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    constructor(
        config: RateLimitConfig,
        clockMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    ) : this(config.permits, config.periodMs, clockMs)

    private val mutex = Mutex()
    private val timestamps = ArrayDeque<Long>()

    suspend fun acquire() {
        if (permits <= 0 || periodMs <= 0L) return
        while (true) {
            val waitMs = mutex.withLock {
                val now = clockMs()
                val cutoff = now - periodMs
                while (timestamps.isNotEmpty() && timestamps.first() <= cutoff) {
                    timestamps.removeFirst()
                }
                if (timestamps.size < permits) {
                    timestamps.addLast(now)
                    0L
                } else {
                    (timestamps.first() + periodMs - now).coerceAtLeast(1L)
                }
            }
            if (waitMs == 0L) return
            delay(waitMs)
        }
    }
}
