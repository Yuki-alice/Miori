package com.miori.shared.stats

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderDurationTest {
    @Test
    fun `records only active reading and flushes once on pause or exit`() = runTest {
        val active = MutableStateFlow(false)
        val recorded = mutableListOf<Long>()
        val observation = backgroundScope.launch {
            recordReaderDuration(active, testScheduler.timeSource) { recorded += it }
        }

        advanceTimeBy(60_000)
        assertEquals(emptyList(), recorded)
        active.value = true
        runCurrent()
        advanceTimeBy(34_000)
        active.value = false
        runCurrent()
        assertEquals(listOf(30L, 4L), recorded)

        advanceTimeBy(60_000)
        active.value = true
        runCurrent()
        advanceTimeBy(7_000)
        observation.cancel()
        runCurrent()
        assertEquals(listOf(30L, 4L, 7L), recorded)
    }
}
