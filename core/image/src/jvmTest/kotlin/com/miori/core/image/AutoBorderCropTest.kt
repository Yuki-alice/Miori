package com.miori.core.image

import com.miori.core.model.ImageTransform
import kotlinx.coroutines.test.runTest
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class AutoBorderCropTest {

    @Test
    fun `auto crop removes uniform white scanner margins while keeping content intact`() = runTest {
        val img = BufferedImage(200, 260, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.color = Color.WHITE
        g.fillRect(0, 0, 200, 260)
        g.color = Color(30, 120, 210)
        g.fillRect(20, 30, 160, 200)
        g.dispose()

        val rawBytes = ByteArrayOutputStream().use { baos ->
            ImageIO.write(img, "png", baos)
            baos.toByteArray()
        }

        val outBytes = ImageTransformPipeline.process(
            rawBytes = rawBytes,
            transforms = listOf(ImageTransform.AutoCropBorders()),
        )
        val decoded = assertNotNull(ImageIO.read(ByteArrayInputStream(outBytes)))
        assertEquals(160, decoded.width)
        assertEquals(200, decoded.height)
    }

    @Test
    fun `auto crop leaves completely solid blank page untouched`() = runTest {
        val img = BufferedImage(120, 160, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.color = Color.BLACK
        g.fillRect(0, 0, 120, 160)
        g.dispose()

        val rawBytes = ByteArrayOutputStream().use { baos ->
            ImageIO.write(img, "png", baos)
            baos.toByteArray()
        }

        val outBytes = ImageTransformPipeline.process(
            rawBytes = rawBytes,
            transforms = listOf(ImageTransform.AutoCropBorders()),
        )
        val decoded = assertNotNull(ImageIO.read(ByteArrayInputStream(outBytes)))
        assertEquals(120, decoded.width)
        assertEquals(160, decoded.height)
    }
}
