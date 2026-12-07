package com.miori.core.database.repository

import com.miori.core.model.ContractJson
import com.miori.core.model.NovelBlock
import com.miori.core.model.NovelContent
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

class ChapterCacheFiles(private val fileSystem: FileSystem) {
    fun readComicPages(record: ChapterDownloadRecord): List<Path>? {
        val directory = record.localDir?.toPath() ?: return null
        if (record.totalPages <= 0) return null
        val files = comicPages(directory)
        return (0 until record.totalPages).map { index -> files[index] ?: return null }
    }

    fun comicPages(directory: Path): Map<Int, Path> = numberedImages(directory, "")

    fun novelImages(directory: Path): Map<Int, Path> = numberedImages(directory, "img_")

    private fun numberedImages(directory: Path, prefix: String): Map<Int, Path> = fileSystem.listOrNull(directory).orEmpty()
        .mapNotNull { path ->
            if (!path.name.startsWith(prefix)) return@mapNotNull null
            val (index, extension) = path.name.removePrefix(prefix).split('.', limit = 2).takeIf { it.size == 2 }
                ?: return@mapNotNull null
            val number = index.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }?.toIntOrNull()
                ?: return@mapNotNull null
            (number to path).takeIf { extension.lowercase() in imageExtensions && hasContent(path) }
        }.toMap()

    fun readNovel(record: ChapterDownloadRecord, normalize: (NovelContent) -> NovelContent): NovelContent? {
        val directory = record.localDir?.let(::normalizeSeparators)?.toPath(normalize = true) ?: return null
        val json = directory / "content.json"
        if (!hasContent(json)) return null
        val content = normalize(fileSystem.read(json) { ContractJson.decodeFromString<NovelContent>(readUtf8()) })
        val images = content.blocks.orEmpty().filterIsInstance<NovelBlock.Image>()
        return content.takeIf { images.all { image ->
            val url = image.image.url
            url.startsWith("data:") || fileUriToPath(url)?.let { path ->
                path.parent == directory && hasContent(path)
            } == true
        } }
    }

    private fun fileUriToPath(url: String): Path? {
        if (!url.startsWith("file://")) return null
        val raw = url.removePrefix("file://")
        val withoutDriveSlash = if (raw.length >= 3 && raw[0] == '/' && raw[2] == ':') raw.substring(1) else raw
        return normalizeSeparators(withoutDriveSlash).toPath(normalize = true)
    }

    private fun normalizeSeparators(raw: String): String =
        if (Path.DIRECTORY_SEPARATOR == "\\") raw.replace('/', '\\') else raw.replace('\\', '/')

    fun hasContent(path: Path): Boolean = fileSystem.metadataOrNull(path)?.let {
        it.isRegularFile && (it.size ?: 0L) > 0
    } ?: false

    private companion object {
        val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "avif", "gif", "bmp")
    }
}
