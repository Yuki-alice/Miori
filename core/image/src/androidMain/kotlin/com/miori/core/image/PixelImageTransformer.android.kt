package com.miori.core.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import com.miori.core.model.ImageTransform
import okio.FileSystem
import java.io.ByteArrayOutputStream

actual object PixelImageTransformer {
    actual fun apply(encodedImage: ByteArray, transforms: List<ImageTransform>): ByteArray {
        if (transforms.isEmpty()) return encodedImage
        var current = BitmapFactory.decodeByteArray(encodedImage, 0, encodedImage.size)
            ?: error("Unable to decode Android Bitmap for transform")

        for (transform in transforms) {
            val next = when (transform) {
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
                    Bitmap.createBitmap(current, x, y, w, h)
                }
                is ImageTransform.AutoCropBorders -> {
                    val pixels = IntArray(current.width * current.height)
                    current.getPixels(pixels, 0, current.width, 0, 0, current.width, current.height)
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
                        Bitmap.createBitmap(current, bounds.x, bounds.y, bounds.width, bounds.height)
                    }
                }
                is ImageTransform.AesDecrypt, is ImageTransform.XorDecrypt -> current
            }
            if (next !== current) {
                current.recycle()
                current = next
            }
        }

        return ByteArrayOutputStream().use { baos ->
            current.compress(Bitmap.CompressFormat.PNG, 100, baos)
            current.recycle()
            baos.toByteArray()
        }
    }

    private fun blitOps(
        src: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        ops: List<com.miori.core.model.BlitOp>,
    ): Bitmap {
        val dest = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(dest)
        val srcRect = Rect()
        val dstRect = Rect()
        for (op in ops) {
            srcRect.set(op.sx, op.sy, op.sx + op.sw, op.sy + op.sh)
            dstRect.set(op.dx, op.dy, op.dx + op.sw, op.dy + op.sh)
            canvas.drawBitmap(src, srcRect, dstRect, null)
        }
        return dest
    }
}

actual fun imageOkioFileSystem(): FileSystem = FileSystem.SYSTEM
