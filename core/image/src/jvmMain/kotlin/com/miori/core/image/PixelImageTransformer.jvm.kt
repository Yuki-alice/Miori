package com.miori.core.image

import com.miori.core.model.ImageTransform
import okio.FileSystem
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

actual object PixelImageTransformer {
    actual fun apply(encodedImage: ByteArray, transforms: List<ImageTransform>): ByteArray {
        if (transforms.isEmpty()) return encodedImage
        var current = ImageIO.read(ByteArrayInputStream(encodedImage))
            ?: error("Unable to decode image bytes for transform")

        for (transform in transforms) {
            current = when (transform) {
                is ImageTransform.VerticalTileReverse -> {
                    val ops = VerticalTilePlanner.planMoves(
                        imageWidth = current.width,
                        imageHeight = current.height,
                        slices = transform.slices,
                        remainderMode = transform.remainderMode,
                    )
                    if (ops.isEmpty()) {
                        current
                    } else {
                        blitOps(current, current.width, current.height, ops)
                    }
                }
                is ImageTransform.GridBlit -> {
                    blitOps(current, transform.targetWidth, transform.targetHeight, transform.ops)
                }
                is ImageTransform.Crop -> {
                    val x = transform.x.coerceIn(0, (current.width - 1).coerceAtLeast(0))
                    val y = transform.y.coerceIn(0, (current.height - 1).coerceAtLeast(0))
                    val w = transform.width.coerceIn(1, (current.width - x).coerceAtLeast(1))
                    val h = transform.height.coerceIn(1, (current.height - y).coerceAtLeast(1))
                    val out = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
                    val g = out.createGraphics()
                    g.drawImage(current, 0, 0, w, h, x, y, x + w, y + h, null)
                    g.dispose()
                    out
                }
                is ImageTransform.AutoCropBorders -> {
                    val pixels = IntArray(current.width * current.height)
                    current.getRGB(0, 0, current.width, current.height, pixels, 0, current.width)
                    val bounds = AutoBorderCropCalculator.detectCropBounds(
                        pixelsArgb = pixels,
                        width = current.width,
                        height = current.height,
                        tolerance = transform.tolerance,
                        minRetainRatio = transform.minRetainRatio,
                    )
                    if (bounds == null) {
                        current
                    } else {
                        val out = BufferedImage(bounds.width, bounds.height, BufferedImage.TYPE_INT_ARGB)
                        val g = out.createGraphics()
                        g.drawImage(
                            current,
                            0, 0, bounds.width, bounds.height,
                            bounds.x, bounds.y, bounds.x + bounds.width, bounds.y + bounds.height,
                            null,
                        )
                        g.dispose()
                        out
                    }
                }
                is ImageTransform.AesDecrypt, is ImageTransform.XorDecrypt -> current
            }
        }

        val baos = ByteArrayOutputStream()
        ImageIO.write(current, "png", baos)
        return baos.toByteArray()
    }

    private fun blitOps(
        src: BufferedImage,
        targetWidth: Int,
        targetHeight: Int,
        ops: List<com.miori.core.model.BlitOp>,
    ): BufferedImage {
        val dest = BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB)
        val g = dest.createGraphics()
        try {
            for (op in ops) {
                g.drawImage(
                    src,
                    op.dx, op.dy, op.dx + op.sw, op.dy + op.sh,
                    op.sx, op.sy, op.sx + op.sw, op.sy + op.sh,
                    null,
                )
            }
        } finally {
            g.dispose()
        }
        return dest
    }
}

actual fun imageOkioFileSystem(): FileSystem = FileSystem.SYSTEM
