package com.miori.feature.comic.local

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.miori.core.database.repository.ChapterRecord
import com.miori.core.database.repository.ChapterStorageType
import com.miori.core.model.MediaStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import java.io.File
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

actual class PlatformFileContext(val androidContext: Context)

private data class SafChild(
    val documentId: String,
    val uri: Uri,
    val name: String,
    val isDirectory: Boolean,
)

actual class LocalFileAccessor actual constructor(
    private val context: PlatformFileContext,
) {
    private val resolver: ContentResolver get() = context.androidContext.contentResolver

    actual suspend fun scanRoot(rootUri: String): List<ScannedComic> = withContext(Dispatchers.IO) {
        if (!rootUri.startsWith("content://")) {
            return@withContext scanFileSystemRoot(File(rootUri))
        }
        val treeUri = Uri.parse(rootUri)
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val children = listSafChildren(treeUri, rootDocId)
            .filter { !LocalComicRules.isIgnoredName(it.name) }
            .sortedWith(compareBy(NaturalOrderComparator) { it.name })

        val subDirs = children.filter { it.isDirectory }
        val archives = children.filter { !it.isDirectory && LocalComicRules.isArchiveFile(it.name) }
        val directImages = children.filter { !it.isDirectory && LocalComicRules.isImageFile(it.name) }

        val comics = mutableListOf<ScannedComic>()

        if (subDirs.isEmpty() && archives.isEmpty() && directImages.isNotEmpty()) {
            val rootName = queryDisplayName(treeUri, rootDocId) ?: "Local Comic"
            scanSafSeriesDirectory(treeUri, rootDocId, rootUri, rootName)?.let { comics.add(it) }
            return@withContext comics
        }

        for (dir in subDirs) {
            scanSafSeriesDirectory(treeUri, dir.documentId, dir.uri.toString(), dir.name)?.let { comics.add(it) }
        }

        for (archive in archives) {
            val pages = listSafZipEntries(archive.uri)
            if (pages.isNotEmpty()) {
                val title = LocalComicRules.stripArchiveExtension(archive.name)
                comics.add(
                    ScannedComic(
                        externalId = archive.uri.toString(),
                        title = title,
                        localPath = archive.uri.toString(),
                        chapters = listOf(
                            ScannedChapter(
                                externalId = archive.uri.toString(),
                                title = "全一话",
                                groupName = null,
                                chapterNumber = 1.0,
                                pageCount = pages.size,
                                sortIndex = 0,
                                localPath = archive.uri.toString(),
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
            if (!path.startsWith("content://")) {
                return@withContext listFileSystemChapterPages(path, chapter.storageType)
            }
            val uri = Uri.parse(path)
            when (chapter.storageType) {
                ChapterStorageType.ZIP_ARCHIVE -> {
                    listSafZipEntries(uri).map { entryName ->
                        LocalComicPageSource.ZipEntryPage(archivePath = path, entryName = entryName)
                    }
                }
                ChapterStorageType.DIRECTORY -> {
                    val docId = DocumentsContract.getDocumentId(uri)
                    val children = listSafChildren(uri, docId)
                    children.filter { !it.isDirectory && LocalComicRules.isImageFile(it.name) && !LocalComicRules.isCoverFile(it.name) }
                        .sortedWith(compareBy(NaturalOrderComparator) { it.name })
                        .ifEmpty {
                            children.filter { !it.isDirectory && LocalComicRules.isImageFile(it.name) }
                                .sortedWith(compareBy(NaturalOrderComparator) { it.name })
                        }
                        .map { LocalComicPageSource.FilePage(it.uri.toString()) }
                }
                ChapterStorageType.REMOTE,
                ChapterStorageType.EPUB,
                ChapterStorageType.TXT -> emptyList()
            }
        }

    actual suspend fun readZipEntryBytes(archivePath: String, entryName: String): ByteArray =
        withContext(Dispatchers.IO) {
            if (!archivePath.startsWith("content://")) {
                return@withContext ZipFile(File(archivePath)).use { zip ->
                    val entry = zip.getEntry(entryName)
                        ?: error("Zip entry not found: $entryName")
                    zip.getInputStream(entry).use { it.readBytes() }
                }
            }
            val uri = Uri.parse(archivePath)
            resolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entry.name == entryName) {
                            return@withContext zis.readBytes()
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            error("Zip entry not found: $entryName in $archivePath")
        }

    actual suspend fun readFileBytes(path: String): ByteArray =
        withContext(Dispatchers.IO) {
            if (path.startsWith("content://")) {
                resolver.openInputStream(Uri.parse(path))?.use { it.readBytes() }
                    ?: error("Unable to open content URI: $path")
            } else {
                File(path).readBytes()
            }
        }

    actual suspend fun listZipEntries(archivePath: String): List<String> =
        withContext(Dispatchers.IO) {
            if (!archivePath.startsWith("content://")) {
                return@withContext runCatching {
                    ZipFile(File(archivePath)).use { zip ->
                        zip.entries().asSequence()
                            .filter { !it.isDirectory }
                            .map { it.name }
                            .toList()
                    }
                }.getOrDefault(emptyList())
            }
            runCatching {
                val names = mutableListOf<String>()
                resolver.openInputStream(Uri.parse(archivePath))?.use { stream ->
                    ZipInputStream(stream).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory) {
                                names.add(entry.name)
                            }
                            entry = zis.nextEntry
                        }
                    }
                }
                names
            }.getOrDefault(emptyList())
        }

    private fun scanSafSeriesDirectory(
        treeUri: Uri,
        seriesDocId: String,
        seriesUriString: String,
        seriesName: String,
    ): ScannedComic? {
        val entries = listSafChildren(treeUri, seriesDocId)
            .filter { !LocalComicRules.isIgnoredName(it.name) }
            .sortedWith(compareBy(NaturalOrderComparator) { it.name })

        val coverDoc = entries.firstOrNull { !it.isDirectory && LocalComicRules.isCoverFile(it.name) }
        val comicInfoDoc = entries.firstOrNull { !it.isDirectory && it.name.equals("ComicInfo.xml", ignoreCase = true) }
        val detailsDoc = entries.firstOrNull { !it.isDirectory && it.name.equals("details.json", ignoreCase = true) }

        val metadata = when {
            comicInfoDoc != null -> readSafText(comicInfoDoc.uri)?.let {
                runCatching { ComicMetadataParser.parseComicInfoXml(it) }.getOrNull()
            }
            detailsDoc != null -> readSafText(detailsDoc.uri)?.let {
                runCatching { ComicMetadataParser.parseDetailsJson(it) }.getOrNull()
            }
            else -> null
        }

        val subDirs = entries.filter { it.isDirectory }
        val archives = entries.filter { !it.isDirectory && LocalComicRules.isArchiveFile(it.name) }
        val directImages = entries.filter {
            !it.isDirectory && LocalComicRules.isImageFile(it.name) && !LocalComicRules.isCoverFile(it.name)
        }

        val chapters = mutableListOf<ScannedChapter>()
        var firstChapterFirstImageUri: String? = null

        if (subDirs.isNotEmpty() || archives.isNotEmpty()) {
            val candidates = (subDirs + archives).sortedWith(compareBy(NaturalOrderComparator) { it.name })
            for (candidate in candidates) {
                if (candidate.isDirectory) {
                    val imgs = listSafChildren(treeUri, candidate.documentId)
                        .filter { !it.isDirectory && LocalComicRules.isImageFile(it.name) }
                        .sortedWith(compareBy(NaturalOrderComparator) { it.name })
                    if (imgs.isNotEmpty()) {
                        if (firstChapterFirstImageUri == null) firstChapterFirstImageUri = imgs.first().uri.toString()
                        chapters.add(
                            ScannedChapter(
                                externalId = candidate.uri.toString(),
                                title = candidate.name,
                                groupName = null,
                                chapterNumber = LocalComicRules.extractChapterNumber(candidate.name),
                                pageCount = imgs.size,
                                sortIndex = chapters.size,
                                localPath = candidate.uri.toString(),
                                storageType = ChapterStorageType.DIRECTORY,
                            ),
                        )
                    }
                } else {
                    val zipImgs = listSafZipEntries(candidate.uri)
                    if (zipImgs.isNotEmpty()) {
                        val title = LocalComicRules.stripArchiveExtension(candidate.name)
                        chapters.add(
                            ScannedChapter(
                                externalId = candidate.uri.toString(),
                                title = title,
                                groupName = null,
                                chapterNumber = LocalComicRules.extractChapterNumber(title),
                                pageCount = zipImgs.size,
                                sortIndex = chapters.size,
                                localPath = candidate.uri.toString(),
                                storageType = ChapterStorageType.ZIP_ARCHIVE,
                            ),
                        )
                    }
                }
            }
        } else if (directImages.isNotEmpty()) {
            firstChapterFirstImageUri = directImages.first().uri.toString()
            chapters.add(
                ScannedChapter(
                    externalId = seriesUriString,
                    title = "全一话",
                    groupName = null,
                    chapterNumber = 1.0,
                    pageCount = directImages.size,
                    sortIndex = 0,
                    localPath = seriesUriString,
                    storageType = ChapterStorageType.DIRECTORY,
                ),
            )
        }

        if (chapters.isEmpty()) return null

        return ScannedComic(
            externalId = seriesUriString,
            title = metadata?.title ?: seriesName,
            subtitle = metadata?.subtitle,
            coverUri = coverDoc?.uri?.toString() ?: firstChapterFirstImageUri,
            authors = metadata?.authors.orEmpty(),
            tags = metadata?.tags.orEmpty(),
            tagGroups = metadata?.tagGroups.orEmpty(),
            description = metadata?.description,
            status = metadata?.status ?: MediaStatus.UNKNOWN,
            localPath = seriesUriString,
            chapters = chapters,
        )
    }

    private fun listSafChildren(treeUri: Uri, parentDocId: String): List<SafChild> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val result = mutableListOf<SafChild>()
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val docId = cursor.getString(idCol) ?: continue
                val name = cursor.getString(nameCol) ?: continue
                val mime = cursor.getString(mimeCol) ?: ""
                val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                result.add(SafChild(docId, docUri, name, isDir))
            }
        }
        return result
    }

    private fun queryDisplayName(treeUri: Uri, docId: String): String? {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        resolver.query(docUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        return null
    }

    private fun readSafText(uri: Uri): String? =
        runCatching {
            resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()

    private fun listSafZipEntries(uri: Uri): List<String> {
        return runCatching {
            val names = mutableListOf<String>()
            resolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && LocalComicRules.isImageFile(entry.name)) {
                            names.add(entry.name)
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            names.sortedWith(NaturalOrderComparator)
        }.getOrDefault(emptyList())
    }

    // Fallback for regular filesystem paths (e.g. app-private files or granted storage paths)
    private fun scanFileSystemRoot(rootDir: File): List<ScannedComic> {
        if (!rootDir.exists() || !rootDir.isDirectory) return emptyList()
        val children = rootDir.listFiles()
            ?.filter { !LocalComicRules.isIgnoredName(it.name) }
            ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
            ?: emptyList()
        val comics = mutableListOf<ScannedComic>()
        for (dir in children.filter { it.isDirectory }) {
            val entries = dir.listFiles()
                ?.filter { !LocalComicRules.isIgnoredName(it.name) }
                ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
                .orEmpty()
            val coverFile = entries.firstOrNull { it.isFile && LocalComicRules.isCoverFile(it.name) }
            val comicInfoFile = entries.firstOrNull { it.isFile && it.name.equals("ComicInfo.xml", ignoreCase = true) }
            val detailsFile = entries.firstOrNull { it.isFile && it.name.equals("details.json", ignoreCase = true) }
            val metadata = when {
                comicInfoFile != null -> runCatching {
                    ComicMetadataParser.parseComicInfoXml(comicInfoFile.readText(Charsets.UTF_8))
                }.getOrNull()
                detailsFile != null -> runCatching {
                    ComicMetadataParser.parseDetailsJson(detailsFile.readText(Charsets.UTF_8))
                }.getOrNull()
                else -> null
            }

            val subDirs = entries.filter { it.isDirectory }
            val archives = entries.filter { it.isFile && LocalComicRules.isArchiveFile(it.name) }
            val directImages = entries.filter {
                it.isFile && LocalComicRules.isImageFile(it.name) && !LocalComicRules.isCoverFile(it.name)
            }
            val chapters = mutableListOf<ScannedChapter>()
            var firstChapterFirstImagePath: String? = null

            if (subDirs.isNotEmpty() || archives.isNotEmpty()) {
                (subDirs + archives).sortedWith(compareBy(NaturalOrderComparator) { it.name }).forEach { item ->
                    if (item.isDirectory) {
                        val cImgs = item.listFiles()
                            ?.filter { it.isFile && LocalComicRules.isImageFile(it.name) }
                            ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
                            .orEmpty()
                        if (cImgs.isNotEmpty()) {
                            if (firstChapterFirstImagePath == null) {
                                firstChapterFirstImagePath = cImgs.first().canonicalPath
                            }
                            chapters.add(
                                ScannedChapter(
                                    externalId = item.canonicalPath,
                                    title = item.name,
                                    groupName = null,
                                    chapterNumber = LocalComicRules.extractChapterNumber(item.name),
                                    pageCount = cImgs.size,
                                    sortIndex = chapters.size,
                                    localPath = item.canonicalPath,
                                    storageType = ChapterStorageType.DIRECTORY,
                                ),
                            )
                        }
                    } else {
                        val zipEntries = runCatching {
                            ZipFile(item).use { z ->
                                z.entries().asSequence().filter { !it.isDirectory && LocalComicRules.isImageFile(it.name) }.toList()
                            }
                        }.getOrDefault(emptyList())
                        if (zipEntries.isNotEmpty()) {
                            val title = LocalComicRules.stripArchiveExtension(item.name)
                            chapters.add(
                                ScannedChapter(
                                    externalId = item.canonicalPath,
                                    title = title,
                                    groupName = null,
                                    chapterNumber = LocalComicRules.extractChapterNumber(title),
                                    pageCount = zipEntries.size,
                                    sortIndex = chapters.size,
                                    localPath = item.canonicalPath,
                                    storageType = ChapterStorageType.ZIP_ARCHIVE,
                                ),
                            )
                        }
                    }
                }
            } else if (directImages.isNotEmpty()) {
                firstChapterFirstImagePath = directImages.first().canonicalPath
                chapters.add(
                    ScannedChapter(
                        externalId = dir.canonicalPath,
                        title = "全一话",
                        groupName = null,
                        chapterNumber = 1.0,
                        pageCount = directImages.size,
                        sortIndex = 0,
                        localPath = dir.canonicalPath,
                        storageType = ChapterStorageType.DIRECTORY,
                    ),
                )
            }
            if (chapters.isNotEmpty()) {
                comics.add(
                    ScannedComic(
                        externalId = dir.canonicalPath,
                        title = metadata?.title ?: dir.name,
                        subtitle = metadata?.subtitle,
                        coverUri = coverFile?.canonicalPath ?: firstChapterFirstImagePath,
                        authors = metadata?.authors.orEmpty(),
                        tags = metadata?.tags.orEmpty(),
                        tagGroups = metadata?.tagGroups.orEmpty(),
                        description = metadata?.description,
                        status = metadata?.status ?: MediaStatus.UNKNOWN,
                        localPath = dir.canonicalPath,
                        chapters = chapters,
                    ),
                )
            }
        }
        return comics
    }

    private fun listFileSystemChapterPages(path: String, storageType: ChapterStorageType): List<LocalComicPageSource> {
        val f = File(path)
        return when (storageType) {
            ChapterStorageType.ZIP_ARCHIVE -> {
                if (!f.isFile) return emptyList()
                ZipFile(f).use { zip ->
                    zip.entries().asSequence()
                        .filter { !it.isDirectory && LocalComicRules.isImageFile(it.name) }
                        .map { it.name }
                        .sortedWith(NaturalOrderComparator)
                        .map { LocalComicPageSource.ZipEntryPage(f.canonicalPath, it) }
                        .toList()
                }
            }
            ChapterStorageType.DIRECTORY -> {
                if (!f.isDirectory) return emptyList()
                f.listFiles()
                    ?.filter { it.isFile && LocalComicRules.isImageFile(it.name) }
                    ?.sortedWith(compareBy(NaturalOrderComparator) { it.name })
                    ?.map { LocalComicPageSource.FilePage(it.canonicalPath) }
                    .orEmpty()
            }
            ChapterStorageType.REMOTE,
            ChapterStorageType.EPUB,
            ChapterStorageType.TXT -> emptyList()
        }
    }
}

actual fun platformOkioFileSystem(): FileSystem = FileSystem.SYSTEM

actual fun platformDownloadCacheDir(context: PlatformFileContext): Path =
    File(context.androidContext.filesDir, "downloads").absolutePath.toPath()
