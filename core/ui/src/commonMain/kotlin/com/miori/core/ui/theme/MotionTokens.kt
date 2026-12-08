package com.miori.core.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.TweenSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale

object MotionTokens {
    const val durationShort = 150
    const val durationMedium = 200
    const val durationLong = 300
    const val shimmerDuration = 900
    val easing = EaseInOut

    fun <T> tween(durationMillis: Int = durationMedium): TweenSpec<T> =
        androidx.compose.animation.core.tween(durationMillis, easing = easing)
}

/** Fades the incoming content while keeping a single live content and scroll owner. */
@Composable
fun rememberContentFade(target: Any?): State<Float> {
    val alpha = remember { Animatable(1f) }
    var previousTarget by remember { mutableStateOf(target) }
    LaunchedEffect(target) {
        if (target != previousTarget) {
            previousTarget = target
            if (coroutineContext[MotionDurationScale]?.scaleFactor != 0f) {
                alpha.snapTo(0f)
                alpha.animateTo(1f, MotionTokens.tween(MotionTokens.durationShort))
            } else {
                alpha.snapTo(1f)
            }
        }
    }
    return alpha.asState()
}
