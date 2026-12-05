package com.miori.plugin.engine.bridge

import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.DelicateCryptographyApi
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.algorithms.HMAC
import dev.whyoleg.cryptography.algorithms.MD5
import dev.whyoleg.cryptography.algorithms.SHA1
import dev.whyoleg.cryptography.algorithms.SHA256
import dev.whyoleg.cryptography.algorithms.SHA512
import dev.whyoleg.cryptography.random.CryptographyRandom
import kotlinx.serialization.Serializable
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@Serializable
data class AesBridgeRequest(
    val mode: String,
    val padding: String = "PKCS7",
    val data: String,
    val dataEncoding: String = "utf8",
    val key: String,
    val keyEncoding: String = "utf8",
    val iv: String? = null,
    val ivEncoding: String = "utf8",
    val outputEncoding: String = "base64",
)

@OptIn(ExperimentalEncodingApi::class, ExperimentalStdlibApi::class, DelicateCryptographyApi::class)
object HostCryptoBridge {

    private val provider: CryptographyProvider get() = CryptographyProvider.Default

    fun md5Hex(input: String): String =
        provider.get(MD5).hasher().hashBlocking(input.encodeToByteArray()).toHexString()

    fun sha256Hex(input: String): String =
        provider.get(SHA256).hasher().hashBlocking(input.encodeToByteArray()).toHexString()

    fun sha256Base64Url(input: String): String {
        val digest = provider.get(SHA256).hasher().hashBlocking(input.encodeToByteArray())
        return Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(digest)
    }

    fun hmacHex(algorithm: String, key: String, data: String): String {
        val digest = when (algorithm.uppercase()) {
            "SHA1" -> SHA1
            "SHA256" -> SHA256
            "SHA512" -> SHA512
            else -> error("Unsupported HMAC algorithm: $algorithm")
        }
        val hmac = provider.get(HMAC)
        val decodedKey = hmac.keyDecoder(digest)
            .decodeFromByteArrayBlocking(HMAC.Key.Format.RAW, key.encodeToByteArray())
        return decodedKey.signatureGenerator()
            .generateSignatureBlocking(data.encodeToByteArray())
            .toHexString()
    }

    fun aesEncrypt(req: AesBridgeRequest): String {
        val plainBytes = decodeBytes(req.data, req.dataEncoding)
        val keyBytes = decodeBytes(req.key, req.keyEncoding)
        val usePadding = !req.padding.equals("NoPadding", ignoreCase = true)

        val cipherBytes = when (req.mode.uppercase()) {
            "ECB" -> {
                val aes = provider.get(AES.ECB)
                val key = aes.keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, keyBytes)
                key.cipher(padding = usePadding).encryptBlocking(plainBytes)
            }
            "CBC" -> {
                val ivBytes = decodeBytes(requireNotNull(req.iv) { "CBC mode requires iv" }, req.ivEncoding)
                val aes = provider.get(AES.CBC)
                val key = aes.keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, keyBytes)
                key.cipher(padding = usePadding).encryptWithIvBlocking(ivBytes, plainBytes)
            }
            else -> error("Unsupported AES mode: ${req.mode}")
        }
        return encodeBytes(cipherBytes, req.outputEncoding)
    }

    fun aesDecrypt(req: AesBridgeRequest): String {
        val cipherBytes = decodeBytes(req.data, req.dataEncoding)
        val keyBytes = decodeBytes(req.key, req.keyEncoding)
        val usePadding = !req.padding.equals("NoPadding", ignoreCase = true)

        val plainBytes = when (req.mode.uppercase()) {
            "ECB" -> {
                val aes = provider.get(AES.ECB)
                val key = aes.keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, keyBytes)
                key.cipher(padding = usePadding).decryptBlocking(cipherBytes)
            }
            "CBC" -> {
                val ivBytes = decodeBytes(requireNotNull(req.iv) { "CBC mode requires iv" }, req.ivEncoding)
                val aes = provider.get(AES.CBC)
                val key = aes.keyDecoder().decodeFromByteArrayBlocking(AES.Key.Format.RAW, keyBytes)
                key.cipher(padding = usePadding).decryptWithIvBlocking(ivBytes, cipherBytes)
            }
            else -> error("Unsupported AES mode: ${req.mode}")
        }
        return encodeBytes(plainBytes, req.outputEncoding)
    }

    fun base64Encode(input: String): String = Base64.encode(input.encodeToByteArray())

    fun base64Decode(input: String): String = Base64.decode(input).decodeToString()

    fun randomBytesHex(length: Int): String = CryptographyRandom.nextBytes(length).toHexString()

    private fun decodeBytes(input: String, encoding: String): ByteArray = when (encoding.lowercase()) {
        "hex" -> input.hexToByteArray()
        "base64" -> Base64.decode(input)
        "utf8", "utf-8" -> input.encodeToByteArray()
        else -> error("Unsupported input encoding: $encoding")
    }

    private fun encodeBytes(bytes: ByteArray, encoding: String): String = when (encoding.lowercase()) {
        "hex" -> bytes.toHexString()
        "base64" -> Base64.encode(bytes)
        "utf8", "utf-8" -> bytes.decodeToString()
        else -> error("Unsupported output encoding: $encoding")
    }
}
