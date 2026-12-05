package com.miori.core.image

import com.miori.core.model.ImageTransform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Executes declarative [ImageTransform] pipelines cleanly in native memory:
 * pre-decode byte decryption runs first, followed by pixel-level transforms.
 */
object ImageTransformPipeline {

    suspend fun process(
        rawBytes: ByteArray,
        transforms: List<ImageTransform>,
    ): ByteArray {
        if (transforms.isEmpty()) return rawBytes
        return withContext(Dispatchers.Default) {
            var currentBytes = rawBytes
            val pixelBatch = mutableListOf<ImageTransform>()

            for (transform in transforms) {
                when (transform) {
                    is ImageTransform.AesDecrypt, is ImageTransform.XorDecrypt -> {
                        if (pixelBatch.isNotEmpty()) {
                            currentBytes = PixelImageTransformer.apply(currentBytes, pixelBatch)
                            pixelBatch.clear()
                        }
                        currentBytes = ByteTransformProcessor.applyByteTransform(currentBytes, transform)
                    }
                    else -> pixelBatch.add(transform)
                }
            }

            if (pixelBatch.isNotEmpty()) {
                currentBytes = PixelImageTransformer.apply(currentBytes, pixelBatch)
            }
            currentBytes
        }
    }
}
