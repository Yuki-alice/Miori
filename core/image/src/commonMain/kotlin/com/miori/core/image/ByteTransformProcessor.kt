package com.miori.core.image

import com.miori.core.model.AesMode
import com.miori.core.model.AesPadding
import com.miori.core.model.ImageTransform
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.DelicateCryptographyApi
import dev.whyoleg.cryptography.algorithms.AES

@OptIn(ExperimentalStdlibApi::class, DelicateCryptographyApi::class)
object ByteTransformProcessor {

    private val provider: CryptographyProvider get() = CryptographyProvider.Default

    fun applyByteTransform(bytes: ByteArray, transform: ImageTransform): ByteArray = when (transform) {
        is ImageTransform.AesDecrypt -> decryptAes(bytes, transform)
        is ImageTransform.XorDecrypt -> decryptXor(bytes, transform.keyHex)
        else -> bytes
    }

    private fun decryptAes(bytes: ByteArray, spec: ImageTransform.AesDecrypt): ByteArray {
        val keyBytes = spec.keyHex.hexToByteArray()
        val usePadding = spec.padding == AesPadding.PKCS7
        return when (spec.mode) {
            AesMode.ECB -> {
                val aes = provider.get(AES.ECB)
                val key = aes.keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, keyBytes)
                key.cipher(padding = usePadding).decryptBlocking(bytes)
            }
            AesMode.CBC -> {
                val ivHex = requireNotNull(spec.ivHex) { "AES-CBC ImageTransform requires ivHex" }
                val ivBytes = ivHex.hexToByteArray()
                val aes = provider.get(AES.CBC)
                val key = aes.keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, keyBytes)
                key.cipher(padding = usePadding).decryptWithIvBlocking(ivBytes, bytes)
            }
        }
    }

    private fun decryptXor(bytes: ByteArray, keyHex: String): ByteArray {
        val key = keyHex.hexToByteArray()
        if (key.isEmpty()) return bytes
        val out = ByteArray(bytes.size)
        for (i in bytes.indices) {
            out[i] = (bytes[i].toInt() xor key[i % key.size].toInt()).toByte()
        }
        return out
    }
}
