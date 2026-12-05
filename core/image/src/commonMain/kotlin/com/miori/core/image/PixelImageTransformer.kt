package com.miori.core.image

import com.miori.core.model.BlitOp
import com.miori.core.model.ImageTransform
import com.miori.core.model.TileRemainderMode
import okio.FileSystem

object VerticalTilePlanner {

    fun planMoves(
        imageWidth: Int,
        imageHeight: Int,
        slices: Int,
        remainderMode: TileRemainderMode,
    ): List<BlitOp> {
        if (imageWidth <= 0 || imageHeight <= 0 || slices <= 1) return emptyList()
        val baseHeight = imageHeight / slices
        val remainder = imageHeight % slices
        if (baseHeight <= 0) return emptyList()

        return when (remainderMode) {
            TileRemainderMode.BOTTOM_TO_FIRST -> {
                (0 until slices).map { index ->
                    val h = if (index == 0) baseHeight + remainder else baseHeight
                    val sy = imageHeight - baseHeight * (index + 1) - remainder
                    val dy = if (index == 0) 0 else baseHeight * index + remainder
                    BlitOp(sx = 0, sy = sy, sw = imageWidth, sh = h, dx = 0, dy = dy)
                }
            }
            TileRemainderMode.TOP_TO_LAST -> {
                (0 until slices).map { index ->
                    val isLast = index == slices - 1
                    val h = if (isLast) baseHeight + remainder else baseHeight
                    val sy = if (isLast) 0 else imageHeight - baseHeight * (index + 1)
                    val dy = baseHeight * index
                    BlitOp(sx = 0, sy = sy, sw = imageWidth, sh = h, dx = 0, dy = dy)
                }
            }
        }
    }
}

expect object PixelImageTransformer {
    fun apply(encodedImage: ByteArray, transforms: List<ImageTransform>): ByteArray
}

expect fun imageOkioFileSystem(): FileSystem
