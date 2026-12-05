package com.miori.plugin.engine

import com.miori.core.database.createInMemoryAppDatabase
import com.miori.core.database.repository.PluginRepository
import com.miori.core.model.MediaType
import com.miori.core.model.NovelBlock
import com.miori.core.model.NovelContentFormat
import com.miori.core.model.PageRequest
import com.miori.core.model.PostCommentRequest
import com.miori.core.network.ManagedNetworkClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PluginManagerTest {

    private fun testClient(mockEngine: MockEngine): ManagedNetworkClient =
        ManagedNetworkClient(engine = mockEngine)

    @Test
    fun `installs plugin persists storage and resolves settings and tags`() = runTest {
        val db = createInMemoryAppDatabase()
        val repo = PluginRepository(db)
        val network = testClient(MockEngine { respond("", HttpStatusCode.NotFound) })
        val manager = PluginManager(repo, network)

        try {
            val installed = manager.installFromScript(OfflineDemoPluginScript.code)
            assertEquals("org.sample.offline.showcase", installed.manifest.id)

            manager.updatePluginSettings(
                installed.manifest.id,
                mapOf("preferred_cdn" to JsonPrimitive("mirror-jp")),
            )

            val session = manager.getSession(installed.manifest.id)
            val detail = session.getDetail("demo-001", MediaType.COMIC)
            assertTrue(detail.description.orEmpty().contains("mirror-jp"))

            val tagRoute = session.resolveTagSearch("题材", "科幻")
            assertNotNull(tagRoute)
            assertEquals("科幻", tagRoute.query)

            val feeds = session.getFeeds()
            assertEquals(3, feeds.size)
            val completedFeed = session.loadFeed("completed_picks")
            assertEquals(1, completedFeed.items.size)

            // Login + comment persists in plugin_kv across session reload
            val authBefore = session.getAuthState()
            assertFalse(authBefore?.loggedIn ?: false)
            val loggedIn = session.login(mapOf("username" to "ReaderOne", "password" to "pw"))
            assertTrue(loggedIn.loggedIn)
            assertEquals("ReaderOne", loggedIn.displayName)
            session.postComment(PostCommentRequest("demo-001", MediaType.COMIC, content = "Saved in SQLite"))

            manager.evictSession(installed.manifest.id)
            val reloadedSession = manager.getSession(installed.manifest.id)
            val authAfter = reloadedSession.getAuthState()
            assertTrue(authAfter?.loggedIn == true)
            assertEquals("ReaderOne", authAfter.displayName)

            val comments = reloadedSession.getComments("demo-001", MediaType.COMIC, PageRequest())
            assertEquals("Saved in SQLite", comments.items.first().content)

            // Verify novel chapter, chapter comments, and deep link resolution
            val novel = reloadedSession.getNovelChapter("demo-novel-001", "nov-1")
            assertEquals(NovelContentFormat.BLOCKS, novel.format)
            val blocks = assertNotNull(novel.blocks)
            assertTrue(blocks.any { it is NovelBlock.Heading })
            assertTrue(blocks.any { it is NovelBlock.Image })

            val chComments = reloadedSession.getChapterComments("demo-001", "ch-1")
            assertTrue(chComments.items.isNotEmpty())

            val deepComic = reloadedSession.resolveDeepLink("https://example.invalid/series/demo-001")
            assertEquals("demo-001", deepComic?.mediaId)
            assertEquals(MediaType.COMIC, deepComic?.mediaType)

            val deepNovel = reloadedSession.resolveDeepLink("demo-novel-001")
            assertEquals("demo-novel-001", deepNovel?.mediaId)
            assertEquals(MediaType.NOVEL, deepNovel?.mediaType)
        } finally {
            manager.closeAll()
        }
    }

    @Test
    fun `fetches repo index object and installs plugin from url`() = runTest {
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/repo.json" -> respond(
                    content = """
                        {
                          "name": "Community Test Repo",
                          "plugins": [
                            {
                              "id": "org.sample.offline.showcase",
                              "name": "离线示例源",
                              "version": "1.0.0",
                              "scriptUrl": "https://repo.invalid/plugins/showcase.js"
                            }
                          ]
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/plugins/showcase.js" -> respond(
                    content = OfflineDemoPluginScript.code,
                    status = HttpStatusCode.OK,
                )
                else -> respond("Not found", HttpStatusCode.NotFound)
            }
        }
        val db = createInMemoryAppDatabase()
        val manager = PluginManager(PluginRepository(db), testClient(mockEngine))

        try {
            val (repo, index) = manager.subscribeAndFetchRepo("https://repo.invalid/repo.json")
            assertEquals("Community Test Repo", repo.name)
            assertEquals(1, index.plugins.size)

            val installed = manager.installFromUrl(index.plugins.first().scriptUrl, repo.url)
            assertEquals("org.sample.offline.showcase", installed.manifest.id)
            assertEquals("https://repo.invalid/repo.json", installed.repoUrl)
        } finally {
            manager.closeAll()
        }
    }
}
