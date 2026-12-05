package com.miori.feature.comic.reader

import com.miori.core.database.repository.ReadingMode
import com.miori.core.database.repository.TapZoneMode
import kotlin.test.Test
import kotlin.test.assertEquals

class TapZoneResolverTest {

    @Test
    fun `edge tap zones map left-center-right and invert on RTL`() {
        assertEquals(TapAction.PREV_PAGE, TapZoneResolver.resolve(0.1f, 0.5f, TapZoneMode.EDGE, ReadingMode.LTR))
        assertEquals(TapAction.TOGGLE_HUD, TapZoneResolver.resolve(0.5f, 0.5f, TapZoneMode.EDGE, ReadingMode.LTR))
        assertEquals(TapAction.NEXT_PAGE, TapZoneResolver.resolve(0.9f, 0.5f, TapZoneMode.EDGE, ReadingMode.LTR))

        // RTL inverts left/right
        assertEquals(TapAction.NEXT_PAGE, TapZoneResolver.resolve(0.1f, 0.5f, TapZoneMode.EDGE, ReadingMode.RTL))
        assertEquals(TapAction.TOGGLE_HUD, TapZoneResolver.resolve(0.5f, 0.5f, TapZoneMode.EDGE, ReadingMode.RTL))
        assertEquals(TapAction.PREV_PAGE, TapZoneResolver.resolve(0.9f, 0.5f, TapZoneMode.EDGE, ReadingMode.RTL))
    }

    @Test
    fun `disabled mode always toggles HUD`() {
        assertEquals(TapAction.TOGGLE_HUD, TapZoneResolver.resolve(0.05f, 0.5f, TapZoneMode.DISABLED, ReadingMode.LTR))
        assertEquals(TapAction.TOGGLE_HUD, TapZoneResolver.resolve(0.95f, 0.5f, TapZoneMode.DISABLED, ReadingMode.RTL))
    }

    @Test
    fun `L-shaped mode supports top-left prev and bottom-right next`() {
        assertEquals(TapAction.PREV_PAGE, TapZoneResolver.resolve(0.5f, 0.1f, TapZoneMode.L_SHAPED, ReadingMode.LTR))
        assertEquals(TapAction.NEXT_PAGE, TapZoneResolver.resolve(0.5f, 0.85f, TapZoneMode.L_SHAPED, ReadingMode.LTR))
        assertEquals(TapAction.TOGGLE_HUD, TapZoneResolver.resolve(0.5f, 0.5f, TapZoneMode.L_SHAPED, ReadingMode.LTR))
    }
}
