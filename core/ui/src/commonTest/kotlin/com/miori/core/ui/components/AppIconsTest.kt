package com.miori.core.ui.components

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppIconsTest {
    @Test
    fun `all 40 application icons initialize cleanly with standard 24dp geometry`() {
        val allIcons = listOf(
            AppIcons.AddFolder,
            AppIcons.Back,
            AppIcons.Book,
            AppIcons.BookSelected,
            AppIcons.Bookmark,
            AppIcons.Bookmarked,
            AppIcons.Channels,
            AppIcons.ChevronBackward,
            AppIcons.ChevronForward,
            AppIcons.Close,
            AppIcons.Compass,
            AppIcons.CompassSelected,
            AppIcons.Download,
            AppIcons.ExpandLess,
            AppIcons.ExpandMore,
            AppIcons.Filter,
            AppIcons.Folder,
            AppIcons.GridView,
            AppIcons.Hide,
            AppIcons.Info,
            AppIcons.ListView,
            AppIcons.Messages,
            AppIcons.More,
            AppIcons.Ok,
            AppIcons.Pause,
            AppIcons.Plugin,
            AppIcons.Profile,
            AppIcons.ProfileSelected,
            AppIcons.ReadingRecord,
            AppIcons.Recent,
            AppIcons.Refresh,
            AppIcons.Search,
            AppIcons.Settings,
            AppIcons.Sort,
            AppIcons.Storage,
            AppIcons.Store,
            AppIcons.Tags,
            AppIcons.Tune,
            AppIcons.Update,
            AppIcons.Waiting,
        )

        assertEquals(40, allIcons.size)
        allIcons.forEach { vector ->
            assertEquals(24.dp, vector.defaultWidth, "${vector.name} defaultWidth")
            assertEquals(24.dp, vector.defaultHeight, "${vector.name} defaultHeight")
            assertEquals(24f, vector.viewportWidth, "${vector.name} viewportWidth")
            assertEquals(24f, vector.viewportHeight, "${vector.name} viewportHeight")
            assertTrue(vector.root.size > 0, "${vector.name} root should contain vector paths")
        }

        assertTrue(AppIcons.Back.autoMirror)
        assertTrue(AppIcons.ListView.autoMirror)
        assertTrue(AppIcons.Tags.autoMirror)
        assertFalse(AppIcons.Search.autoMirror)
    }
}
