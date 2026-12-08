package com.miori.feature.comic.local

import com.miori.core.image.ImageTransformPipeline
import com.miori.core.model.ImageRequest
import com.miori.core.network.ManagedNetworkClient
import com.miori.core.storage.LocalFileAccessor
import com.miori.core.storage.PlatformFileContext
import com.miori.feature.comic.reader.ReaderPageItem
import com.miori.feature.comic.resources.Res
import com.miori.feature.comic.resources.comic_export_unresolved_page
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import org.jetbrains.compose.resources.getString

/**
 * Resolves raw decoded/transformed image bytes for saving or sharing any comic page
 * or novel illustration across local, archive, data-URI, and remote HTTP sources.
 */
class PageBytesResolver(
    private val fileAccessor: LocalFileAccessor,
    private val networkClient: ManagedNetworkClient,
) {
    @OptIn(ExperimentalEncodingApi::class)
    suspend fun resolveBytes(item: ReaderPageItem): Pair<ByteArray, String> = when (item) {
        is ReaderPageItem.Local -> when (val src = item.source) {
            is LocalComicPageSource.FilePage -> {
                val bytes = fileAccessor.readFileBytes(src.path)
                bytes to sniffExt(bytes, src.path)
            }
            is LocalComicPageSource.ZipEntryPage -> {
                val bytes = fileAccessor.readZipEntryBytes(src.archivePath, src.entryName)
                bytes to sniffExt(bytes, src.entryName)
            }
        }
        is ReaderPageItem.RemoteDirect -> resolveRemoteRequest(item.request)
        is ReaderPageItem.RemoteLazy -> {
            val req = item.resolved ?: error(getString(Res.string.comic_export_unresolved_page))
            resolveRemoteRequest(req)
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun resolveRemoteRequest(request: ImageRequest): Pair<ByteArray, String> {
        val rawBytes = if (request.url.startsWith("data:")) {
            val comma = request.url.indexOf(',')
            val payload = if (comma >= 0) request.url.substring(comma + 1) else ""
            Base64.decode(payload)
        } else if (request.url.startsWith("epub://")) {
            val body = request.url.removePrefix("epub://")
            val idx = body.lastIndexOf('#')
            if (idx <= 0) error("Invalid epub resource URI")
            fileAccessor.readZipEntryBytes(body.substring(0, idx), body.substring(idx + 1))
        } else {
            val urls = listOf(request.url) + request.fallbackUrls
            networkClient.downloadBytesWithFallback(
                urls = urls,
                method = request.method,
                headers = request.headers,
            ).first
        }
        val transformed = ImageTransformPipeline.process(rawBytes, request.transforms)
        return transformed to sniffExt(transformed, request.url)
    }

    private fun sniffExt(bytes: ByteArray, hint: String): String {
        if (bytes.size >= 4 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        ) return "png"
        if (bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) return "jpg"
        if (bytes.size >= 12 && bytes[0] == 'R'.code.toByte() && bytes[8] == 'W'.code.toByte()) return "webp"
        return hint.substringBefore('?').substringAfterLast('.', "png")
            .lowercase().takeIf { it in setOf("png", "jpg", "jpeg", "webp", "gif") } ?: "png"
    }
}

expect class PageImageExporter(context: PlatformFileContext) {
    suspend fun saveImage(bytes: ByteArray, fileName: String, mimeType: String): String
    suspend fun shareImage(bytes: ByteArray, fileName: String, mimeType: String): Boolean
}
