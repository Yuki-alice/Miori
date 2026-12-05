package com.miori.core.image

import kotlin.math.abs

data class CropBounds(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)

/**
 * Computes conservative uniform outer border crop rectangles (e.g. scanner white or black margins)
 * from an ARGB pixel array, guarding against over-cropping sparse or solid panels.
 */
object AutoBorderCropCalculator {

    fun detectCropBounds(
        pixelsArgb: IntArray,
        width: Int,
        height: Int,
        tolerance: Int = 18,
        minRetainRatio: Double = 0.55,
    ): CropBounds? {
        if (width < 24 || height < 24 || pixelsArgb.size < width * height) return null

        val bgArgb = detectCornerBackground(pixelsArgb, width, height, tolerance) ?: return null
        val step = (minOf(width, height) / 180).coerceAtLeast(1)

        var top = 0
        while (top < height - 16 && isUniformRow(pixelsArgb, width, top, bgArgb, tolerance, step)) {
            top++
        }

        var bottom = height - 1
        while (bottom > top + 16 && isUniformRow(pixelsArgb, width, bottom, bgArgb, tolerance, step)) {
            bottom--
        }

        var left = 0
        while (left < width - 16 && isUniformColumn(pixelsArgb, width, left, top, bottom, bgArgb, tolerance, step)) {
            left++
        }

        var right = width - 1
        while (right > left + 16 && isUniformColumn(pixelsArgb, width, right, top, bottom, bgArgb, tolerance, step)) {
            right--
        }

        val newWidth = right - left + 1
        val newHeight = bottom - top + 1
        val trimmedHorizontal = left + (width - 1 - right)
        val trimmedVertical = top + (height - 1 - bottom)
        if (trimmedHorizontal < 4 && trimmedVertical < 4) return null
        if (newWidth < 16 || newHeight < 16) return null

        val retainedRatio = (newWidth.toLong() * newHeight.toLong()).toDouble() / (width.toLong() * height.toLong()).toDouble()
        if (retainedRatio < minRetainRatio) return null

        return CropBounds(x = left, y = top, width = newWidth, height = newHeight)
    }

    private fun detectCornerBackground(
        pixels: IntArray,
        width: Int,
        height: Int,
        tolerance: Int,
    ): Int? {
        val c1 = pixels[0]
        val c2 = pixels[width - 1]
        val c3 = pixels[(height - 1) * width]
        val c4 = pixels[(height - 1) * width + (width - 1)]
        val corners = intArrayOf(c1, c2, c3, c4)
        for (anchor in corners) {
            val matches = corners.count { colorWithinTolerance(it, anchor, tolerance) }
            if (matches >= 3) return anchor
        }
        return null
    }

    private fun isUniformRow(
        pixels: IntArray,
        width: Int,
        y: Int,
        bgArgb: Int,
        tolerance: Int,
        step: Int,
    ): Boolean {
        val rowOffset = y * width
        var mismatches = 0
        var samples = 0
        var x = 0
        while (x < width) {
            samples++
            if (!colorWithinTolerance(pixels[rowOffset + x], bgArgb, tolerance)) {
                mismatches++
            }
            x += step
        }
        return mismatches * 100 <= samples // <= 1% outlier tolerance for slight JPEG grain
    }

    private fun isUniformColumn(
        pixels: IntArray,
        width: Int,
        x: Int,
        top: Int,
        bottom: Int,
        bgArgb: Int,
        tolerance: Int,
        step: Int,
    ): Boolean {
        var mismatches = 0
        var samples = 0
        var y = top
        while (y <= bottom) {
            samples++
            if (!colorWithinTolerance(pixels[y * width + x], bgArgb, tolerance)) {
                mismatches++
            }
            y += step
        }
        return mismatches * 100 <= samples
    }

    private fun colorWithinTolerance(a: Int, b: Int, tolerance: Int): Boolean {
        val dr = abs(((a ushr 16) and 0xFF) - ((b ushr 16) and 0xFF))
        val dg = abs(((a ushr 8) and 0xFF) - ((b ushr 8) and 0xFF))
        val db = abs((a and 0xFF) - (b and 0xFF))
        return dr <= tolerance && dg <= tolerance && db <= tolerance
    }
}
