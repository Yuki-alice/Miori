package com.miori.feature.comic.local

import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.model.MediaStatus

sealed interface LocalComicPageSource {
    data class FilePage(val path: String) : LocalComicPageSource
    data class ZipEntryPage(val archivePath: String, val entryName: String) : LocalComicPageSource
}

data class ScannedChapter(
    val externalId: String,
    val title: String,
    val groupName: String?,
    val chapterNumber: Double?,
    val pageCount: Int,
    val sortIndex: Int,
    val localPath: String,
    val storageType: ChapterStorageType,
)

data class ScannedComic(
    val externalId: String,
    val title: String,
    val subtitle: String? = null,
    val coverUri: String? = null,
    val authors: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val tagGroups: Map<String, List<String>> = emptyMap(),
    val description: String? = null,
    val status: MediaStatus = MediaStatus.UNKNOWN,
    val localPath: String,
    val chapters: List<ScannedChapter>,
)

object LocalComicRules {
    val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "avif", "gif", "bmp")
    val ARCHIVE_EXTENSIONS = setOf("cbz", "zip")
    private val IGNORED_NAMES = setOf("thumbs.db", ".ds_store", "__macosx")
    private val COVER_FILE_NAMES = setOf(
        "cover.jpg", "cover.jpeg", "cover.png", "cover.webp", "cover.avif",
    )

    fun isIgnoredName(name: String): Boolean {
        val base = name.substringAfterLast('/').substringAfterLast('\\')
        if (base.isBlank()) return true
        if (base.startsWith(".")) return true
        if (IGNORED_NAMES.contains(base.lowercase())) return true
        return name.contains("__MACOSX", ignoreCase = true)
    }

    fun isImageFile(name: String): Boolean {
        if (isIgnoredName(name)) return false
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in IMAGE_EXTENSIONS
    }

    fun isArchiveFile(name: String): Boolean {
        if (isIgnoredName(name)) return false
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in ARCHIVE_EXTENSIONS
    }

    fun isCoverFile(name: String): Boolean {
        val base = name.substringAfterLast('/').substringAfterLast('\\').lowercase()
        return base in COVER_FILE_NAMES
    }

    fun stripArchiveExtension(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return if (ext in ARCHIVE_EXTENSIONS) name.substringBeforeLast('.') else name
    }

    fun extractChapterNumber(name: String): Double? {
        val match = Regex("""(\d+(?:\.\d+)?)""").find(name) ?: return null
        return match.groupValues[1].toDoubleOrNull()
    }

    fun mimeTypeForName(name: String): String? = when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "avif" -> "image/avif"
        "bmp" -> "image/bmp"
        else -> null
    }
}
