package com.miori.feature.browse.hub

import com.miori.core.database.repository.InstalledPluginRecord
import com.miori.core.model.MediaType
import com.miori.core.model.PluginManifest
import com.miori.core.model.RepoPluginEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class PluginManagementSearchTest {
    @Test
    fun installedSearchPreservesOrderAndIncludesDisabledSources() {
        val normal = plugin("normal", "常读", true)
        val pending = plugin("archive.reader", "Archive Reader", false)
        assertEquals(listOf(normal, pending), filterInstalledPlugins(listOf(normal, pending), " "))
        assertEquals(listOf(pending), filterInstalledPlugins(listOf(normal, pending), "ARCHIVE reader en 1.2"))
        assertEquals(emptyList(), filterInstalledPlugins(listOf(normal, pending), "mismatch"))
    }

    @Test
    fun repositorySearchMatchesVersionIdAndDescriptionWithoutMixingEntries() {
        val first = RepoPluginEntry("reader.archive", "Archive Reader", "2.1", lang = "ja", description = "Short fiction", scriptUrl = "https://example.invalid/archive.js")
        val second = first.copy(id = "other", name = "Comics", description = "Adventure")
        assertEquals(listOf(first), filterRepositoryPlugins(listOf(first, second), "FICTION ja 2.1 reader"))
        assertEquals(emptyList(), filterRepositoryPlugins(listOf(first, second), "fiction adventure"))
    }

    private fun plugin(id: String, name: String, enabled: Boolean): InstalledPluginRecord = InstalledPluginRecord(
        manifest = PluginManifest(
            id = id,
            name = name,
            version = "1.2.0",
            minAppVersion = "0.1.0",
            lang = "en",
            mediaTypes = listOf(MediaType.COMIC),
        ),
        repoUrl = null,
        scriptUrl = null,
        scriptCode = "",
        enabled = enabled,
        installedAt = 0,
        updatedAt = 0,
    )
}
