package com.miori.shared.settings

import com.miori.shared.resources.Res
import com.miori.shared.resources.settings_appearance_summary
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsResourcesTest {
    @Test
    fun appearanceSummaryFormatsItsLocalizedLabels() = runTest {
        assertEquals(
            "跟随系统 · 液态玻璃",
            getString(Res.string.settings_appearance_summary, "跟随系统", "液态玻璃"),
        )
    }
}
