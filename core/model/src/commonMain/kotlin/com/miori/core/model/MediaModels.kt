package com.miori.core.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator

@Serializable
enum class MediaStatus {
    @SerialName("unknown") UNKNOWN,
    @SerialName("ongoing") ONGOING,
    @SerialName("completed") COMPLETED,
    @SerialName("hiatus") HIATUS,
    @SerialName("cancelled") CANCELLED,
}

@Serializable
data class PageRequest(
    val page: Int = 1,
    val cursor: String? = null,
)

@Serializable
data class PagedResult<T>(
    val items: List<T>,
    val hasNext: Boolean = false,
    val nextCursor: String? = null,
    val totalPages: Int? = null,
)

@Serializable
data class MediaItem(
    val id: String,
    val mediaType: MediaType,
    val title: String,
    val subtitle: String? = null,
    val cover: ImageRequest? = null,
    val authors: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val status: MediaStatus = MediaStatus.UNKNOWN,
    val latestChapter: String? = null,
    val badge: String? = null,
    val rating: Double? = null,
)

@Serializable
data class MediaDetail(
    val id: String,
    val mediaType: MediaType,
    val title: String,
    val subtitle: String? = null,
    val cover: ImageRequest? = null,
    val authors: List<String> = emptyList(),
    val artists: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val tagGroups: Map<String, List<String>> = emptyMap(),
    val status: MediaStatus = MediaStatus.UNKNOWN,
    val latestChapter: String? = null,
    val badge: String? = null,
    val rating: Double? = null,
    val url: String? = null,
    val description: String? = null,
    val updatedAt: Long? = null,
    val publishedAt: Long? = null,
    val chapters: List<Chapter> = emptyList(),
    val recommendations: List<MediaItem> = emptyList(),
    val thumbnails: List<ImageRequest> = emptyList(),
    val extra: Map<String, String> = emptyMap(),
)

@Serializable
data class Chapter(
    val id: String,
    val title: String,
    val group: String? = null,
    val number: Double? = null,
    val publishedAt: Long? = null,
    val scanlator: String? = null,
    val pageCount: Int? = null,
    val locked: Boolean = false,
    val extra: Map<String, String> = emptyMap(),
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface CommentSegment {
    @Serializable
    @SerialName("text")
    data class Text(val text: String) : CommentSegment

    @Serializable
    @SerialName("link")
    data class Link(val text: String, val url: String) : CommentSegment

    @Serializable
    @SerialName("spoiler")
    data class Spoiler(val text: String) : CommentSegment

    @Serializable
    @SerialName("image")
    data class Image(val image: ImageRequest) : CommentSegment
}

@Serializable
data class Comment(
    val id: String,
    val author: String,
    val avatar: ImageRequest? = null,
    val content: String,
    val segments: List<CommentSegment>? = null,
    val createdAt: Long? = null,
    val likeCount: Int? = null,
    val isLiked: Boolean? = null,
    val replyCount: Int? = null,
    val score: Int? = null,
)

@Serializable
data class PostCommentRequest(
    val mediaId: String,
    val mediaType: MediaType,
    val chapterId: String? = null,
    val parentId: String? = null,
    val content: String,
)
