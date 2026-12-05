package com.miori.feature.comic.reader

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.concurrent.Volatile

enum class VolumeKeyDirection {
    UP,
    DOWN,
}

/**
 * Coordinates physical Android volume-button paging events between host `Activity.onKeyDown`
 * and an active reader screen when hardware volume-key navigation is enabled.
 */
object VolumeKeyEventBus {
    @Volatile
    var isIntercepting: Boolean = false

    private val _events = MutableSharedFlow<VolumeKeyDirection>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    fun emit(direction: VolumeKeyDirection): Boolean {
        if (!isIntercepting) return false
        _events.tryEmit(direction)
        return true
    }
}
