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

class RemoteImageRequestFetcher(
    private val data: ImageRequest,
    private val networkClient: ManagedNetworkClient,
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val urls = listOf(data.url) + data.fallbackUrls
        val (rawBytes, contentType) = networkClient.downloadBytesWithFallback(
            urls = urls,
            method = data.method,
            headers = data.headers,
        )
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
            dataSource = DataSource.NETWORK,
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
