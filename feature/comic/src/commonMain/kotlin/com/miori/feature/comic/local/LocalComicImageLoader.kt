package com.miori.feature.comic.local

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.map.Mapper
import coil3.request.Options
import coil3.request.crossfade
import com.miori.core.image.ImageTransformPipeline
import com.miori.core.image.RemoteImageRequestFetcher
import com.miori.core.image.RemoteImageRequestKeyer
import com.miori.core.model.ImageRequest
import com.miori.core.model.ImageTransform
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.storage.LocalFileAccessor
import com.miori.core.storage.platformOkioFileSystem
import okio.Buffer

data class CroppedLocalPageModel(
    val source: LocalComicPageSource,
    val tolerance: Int = 18,
    val minRetainRatio: Double = 0.55,
)

/**
 * Builds the unified Coil 3 [ImageLoader] supporting local files, SAF `content://` URIs,
 * CBZ/ZIP archives, EPUB embedded resources (`epub://archive#entry`), auto-cropped local pages,
 * and remote [ImageRequest]s with native [ImageTransform] pipelines.
 */
fun createComicImageLoader(
    platformContext: PlatformContext,
    fileAccessor: LocalFileAccessor,
    networkClient: ManagedNetworkClient? = null,
): ImageLoader {
    val fileSystem = platformOkioFileSystem()
    return ImageLoader.Builder(platformContext)
        .crossfade(true)
        .components {
            add(EpubRequestMapper())
            add(EpubStringMapper())
            add(FilePageMapper())
            add(FilePageKeyer())
            add(ZipEntryPageKeyer())
            add(ZipEntryPageFetcher.Factory(fileAccessor, fileSystem))
            add(CroppedLocalPageKeyer())
            add(CroppedLocalPageFetcher.Factory(fileAccessor, fileSystem))
            if (networkClient != null) {
                add(RemoteImageRequestKeyer())
                add(RemoteImageRequestFetcher.Factory(networkClient))
            }
        }
        .build()
}

private fun parseEpubUri(raw: String): LocalComicPageSource.ZipEntryPage? {
    if (!raw.startsWith("epub://")) return null
    val body = raw.removePrefix("epub://")
    val idx = body.lastIndexOf('#')
    if (idx <= 0 || idx >= body.lastIndex) return null
    return LocalComicPageSource.ZipEntryPage(
        archivePath = body.substring(0, idx),
        entryName = body.substring(idx + 1),
    )
}

private class EpubRequestMapper : Mapper<ImageRequest, LocalComicPageSource.ZipEntryPage> {
    override fun map(data: ImageRequest, options: Options): LocalComicPageSource.ZipEntryPage? =
        parseEpubUri(data.url)
}

private class EpubStringMapper : Mapper<String, LocalComicPageSource.ZipEntryPage> {
    override fun map(data: String, options: Options): LocalComicPageSource.ZipEntryPage? =
        parseEpubUri(data)
}

private class FilePageMapper : Mapper<LocalComicPageSource.FilePage, String> {
    override fun map(data: LocalComicPageSource.FilePage, options: Options): String {
        val path = data.path
        return when {
            path.startsWith("content://") || path.startsWith("file://") || path.startsWith("epub://") -> path
            else -> {
                val normalized = path.replace('\\', '/')
                if (normalized.startsWith("/")) "file://$normalized" else "file:///$normalized"
            }
        }
    }
}

private class FilePageKeyer : Keyer<LocalComicPageSource.FilePage> {
    override fun key(data: LocalComicPageSource.FilePage, options: Options): String = "file:${data.path}"
}

private class ZipEntryPageKeyer : Keyer<LocalComicPageSource.ZipEntryPage> {
    override fun key(data: LocalComicPageSource.ZipEntryPage, options: Options): String =
        "zip:${data.archivePath}#${data.entryName}"
}

private class ZipEntryPageFetcher(
    private val data: LocalComicPageSource.ZipEntryPage,
    private val fileAccessor: LocalFileAccessor,
    private val fileSystem: okio.FileSystem,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val bytes = fileAccessor.readZipEntryBytes(data.archivePath, data.entryName)
        val buffer = Buffer().write(bytes)
        return SourceFetchResult(
            source = ImageSource(source = buffer, fileSystem = fileSystem),
            mimeType = LocalComicRules.mimeTypeForName(data.entryName),
            dataSource = DataSource.DISK,
        )
    }

    class Factory(
        private val fileAccessor: LocalFileAccessor,
        private val fileSystem: okio.FileSystem,
    ) : Fetcher.Factory<LocalComicPageSource.ZipEntryPage> {
        override fun create(
            data: LocalComicPageSource.ZipEntryPage,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = ZipEntryPageFetcher(data, fileAccessor, fileSystem)
    }
}

private class CroppedLocalPageKeyer : Keyer<CroppedLocalPageModel> {
    override fun key(data: CroppedLocalPageModel, options: Options): String = when (val src = data.source) {
        is LocalComicPageSource.FilePage -> "cropped:file:${src.path}#${data.tolerance}"
        is LocalComicPageSource.ZipEntryPage -> "cropped:zip:${src.archivePath}#${src.entryName}#${data.tolerance}"
    }
}

private class CroppedLocalPageFetcher(
    private val data: CroppedLocalPageModel,
    private val fileAccessor: LocalFileAccessor,
    private val fileSystem: okio.FileSystem,
) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val raw = when (val src = data.source) {
            is LocalComicPageSource.FilePage -> fileAccessor.readFileBytes(src.path)
            is LocalComicPageSource.ZipEntryPage -> fileAccessor.readZipEntryBytes(src.archivePath, src.entryName)
        }
        val cropped = ImageTransformPipeline.process(
            rawBytes = raw,
            transforms = listOf(
                ImageTransform.AutoCropBorders(
                    tolerance = data.tolerance,
                    minRetainRatio = data.minRetainRatio,
                ),
            ),
        )
        return SourceFetchResult(
            source = ImageSource(source = Buffer().write(cropped), fileSystem = fileSystem),
            mimeType = "image/png",
            dataSource = DataSource.DISK,
        )
    }

    class Factory(
        private val fileAccessor: LocalFileAccessor,
        private val fileSystem: okio.FileSystem,
    ) : Fetcher.Factory<CroppedLocalPageModel> {
        override fun create(
            data: CroppedLocalPageModel,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = CroppedLocalPageFetcher(data, fileAccessor, fileSystem)
    }
}
