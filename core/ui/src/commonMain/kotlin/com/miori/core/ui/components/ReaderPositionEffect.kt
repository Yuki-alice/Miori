package com.miori.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull

/** Restore the viewport before observing subsequent settled positions. */
@Composable
fun ObserveReaderPosition(
    vararg keys: Any?,
    restore: suspend () -> Unit,
    settledPosition: () -> Int?,
    onSettled: (Int) -> Unit,
) {
    LaunchedEffect(*keys) {
        restore()
        snapshotFlow(settledPosition).filterNotNull().distinctUntilChanged().drop(1).collect(onSettled)
    }
}
