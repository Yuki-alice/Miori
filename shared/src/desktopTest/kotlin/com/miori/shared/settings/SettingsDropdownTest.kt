package com.miori.shared.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import com.miori.core.database.repository.AppSettings
import com.miori.core.database.repository.AppThemeMode
import com.miori.core.database.repository.BottomNavStyle
import com.miori.core.database.repository.ReaderPreferences
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.theme.AppRootTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class SettingsDropdownTest {
    @Test
    fun wideSettingsDropdownOpensUnderPointerAndSelectsValue() {
        for (width in listOf(960, 1280)) {
            runDropdownFlow(width)
        }
    }

    @Test
    fun compactSettingsDetailKeepsItsDropdownHost() {
        runDropdownFlow(420)
    }

    private fun runDropdownFlow(width: Int) {
        var appSettings by mutableStateOf(AppSettings(topBarBlurStyle = TopBarBlurStyle.OFF))
        var category by mutableStateOf<SettingsCategory?>(null)
        val selected = mutableListOf<BottomNavStyle>()
        val update: (BottomNavStyle) -> Unit = {
            selected += it
            appSettings = appSettings.copy(bottomNavStyle = it)
        }
        val scene = ImageComposeScene(width = width, height = 900, density = Density(1f)) {
            AppRootTheme(themeMode = AppThemeMode.LIGHT) {
                val activeCategory = category
                if (activeCategory == null) {
                    SettingsScreen(
                        appSettings = appSettings,
                        globalPrefs = ReaderPreferences(),
                        onBack = {},
                        onOpenCategory = { category = it },
                        onSelectBottomNavStyle = update,
                    )
                } else {
                    com.miori.shared.FullScreenSubPage(
                        title = activeCategory.localizedTitle,
                        useCompactBar = false,
                        blurStyle = TopBarBlurStyle.OFF,
                        onBack = { category = null },
                    ) { padding, _ ->
                        SettingsSubPageScreen(
                            category = activeCategory,
                            appSettings = appSettings,
                            globalPrefs = ReaderPreferences(),
                            contentPadding = padding,
                            onSelectBottomNavStyle = update,
                        )
                    }
                }
            }
        }
        try {
            val ui = PointerScene(scene)
            ui.frames()
            if (width < 840) {
                ui.click("外观")
                ui.frames()
            }
            repeat(2) {
                ui.click("导航栏样式")
                ui.frames()
                val row = ui.requireClickTarget("导航栏样式")
                val option = ui.requireClickTarget("悬浮胶囊")
                assertTrue(
                    option.boundsInRoot.left >= 0f && option.boundsInRoot.right <= width &&
                        option.boundsInRoot.top >= 0f && option.boundsInRoot.bottom <= 900,
                    "Dropdown must be within the host at width $width",
                )
                assertTrue(option.boundsInRoot.right > row.boundsInRoot.left, "Dropdown must anchor in the active pane")
                if (it == 0) {
                    ui.click(Offset(8f, 8f))
                    ui.frames()
                    assertNull(ui.clickTarget("悬浮胶囊"), "Clicking outside dismisses the dropdown")
                    assertTrue(selected.isEmpty())
                } else {
                    ui.click(option.boundsInRoot.center)
                    ui.frames()
                    assertEquals(listOf(BottomNavStyle.FLOATING_MIUIX), selected)
                    assertEquals(BottomNavStyle.FLOATING_MIUIX, appSettings.bottomNavStyle)
                }
            }
        } finally {
            scene.close()
        }
    }

    private class PointerScene(private val scene: ImageComposeScene) {
        private var frameNanos = 0L

        fun frames(count: Int = 40) {
            repeat(count) {
                frameNanos += 16_666_667L
                scene.render(frameNanos).close()
            }
        }

        fun clickTarget(text: String): SemanticsNode? =
            scene.semanticsOwners.asSequence().flatMap { it.getAllSemanticsNodes(mergingEnabled = true).asSequence() }
                .firstOrNull { node ->
                    node.config.getOrNull(SemanticsActions.OnClick) != null &&
                        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
                }

        fun requireClickTarget(text: String) =
            assertNotNull(clickTarget(text), "No visible-clickable node for: $text")

        fun click(text: String) = click(requireClickTarget(text).boundsInRoot.center)

        fun click(position: Offset) {
            scene.sendPointerEvent(PointerEventType.Move, position, type = PointerType.Mouse)
            scene.sendPointerEvent(
                PointerEventType.Press,
                position,
                type = PointerType.Mouse,
                button = PointerButton.Primary,
            )
            scene.sendPointerEvent(
                PointerEventType.Release,
                position,
                type = PointerType.Mouse,
                button = PointerButton.Primary,
            )
        }
    }
}
