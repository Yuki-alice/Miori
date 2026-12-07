package com.miori.feature.comic.local

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import coil3.PlatformContext
import coil3.decode.DataSource
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.SuccessResult
import coil3.size.Size
import com.github.panpf.zoomimage.CoilZoomAsyncImage
import com.github.panpf.zoomimage.CoilZoomState
import com.github.panpf.zoomimage.rememberCoilZoomState
import com.miori.core.storage.LocalFileAccessor
import com.miori.core.storage.PlatformFileContext
import com.sun.net.httpserver.HttpServer
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withTimeout

@OptIn(ExperimentalComposeUiApi::class)
class ComicImageLoaderTest {
    @Test
    fun `desktop ZoomImage decodes a PNG through the Coil OkHttp loader`() = runBlocking(Dispatchers.Swing) {
        val png = ByteArrayOutputStream().use { output ->
            ImageIO.write(BufferedImage(32, 64, BufferedImage.TYPE_INT_ARGB), "png", output)
            output.toByteArray()
        }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/page.png") { exchange ->
            exchange.responseHeaders.add("Content-Type", "image/png")
            exchange.sendResponseHeaders(200, png.size.toLong())
            exchange.responseBody.use { it.write(png) }
        }
        server.start()
        val context = PlatformContext.INSTANCE
        val loader = createComicImageLoader(context, LocalFileAccessor(PlatformFileContext()))
        try {
            val request = ImageRequest.Builder(context)
                .data("http://127.0.0.1:${server.address.port}/page.png")
                .diskCachePolicy(CachePolicy.DISABLED)
                .size(Size.ORIGINAL)
                .build()
            val completion = CompletableDeferred<ImageResult>()
            val scene = ImageComposeScene(240, 320, coroutineContext = Dispatchers.Swing) {
                CoilZoomAsyncImage(
                    model = request,
                    contentDescription = "Test page",
                    imageLoader = loader,
                    modifier = Modifier.fillMaxSize(),
                    onSuccess = { completion.complete(it.result) },
                    onError = { completion.complete(it.result) },
                )
            }
            try {
                scene.renderUntil { completion.isCompleted }
                val result = assertIs<SuccessResult>(completion.await())
                assertEquals(DataSource.NETWORK, result.dataSource)
                assertEquals(32, result.image.width)
                assertEquals(64, result.image.height)
            } finally {
                scene.close()
            }
        } finally {
            loader.shutdown()
            server.stop(0)
        }
    }

    @Test
    fun `desktop ZoomImage loads a local page and decodes tiles when zoomed in`() = runBlocking(Dispatchers.Swing) {
        val page = Files.createTempFile("reader-page", ".png").toFile()
        val context = PlatformContext.INSTANCE
        val loader = createComicImageLoader(context, LocalFileAccessor(PlatformFileContext()))
        try {
            ImageIO.write(BufferedImage(1_600, 2_400, BufferedImage.TYPE_INT_RGB), "png", page)
            val completion = CompletableDeferred<ImageResult>()
            lateinit var zoomState: CoilZoomState
            val scene = ImageComposeScene(240, 320, coroutineContext = Dispatchers.Swing) {
                zoomState = rememberCoilZoomState()
                val normalizedPath = page.absolutePath.replace('\\', '/')
                val localUri = if (normalizedPath.startsWith("/")) "file://$normalizedPath" else "file:///$normalizedPath"
                CoilZoomAsyncImage(
                    model = localUri,
                    contentDescription = "Local test page",
                    imageLoader = loader,
                    zoomState = zoomState,
                    modifier = Modifier.fillMaxSize(),
                    onSuccess = { completion.complete(it.result) },
                    onError = { completion.complete(it.result) },
                )
            }
            try {
                scene.renderUntil { completion.isCompleted }
                assertEquals(DataSource.DISK, assertIs<SuccessResult>(completion.await()).dataSource)
                scene.renderUntil { zoomState.subsampling.ready }
                val initialScale = zoomState.zoomable.transform.scaleX
                assertTrue(zoomState.zoomable.scale(zoomState.zoomable.maxScale, animated = false))
                scene.renderUntil {
                    zoomState.zoomable.transform.scaleX > initialScale &&
                        zoomState.subsampling.foregroundTiles.any { it.sampleSize == 1 && it.tileImage != null }
                }
            } finally {
                scene.close()
            }
        } finally {
            loader.shutdown()
            Files.deleteIfExists(page.toPath())
        }
    }

    private suspend fun ImageComposeScene.renderUntil(condition: () -> Boolean) = withTimeout(10_000) {
        while (!condition()) {
            render(System.nanoTime()).close()
            delay(16)
        }
    }
}
