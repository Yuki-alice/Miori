package com.miori.core.image

import com.miori.core.model.AesMode
import com.miori.core.model.AesPadding
import com.miori.core.model.BlitOp
import com.miori.core.model.ImageTransform
import com.miori.core.model.TileRemainderMode
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.DelicateCryptographyApi
import dev.whyoleg.cryptography.algorithms.AES
import kotlinx.coroutines.test.runTest
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ImageTransformPipelineTest {

    private fun createTestStripePng(width: Int, height: Int): BufferedImage {
        val img = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until height) {
            val rgb = Color(
                (y * 17) % 255,
                (y * 31 + 40) % 255,
                (255 - y * 2).coerceIn(0, 255),
            ).rgb
            for (x in 0 until width) {
                img.setRGB(x, y, rgb)
            }
        }
        return img
    }

    private fun toPngBytes(img: BufferedImage): ByteArray {
        val baos = ByteArrayOutputStream()
        ImageIO.write(img, "png", baos)
        return baos.toByteArray()
    }

    /** Forward-scrambles an image using JMComic's exact reverse slicing so VerticalTileReverse restores it. */
    private fun scrambleJmStyle(original: BufferedImage, slices: Int): ByteArray {
        val h = original.height
        val w = original.width
        val baseH = h / slices
        val rem = h % slices
        val scrambled = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g = scrambled.createGraphics()
        for (i in 0 until slices) {
            val stripH = if (i == 0) baseH + rem else baseH
            val srcY = if (i == 0) 0 else baseH * i + rem
            val dstY = h - baseH * (i + 1) - rem
            g.drawImage(original, 0, dstY, w, dstY + stripH, 0, srcY, w, srcY + stripH, null)
        }
        g.dispose()
        return toPngBytes(scrambled)
    }

    @OptIn(ExperimentalStdlibApi::class, DelicateCryptographyApi::class)
    @Test
    fun `vertical tile reverse chained after AES decryption restores pixels accurately`() = runTest {
        val width = 20
        val height = 103 // Non-divisible by 10 -> remainder = 3
        val original = createTestStripePng(width, height)
        val scrambledBytes = scrambleJmStyle(original, slices = 10)

        val keyHex = "00112233445566778899aabbccddeeff"
        val key = CryptographyProvider.Default.get(AES.ECB)
            .keyDecoder()
            .decodeFromByteArrayBlocking(AES.Key.Format.RAW, keyHex.hexToByteArray())
        val encryptedBytes = key.cipher(padding = true).encryptBlocking(scrambledBytes)

        val restoredBytes = ImageTransformPipeline.process(
            rawBytes = encryptedBytes,
            transforms = listOf(
                ImageTransform.AesDecrypt(
                    mode = AesMode.ECB,
                    padding = AesPadding.PKCS7,
                    keyHex = keyHex,
                ),
                ImageTransform.VerticalTileReverse(
                    slices = 10,
                    remainderMode = TileRemainderMode.BOTTOM_TO_FIRST,
                ),
            ),
        )

        val restored = ImageIO.read(ByteArrayInputStream(restoredBytes))
        assertNotNull(restored)
        assertEquals(width, restored.width)
        assertEquals(height, restored.height)

        for (y in 0 until height) {
            for (x in 0 until width) {
                assertEquals(original.getRGB(x, y), restored.getRGB(x, y), "Pixel mismatch at ($x, $y)")
            }
        }
    }

    @Test
    fun `crop and grid blit and xor decrypt transform images cleanly`() = runTest {
        val original = createTestStripePng(40, 40)
        val png = toPngBytes(original)

        val croppedBytes = ImageTransformPipeline.process(
            rawBytes = png,
            transforms = listOf(ImageTransform.Crop(x = 5, y = 10, width = 12, height = 15)),
        )
        val cropped = ImageIO.read(ByteArrayInputStream(croppedBytes))
        assertEquals(12, cropped.width)
        assertEquals(15, cropped.height)
        assertEquals(original.getRGB(5, 10), cropped.getRGB(0, 0))

        val xorKey = byteArrayOf(0x5A, 0x3C)
        val xored = ByteArray(png.size) { i -> (png[i].toInt() xor xorKey[i % xorKey.size].toInt()).toByte() }
        val blittedBytes = ImageTransformPipeline.process(
            rawBytes = xored,
            transforms = listOf(
                ImageTransform.XorDecrypt("5a3c"),
                ImageTransform.GridBlit(
                    targetWidth = 20,
                    targetHeight = 20,
                    ops = listOf(BlitOp(sx = 10, sy = 20, sw = 20, sh = 20, dx = 0, dy = 0)),
                ),
            ),
        )
        val blitted = ImageIO.read(ByteArrayInputStream(blittedBytes))
        assertEquals(20, blitted.width)
        assertEquals(20, blitted.height)
        assertEquals(original.getRGB(10, 20), blitted.getRGB(0, 0))
    }
}
