package com.miori.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ContractSerializationTest {

    @Test
    fun `manifest and image transforms round-trip cleanly`() {
        val manifestJson = """
            {
              "id": "org.miori.demo",
              "name": "Demo Source",
              "version": "1.0.0",
              "apiVersion": 1,
              "minAppVersion": "0.1.0",
              "lang": "zh-CN",
              "mediaTypes": ["comic", "novel"],
              "nsfw": false,
              "baseUrls": ["https://example.invalid"],
              "capabilities": ["popular", "search", "comments", "lazy_page_resolve"],
              "rateLimit": { "permits": 4, "periodMs": 1000 }
            }
        """.trimIndent()

        val manifest = ContractJson.decodeFromString<PluginManifest>(manifestJson)
        assertEquals("org.miori.demo", manifest.id)
        assertEquals(listOf(MediaType.COMIC, MediaType.NOVEL), manifest.mediaTypes)
        assertEquals(4, manifest.rateLimit?.permits)

        val pageJson = """
            {
              "index": 0,
              "image": {
                "url": "https://cdn.example.invalid/001.webp",
                "headers": { "Referer": "https://example.invalid/" },
                "transforms": [
                  { "type": "vertical_tile_reverse", "slices": 10, "remainderMode": "bottom_to_first" },
                  { "type": "crop", "x": 0, "y": 0, "width": 200, "height": 300 }
                ]
              }
            }
        """.trimIndent()

        val page = ContractJson.decodeFromString<ComicPage>(pageJson)
        assertEquals(2, page.image?.transforms?.size)
        assertIs<ImageTransform.VerticalTileReverse>(page.image?.transforms?.get(0))
        assertIs<ImageTransform.Crop>(page.image?.transforms?.get(1))
    }

    @Test
    fun `filters and auth schemes decode polymorphically`() {
        val filtersJson = """
            [
              { "type": "header", "id": "h1", "label": "Genre" },
              { "type": "tristate", "id": "tag_action", "label": "Action", "default": 1 },
              {
                "type": "sort",
                "id": "sort",
                "label": "Sort By",
                "options": [{ "value": "pop", "label": "Popular" }],
                "default": { "value": "pop", "ascending": false }
              }
            ]
        """.trimIndent()

        val filters = ContractJson.decodeFromString<List<FilterDef>>(filtersJson)
        assertEquals(3, filters.size)
        assertIs<FilterDef.TriState>(filters[1])
        assertIs<FilterDef.Sort>(filters[2])

        val oauthJson = """{ "type": "oauth2_pkce", "callbackUrlPrefix": "pixiv://account/login" }"""
        val scheme = ContractJson.decodeFromString<AuthScheme>(oauthJson)
        assertIs<AuthScheme.OAuth2Pkce>(scheme)
        assertEquals("pixiv://account/login", scheme.callbackUrlPrefix)
    }
}
