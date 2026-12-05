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
import com.miori.core.image.RemoteImageRequestFetcher
import com.miori.core.image.RemoteImageRequestKeyer
import com.miori.core.network.ManagedNetworkClient
import okio.Buffer

/**
 * Builds the unified Coil 3 [ImageLoader] supporting local files, SAF `content://` URIs,
 * CBZ/ZIP archives, and remote `ImageRequest`s with native `ImageTransform` pipelines.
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
            add(FilePageMapper())
            add(FilePageKeyer())
            add(ZipEntryPageKeyer())
            add(ZipEntryPageFetcher.Factory(fileAccessor, fileSystem))
            if (networkClient != null) {
                add(RemoteImageRequestKeyer())
                add(RemoteImageRequestFetcher.Factory(networkClient))
            }
        }
        .build()
}

private class FilePageMapper : Mapper<LocalComicPageSource.FilePage, String> {
    override fun map(data: LocalComicPageSource.FilePage, options: Options): String {
        val path = data.path
        return when {
            path.startsWith("content://") || path.startsWith("file://") -> path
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
