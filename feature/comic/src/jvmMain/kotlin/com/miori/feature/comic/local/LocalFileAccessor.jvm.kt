package com.miori.feature.comic.local

import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import java.io.File
import java.util.zip.ZipFile

actual class PlatformFileContext

actual class LocalFileAccessor actual constructor(
    private val context: PlatformFileContext,
) {
    actual suspend fun scanRoot(rootUri: String): List<ScannedComic> = withContext(Dispatchers.IO) {
        val rootDir = resolveLocalFile(rootUri)
        if (!rootDir.exists() || !rootDir.isDirectory) return@withContext emptyList()

        val children = rootDir.listFiles()
            ?.filter { !LocalComicRules.isIgnoredName(it.name) }
            ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
            ?: emptyList()

        val subDirs = children.filter { it.isDirectory }
        val archives = children.filter { it.isFile && LocalComicRules.isArchiveFile(it.name) }
        val directImages = children.filter { it.isFile && LocalComicRules.isImageFile(it.name) }

        val comics = mutableListOf<ScannedComic>()

        // Case 1: Root itself directly contains images and no series subdirs/archives -> treat root as a single comic
        if (subDirs.isEmpty() && archives.isEmpty() && directImages.isNotEmpty()) {
            scanSeriesDirectory(rootDir)?.let { comics.add(it) }
            return@withContext comics
        }

        // Case 2: Direct subdirectories -> each is a comic series
        for (dir in subDirs) {
            scanSeriesDirectory(dir)?.let { comics.add(it) }
        }

        // Case 3: Standalone CBZ/ZIP placed directly inside root -> single-chapter comic
        for (archive in archives) {
            val pages = listZipImageEntries(archive)
            if (pages.isNotEmpty()) {
                val title = LocalComicRules.stripArchiveExtension(archive.name)
                comics.add(
                    ScannedComic(
                        externalId = archive.canonicalPath,
                        title = title,
                        coverUri = null,
                        localPath = archive.canonicalPath,
                        chapters = listOf(
                            ScannedChapter(
                                externalId = archive.canonicalPath,
                                title = "全一话",
                                groupName = null,
                                chapterNumber = 1.0,
                                pageCount = pages.size,
                                sortIndex = 0,
                                localPath = archive.canonicalPath,
                                storageType = ChapterStorageType.ZIP_ARCHIVE,
                            ),
                        ),
                    ),
                )
            }
        }

        comics.sortedWith(compareBy(NaturalOrderComparator) { it.title })
    }

    actual suspend fun listChapterPages(chapter: ChapterRecord): List<LocalComicPageSource> =
        withContext(Dispatchers.IO) {
            val path = chapter.localPath ?: return@withContext emptyList()
            when (chapter.storageType) {
                ChapterStorageType.ZIP_ARCHIVE -> {
                    val file = resolveLocalFile(path)
                    if (!file.isFile) return@withContext emptyList()
                    listZipImageEntries(file).map { entryName ->
                        LocalComicPageSource.ZipEntryPage(
                            archivePath = file.canonicalPath,
                            entryName = entryName,
                        )
                    }
                }
                ChapterStorageType.DIRECTORY -> {
                    val dir = resolveLocalFile(path)
                    if (!dir.isDirectory) return@withContext emptyList()
                    dir.listFiles()
                        ?.filter { it.isFile && LocalComicRules.isImageFile(it.name) && !LocalComicRules.isCoverFile(it.name) }
                        ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
                        ?.ifEmpty {
                            // If a single-chapter directory only had cover.* and no other images, include everything
                            dir.listFiles()
                                ?.filter { it.isFile && LocalComicRules.isImageFile(it.name) }
                                ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
                                .orEmpty()
                        }
                        ?.map { LocalComicPageSource.FilePage(it.canonicalPath) }
                        .orEmpty()
                }
                ChapterStorageType.REMOTE,
                ChapterStorageType.EPUB,
                ChapterStorageType.TXT -> emptyList()
            }
        }

    actual suspend fun readZipEntryBytes(archivePath: String, entryName: String): ByteArray =
        withContext(Dispatchers.IO) {
            val file = resolveLocalFile(archivePath)
            ZipFile(file).use { zip ->
                val entry = zip.getEntry(entryName)
                    ?: error("Zip entry not found: $entryName in $archivePath")
                zip.getInputStream(entry).use { it.readBytes() }
            }
        }

    actual suspend fun readFileBytes(path: String): ByteArray =
        withContext(Dispatchers.IO) {
            resolveLocalFile(path).readBytes()
        }

    actual suspend fun listZipEntries(archivePath: String): List<String> =
        withContext(Dispatchers.IO) {
            val file = resolveLocalFile(archivePath)
            runCatching {
                ZipFile(file).use { zip ->
                    zip.entries().asSequence()
                        .filter { !it.isDirectory }
                        .map { it.name }
                        .toList()
                }
            }.getOrDefault(emptyList())
        }

    private fun scanSeriesDirectory(seriesDir: File): ScannedComic? {
        val entries = seriesDir.listFiles()
            ?.filter { !LocalComicRules.isIgnoredName(it.name) }
            ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
            ?: return null

        val coverFile = entries.firstOrNull { it.isFile && LocalComicRules.isCoverFile(it.name) }
        val comicInfoFile = entries.firstOrNull { it.isFile && it.name.equals("ComicInfo.xml", ignoreCase = true) }
        val detailsJsonFile = entries.firstOrNull { it.isFile && it.name.equals("details.json", ignoreCase = true) }

        val metadata = when {
            comicInfoFile != null -> runCatching {
                ComicMetadataParser.parseComicInfoXml(comicInfoFile.readText(Charsets.UTF_8))
            }.getOrNull()
            detailsJsonFile != null -> runCatching {
                ComicMetadataParser.parseDetailsJson(detailsJsonFile.readText(Charsets.UTF_8))
            }.getOrNull()
            else -> null
        }

        val subDirs = entries.filter { it.isDirectory }
        val archives = entries.filter { it.isFile && LocalComicRules.isArchiveFile(it.name) }
        val directImages = entries.filter {
            it.isFile && LocalComicRules.isImageFile(it.name) && !LocalComicRules.isCoverFile(it.name)
        }

        val chapters = mutableListOf<ScannedChapter>()

        if (subDirs.isNotEmpty() || archives.isNotEmpty()) {
            // Multi-chapter comic: combine child dirs & archives in natural order
            val chapterCandidates = (subDirs + archives)
                .sortedWith(compareBy(NaturalOrderComparator) { it.name })

            for (candidate in chapterCandidates) {
                if (candidate.isDirectory) {
                    val imgs = candidate.listFiles()
                        ?.filter { it.isFile && LocalComicRules.isImageFile(it.name) }
                        ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
                        .orEmpty()
                    if (imgs.isNotEmpty()) {
                        chapters.add(
                            ScannedChapter(
                                externalId = candidate.canonicalPath,
                                title = candidate.name,
                                groupName = null,
                                chapterNumber = LocalComicRules.extractChapterNumber(candidate.name),
                                pageCount = imgs.size,
                                sortIndex = chapters.size,
                                localPath = candidate.canonicalPath,
                                storageType = ChapterStorageType.DIRECTORY,
                            ),
                        )
                    } else {
                        // Support 1-level nested volume/group folders (e.g. "单行本/Vol.1.cbz" or "番外/Ex 1/")
                        val nested = candidate.listFiles()
                            ?.filter { !LocalComicRules.isIgnoredName(it.name) }
                            ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
                            .orEmpty()
                        for (child in nested) {
                            if (child.isDirectory) {
                                val nestedImgs = child.listFiles()
                                    ?.filter { it.isFile && LocalComicRules.isImageFile(it.name) }
                                    .orEmpty()
                                if (nestedImgs.isNotEmpty()) {
                                    chapters.add(
                                        ScannedChapter(
                                            externalId = child.canonicalPath,
                                            title = child.name,
                                            groupName = candidate.name,
                                            chapterNumber = LocalComicRules.extractChapterNumber(child.name),
                                            pageCount = nestedImgs.size,
                                            sortIndex = chapters.size,
                                            localPath = child.canonicalPath,
                                            storageType = ChapterStorageType.DIRECTORY,
                                        ),
                                    )
                                }
                            } else if (child.isFile && LocalComicRules.isArchiveFile(child.name)) {
                                val zipImgs = listZipImageEntries(child)
                                if (zipImgs.isNotEmpty()) {
                                    val chTitle = LocalComicRules.stripArchiveExtension(child.name)
                                    chapters.add(
                                        ScannedChapter(
                                            externalId = child.canonicalPath,
                                            title = chTitle,
                                            groupName = candidate.name,
                                            chapterNumber = LocalComicRules.extractChapterNumber(chTitle),
                                            pageCount = zipImgs.size,
                                            sortIndex = chapters.size,
                                            localPath = child.canonicalPath,
                                            storageType = ChapterStorageType.ZIP_ARCHIVE,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                } else if (candidate.isFile && LocalComicRules.isArchiveFile(candidate.name)) {
                    val zipImgs = listZipImageEntries(candidate)
                    if (zipImgs.isNotEmpty()) {
                        val chTitle = LocalComicRules.stripArchiveExtension(candidate.name)
                        chapters.add(
                            ScannedChapter(
                                externalId = candidate.canonicalPath,
                                title = chTitle,
                                groupName = null,
                                chapterNumber = LocalComicRules.extractChapterNumber(chTitle),
                                pageCount = zipImgs.size,
                                sortIndex = chapters.size,
                                localPath = candidate.canonicalPath,
                                storageType = ChapterStorageType.ZIP_ARCHIVE,
                            ),
                        )
                    }
                }
            }
        } else if (directImages.isNotEmpty()) {
            // Single-chapter comic folder
            chapters.add(
                ScannedChapter(
                    externalId = seriesDir.canonicalPath,
                    title = "全一话",
                    groupName = null,
                    chapterNumber = 1.0,
                    pageCount = directImages.size,
                    sortIndex = 0,
                    localPath = seriesDir.canonicalPath,
                    storageType = ChapterStorageType.DIRECTORY,
                ),
            )
        }

        if (chapters.isEmpty()) return null

        val fallbackCover = coverFile?.toURI()?.toString()
            ?: directImages.firstOrNull()?.toURI()?.toString()
            ?: run {
                val firstDirChapter = chapters.firstOrNull { it.storageType == ChapterStorageType.DIRECTORY }
                if (firstDirChapter != null) {
                    File(firstDirChapter.localPath).listFiles()
                        ?.filter { it.isFile && LocalComicRules.isImageFile(it.name) }
                        ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
                        ?.firstOrNull()
                        ?.toURI()
                        ?.toString()
                } else {
                    null
                }
            }

        return ScannedComic(
            externalId = seriesDir.canonicalPath,
            title = metadata?.title ?: seriesDir.name,
            subtitle = metadata?.subtitle,
            coverUri = fallbackCover,
            authors = metadata?.authors.orEmpty(),
            tags = metadata?.tags.orEmpty(),
            tagGroups = metadata?.tagGroups.orEmpty(),
            description = metadata?.description,
            status = metadata?.status ?: com.miori.core.model.MediaStatus.UNKNOWN,
            localPath = seriesDir.canonicalPath,
            chapters = chapters,
        )
    }

    private fun listZipImageEntries(archive: File): List<String> {
        return runCatching {
            ZipFile(archive).use { zip ->
                zip.entries().asSequence()
                    .filter { !it.isDirectory && LocalComicRules.isImageFile(it.name) }
                    .map { it.name }
                    .sortedWith(NaturalOrderComparator)
                    .toList()
            }
        }.getOrDefault(emptyList())
    }

    private fun resolveLocalFile(uriOrPath: String): File {
        return if (uriOrPath.startsWith("file://")) {
            File(java.net.URI(uriOrPath))
        } else {
            File(uriOrPath)
        }
    }
}

actual fun platformOkioFileSystem(): FileSystem = FileSystem.SYSTEM

actual fun platformDownloadCacheDir(context: PlatformFileContext): Path =
    File(System.getProperty("user.home"), ".miori/downloads").absolutePath.toPath()
