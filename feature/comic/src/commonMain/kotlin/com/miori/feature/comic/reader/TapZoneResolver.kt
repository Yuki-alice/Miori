package com.miori.feature.comic.reader

import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode

enum class TapAction {
    PREV_PAGE,
    NEXT_PAGE,
    TOGGLE_HUD,
}

object TapZoneResolver {

    /**
     * Resolves normalized tap position `(nx, ny)` in `[0f, 1f]` into a reader navigation action,
     * respecting RTL inversion and the selected [TapZoneMode].
     */
    fun resolve(
        nx: Float,
        ny: Float,
        tapZoneMode: TapZoneMode,
        readingMode: ReadingMode,
    ): TapAction {
        val raw = when (tapZoneMode) {
            TapZoneMode.DISABLED -> TapAction.TOGGLE_HUD
            TapZoneMode.EDGE -> when {
                nx < 0.28f -> TapAction.PREV_PAGE
                nx > 0.72f -> TapAction.NEXT_PAGE
                else -> TapAction.TOGGLE_HUD
            }
            TapZoneMode.L_SHAPED -> when {
                ny < 0.25f && nx < 0.72f -> TapAction.PREV_PAGE
                nx < 0.28f && ny < 0.75f -> TapAction.PREV_PAGE
                ny > 0.75f || nx > 0.72f -> TapAction.NEXT_PAGE
                else -> TapAction.TOGGLE_HUD
            }
            TapZoneMode.KINDLISH -> when {
                nx < 0.22f -> TapAction.PREV_PAGE
                nx > 0.28f && ny > 0.25f -> TapAction.NEXT_PAGE
                else -> TapAction.TOGGLE_HUD
            }
        }

        if (readingMode == ReadingMode.RTL && (tapZoneMode == TapZoneMode.EDGE || tapZoneMode == TapZoneMode.L_SHAPED)) {
            return when (raw) {
                TapAction.PREV_PAGE -> TapAction.NEXT_PAGE
                TapAction.NEXT_PAGE -> TapAction.PREV_PAGE
                TapAction.TOGGLE_HUD -> TapAction.TOGGLE_HUD
            }
        }
        return raw
    }
}
