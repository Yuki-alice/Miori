package com.miori.feature.comic.local

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.parser.Parser
import com.miori.core.model.MediaStatus
import com.miori.core.model.ContractJson
import kotlinx.serialization.Serializable

data class ParsedComicMetadata(
    val title: String? = null,
    val subtitle: String? = null,
    val description: String? = null,
    val authors: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val tagGroups: Map<String, List<String>> = emptyMap(),
    val status: MediaStatus = MediaStatus.UNKNOWN,
)

@Serializable
private data class DetailsJsonPayload(
    val title: String? = null,
    val subtitle: String? = null,
    val author: String? = null,
    val authors: List<String>? = null,
    val artist: String? = null,
    val description: String? = null,
    val genre: List<String>? = null,
    val tags: List<String>? = null,
    val status: String? = null,
)

object ComicMetadataParser {

    fun parseComicInfoXml(xml: String): ParsedComicMetadata {
        val doc = Ksoup.parse(html = xml, parser = Parser.xmlParser())
        fun tagText(name: String): String? =
            doc.selectFirst(name)?.text()?.trim()?.takeIf { it.isNotEmpty() }

        val title = tagText("Series") ?: tagText("Title")
        val subtitle = if (tagText("Series") != null) tagText("Title") else null
        val description = tagText("Summary")

        val writers = splitCsv(tagText("Writer"))
        val pencillers = splitCsv(tagText("Penciller"))
        val authors = (writers + pencillers).distinct()

        val genres = splitCsv(tagText("Genre"))
        val extraTags = splitCsv(tagText("Tags"))
        val allTags = (genres + extraTags).distinct()

        val tagGroups = buildMap {
            if (writers.isNotEmpty()) put("author", writers)
            if (pencillers.isNotEmpty()) put("artist", pencillers)
            if (genres.isNotEmpty()) put("genre", genres)
            if (extraTags.isNotEmpty()) put("misc", extraTags)
        }

        return ParsedComicMetadata(
            title = title,
            subtitle = subtitle,
            description = description,
            authors = authors,
            tags = allTags,
            tagGroups = tagGroups,
        )
    }

    fun parseDetailsJson(json: String): ParsedComicMetadata {
        val payload = runCatching { ContractJson.decodeFromString<DetailsJsonPayload>(json) }.getOrNull()
            ?: return ParsedComicMetadata()

        val authors = buildList {
            payload.authors?.let { addAll(it) }
            payload.author?.takeIf { it.isNotBlank() }?.let { add(it) }
            payload.artist?.takeIf { it.isNotBlank() }?.let { add(it) }
        }.distinct()

        val genres = payload.genre.orEmpty().filter { it.isNotBlank() }
        val tags = (genres + payload.tags.orEmpty().filter { it.isNotBlank() }).distinct()
        val tagGroups = buildMap {
            if (authors.isNotEmpty()) put("author", authors)
            if (genres.isNotEmpty()) put("genre", genres)
        }

        val status = when (payload.status?.lowercase()?.trim()) {
            "ongoing", "连载", "1" -> MediaStatus.ONGOING
            "completed", "完结", "2" -> MediaStatus.COMPLETED
            "hiatus", "休刊", "6" -> MediaStatus.HIATUS
            "cancelled", "腰斩", "5" -> MediaStatus.CANCELLED
            else -> MediaStatus.UNKNOWN
        }

        return ParsedComicMetadata(
            title = payload.title?.takeIf { it.isNotBlank() },
            subtitle = payload.subtitle?.takeIf { it.isNotBlank() },
            description = payload.description?.takeIf { it.isNotBlank() },
            authors = authors,
            tags = tags,
            tagGroups = tagGroups,
            status = status,
        )
    }

    private fun splitCsv(raw: String?): List<String> =
        raw?.split(',', ';', '、')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()
}
