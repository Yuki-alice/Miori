package com.miori.shared.reader

import android.content.Intent
import android.os.SystemClock
import android.view.Choreographer
import android.view.InputDevice
import android.view.MotionEvent
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.math.roundToInt

class ReaderViewportTestActivity : ComponentActivity()

internal actual suspend fun withReaderViewport(
    content: @Composable () -> Unit,
    verify: suspend ReaderViewport.() -> Unit,
) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val activity = instrumentation.startActivitySync(
        Intent(instrumentation.targetContext, ReaderViewportTestActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    ) as ReaderViewportTestActivity
    withContext(Dispatchers.Main) {
        val view = ComposeView(activity).apply { setContent(content) }
        val container = FrameLayout(activity).apply {
            addView(view, FrameLayout.LayoutParams(1, 1))
        }
        activity.setContentView(container)
        val viewport = object : ReaderViewport {
            override fun resize(width: Int, height: Int) {
                val density = activity.resources.displayMetrics.density
                view.layoutParams = FrameLayout.LayoutParams(
                    (width * density).roundToInt(),
                    (height * density).roundToInt(),
                )
            }

            override suspend fun scrollDown() {
                val x = view.width * 0.5f
                val y = view.height * 0.65f
                val delta = view.height * 0.32f
                val downTime = SystemClock.uptimeMillis()
                fun send(action: Int, atY: Float) {
                    val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, atY, 0)
                    try {
                        event.source = InputDevice.SOURCE_TOUCHSCREEN
                        view.dispatchTouchEvent(event)
                    } finally {
                        event.recycle()
                    }
                }
                send(MotionEvent.ACTION_DOWN, y)
                repeat(5) { index ->
                    delay(30)
                    send(MotionEvent.ACTION_MOVE, y - delta * (index + 1) / 5)
                }
                delay(120)
                send(MotionEvent.ACTION_UP, y - delta)
            }

            override suspend fun settle() {
                repeat(8) {
                    suspendCoroutine { continuation ->
                        Choreographer.getInstance().postFrameCallback { continuation.resume(Unit) }
                    }
                }
            }
        }
        try {
            viewport.resize(400, 700)
            viewport.verify()
        } finally {
            activity.finish()
        }
    }
}
