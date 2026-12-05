package com.miori.core.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@Serializable
enum class TileRemainderMode {
    @SerialName("bottom_to_first") BOTTOM_TO_FIRST,
    @SerialName("top_to_last") TOP_TO_LAST,
}

@Serializable
data class BlitOp(
    val sx: Int,
    val sy: Int,
    val sw: Int,
    val sh: Int,
    val dx: Int,
    val dy: Int,
)

@Serializable
enum class AesMode {
    @SerialName("ECB") ECB,
    @SerialName("CBC") CBC,
}

@Serializable
enum class AesPadding {
    @SerialName("PKCS7") PKCS7,
    @SerialName("NoPadding") NO_PADDING,
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface ImageTransform {
    @Serializable
    @SerialName("vertical_tile_reverse")
    data class VerticalTileReverse(
        val slices: Int,
        val remainderMode: TileRemainderMode = TileRemainderMode.BOTTOM_TO_FIRST,
    ) : ImageTransform

    @Serializable
    @SerialName("grid_blit")
    data class GridBlit(
        val targetWidth: Int,
        val targetHeight: Int,
        val ops: List<BlitOp>,
    ) : ImageTransform

    @Serializable
    @SerialName("crop")
    data class Crop(
        val x: Int,
        val y: Int,
        val width: Int,
        val height: Int,
    ) : ImageTransform

    @Serializable
    @SerialName("aes_decrypt")
    data class AesDecrypt(
        val mode: AesMode,
        val padding: AesPadding,
        val keyHex: String,
        val ivHex: String? = null,
    ) : ImageTransform

    @Serializable
    @SerialName("xor_decrypt")
    data class XorDecrypt(
        val keyHex: String,
    ) : ImageTransform

    @Serializable
    @SerialName("auto_crop_borders")
    data class AutoCropBorders(
        val tolerance: Int = 18,
        val minRetainRatio: Double = 0.55,
    ) : ImageTransform
}

@Serializable
data class ImageRequest(
    val url: String,
    val method: String = "GET",
    val headers: Map<String, String> = emptyMap(),
    val fallbackUrls: List<String> = emptyList(),
    val transforms: List<ImageTransform> = emptyList(),
)

@Serializable
data class ComicPage(
    val index: Int,
    val image: ImageRequest? = null,
    val pageRef: String? = null,
    val meta: Map<String, String> = emptyMap(),
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface NovelBlock {
    @Serializable
    @SerialName("heading")
    data class Heading(val level: Int, val text: String) : NovelBlock

    @Serializable
    @SerialName("paragraph")
    data class Paragraph(val text: String) : NovelBlock

    @Serializable
    @SerialName("image")
    data class Image(val image: ImageRequest, val caption: String? = null) : NovelBlock

    @Serializable
    @SerialName("divider")
    data object Divider : NovelBlock
}

@Serializable
enum class NovelContentFormat {
    @SerialName("blocks") BLOCKS,
    @SerialName("html") HTML,
    @SerialName("plain_text") PLAIN_TEXT,
}

@Serializable
data class NovelContent(
    val format: NovelContentFormat,
    val blocks: List<NovelBlock>? = null,
    val html: String? = null,
    val text: String? = null,
    val notes: String? = null,
)
