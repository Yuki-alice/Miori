package com.miori.shared.shell

import com.miori.core.model.ContractJson
import com.miori.shared.settings.SettingsCategory
import kotlinx.serialization.json.JsonPrimitive
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ShellNavigationTest {
    @Test
    fun `identical destinations at different depths have independent entry state`() {
        val stack = navBackStackOf(ShellEntry(ShellRoute.MainTabs))
        stack.navigate(AppShellAction.OpenComicDetail("first"))
        val first = stack.last()
        stack.navigate(AppShellAction.OpenComicDetail("second"))
        stack.navigate(AppShellAction.OpenComicDetail("first"))

        assertEquals(ShellRoute.ComicDetail(mediaId = "first"), (stack.last() as ShellEntry).route)
        assertNotEquals(first, stack.last())
        stack.navigate(AppShellAction.NavigateBack)
        stack.navigate(AppShellAction.NavigateBack)
        assertEquals(first, stack.last())
    }

    @Test
    fun `source replacement preserves the back path and saved arguments`() {
        val stack = navBackStackOf(ShellEntry(ShellRoute.MainTabs))
        stack.navigate(AppShellAction.OpenSourceBrowse("source", "query", mapOf("genre" to JsonPrimitive("fiction"))))
        val original = stack.last() as ShellEntry
        assertEquals(original, ContractJson.decodeFromString<ShellEntry>(ContractJson.encodeToString(original)))

        stack.navigate(AppShellAction.ReplaceSourceBrowse("next-source", "latest"))
        assertEquals(2, stack.size)
        assertEquals(
            ShellRoute.SourceBrowse("next-source", initialChannelKey = "latest"),
            (stack.last() as ShellEntry).route,
        )
        stack.navigate(AppShellAction.NavigateBack)
        stack.navigate(AppShellAction.NavigateBack)
        assertEquals(ShellRoute.MainTabs, (stack.single() as ShellEntry).route)
    }

    @Test
    fun `settings category detail serializes cleanly and pops back to settings`() {
        val stack = navBackStackOf(ShellEntry(ShellRoute.MainTabs))
        stack.navigate(AppShellAction.OpenSettings)
        stack.navigate(AppShellAction.OpenSettingsCategory(SettingsCategory.APPEARANCE))

        val detailEntry = stack.last() as ShellEntry
        assertEquals(ShellRoute.SettingsDetail(SettingsCategory.APPEARANCE), detailEntry.route)
        assertEquals(detailEntry, ContractJson.decodeFromString<ShellEntry>(ContractJson.encodeToString(detailEntry)))

        stack.navigate(AppShellAction.NavigateBack)
        assertEquals(ShellRoute.Settings, (stack.last() as ShellEntry).route)
    }
}
