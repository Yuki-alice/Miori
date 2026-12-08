package com.miori.shared.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/** Updates the Miuix rail target without treating an automatic assignment as a user toggle. */
internal class RailExpansionSync(
    private var autoExpand: Boolean,
    private var railExpanded: Boolean,
) {
    fun update(
        autoExpand: Boolean,
        railExpanded: Boolean,
        userPrefersExpanded: Boolean,
        onUserPrefersExpandedChange: (Boolean) -> Unit,
        setRailExpanded: (Boolean) -> Unit,
    ) {
        // Both Miuix rails own their toggle controls. A changed target that this synchronizer
        // did not assign comes from that control, even if a resize arrived in the same frame.
        val manuallyToggled = railExpanded != this.railExpanded
        val prefersExpanded = if (manuallyToggled) railExpanded else userPrefersExpanded
        if (manuallyToggled && prefersExpanded != userPrefersExpanded) {
            onUserPrefersExpandedChange(prefersExpanded)
        }

        this.railExpanded = railExpanded
        if (this.autoExpand != autoExpand) {
            this.autoExpand = autoExpand
            this.railExpanded = autoExpand && prefersExpanded
            if (this.railExpanded != railExpanded) setRailExpanded(this.railExpanded)
        }
    }
}

@Composable
internal fun SyncRailExpansion(
    railState: Any,
    autoExpand: Boolean,
    userPrefersExpanded: Boolean,
    onUserPrefersExpandedChange: (Boolean) -> Unit,
    isRailExpanded: () -> Boolean,
    setRailExpanded: (Boolean) -> Unit,
) {
    val latestAutoExpand by rememberUpdatedState(autoExpand)
    val latestPreference by rememberUpdatedState(userPrefersExpanded)
    val onPreferenceChanged by rememberUpdatedState(onUserPrefersExpandedChange)

    LaunchedEffect(railState) {
        val initiallyExpanded = latestAutoExpand && latestPreference
        val sync = RailExpansionSync(latestAutoExpand, initiallyExpanded)
        setRailExpanded(initiallyExpanded)
        snapshotFlow { latestAutoExpand to isRailExpanded() }.collect { (shouldAutoExpand, expanded) ->
            sync.update(shouldAutoExpand, expanded, latestPreference, onPreferenceChanged, setRailExpanded)
        }
    }
}
