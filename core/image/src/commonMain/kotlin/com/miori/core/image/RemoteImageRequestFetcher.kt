package com.miori.core.image

import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.request.Options
import com.miori.core.model.ContractJson
import com.miori.core.model.ImageRequest
import com.miori.core.network.ManagedNetworkClient
import kotlinx.serialization.encodeToString
import okio.Buffer
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class RemoteImageRequestKeyer : Keyer<ImageRequest> {
    override fun key(data: ImageRequest, options: Options): String {
        val transformsKey = if (data.transforms.isEmpty()) {
            ""
        } else {
            ContractJson.encodeToString(data.transforms)
        }
        return "remote:${data.method}:${data.url}#$transformsKey"
    }
}

@OptIn(ExperimentalEncodingApi::class)
fun decodeDataUriBytes(uri: String): Pair<ByteArray, String>? {
    if (!uri.startsWith("data:")) return null
    val comma = uri.indexOf(',')
    val header = if (comma > 5) uri.substring(5, comma) else ""
    val payload = if (comma >= 0) uri.substring(comma + 1) else ""
    val mime = header.substringBefore(';').ifBlank { "image/png" }
    return Base64.decode(payload) to mime
}

class RemoteImageRequestFetcher(
    private val data: ImageRequest,
    private val networkClient: ManagedNetworkClient,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val inline = decodeDataUriBytes(data.url)
        val (rawBytes, contentType, dataSource) = if (inline != null) {
            Triple(inline.first, inline.second, DataSource.MEMORY)
        } else {
            val urls = listOf(data.url) + data.fallbackUrls
            val (bytes, type) = networkClient.downloadBytesWithFallback(
                urls = urls,
                method = data.method,
                headers = data.headers,
            )
            Triple(bytes, type, DataSource.NETWORK)
        }
        val finalBytes = ImageTransformPipeline.process(rawBytes, data.transforms)
        val mimeType = if (data.transforms.any {
                it !is com.miori.core.model.ImageTransform.AesDecrypt &&
                    it !is com.miori.core.model.ImageTransform.XorDecrypt
            }
        ) {
            "image/png"
        } else {
            contentType
        }
        val buffer = Buffer().write(finalBytes)
        return SourceFetchResult(
            source = ImageSource(source = buffer, fileSystem = imageOkioFileSystem()),
            mimeType = mimeType,
            dataSource = dataSource,
        )
    }

    class Factory(
        private val networkClient: ManagedNetworkClient,
    ) : Fetcher.Factory<ImageRequest> {
        override fun create(
            data: ImageRequest,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = RemoteImageRequestFetcher(data, networkClient)
    }
}
