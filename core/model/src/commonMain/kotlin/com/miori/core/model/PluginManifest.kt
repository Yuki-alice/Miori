package com.miori.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class MediaType {
    @SerialName("comic") COMIC,
    @SerialName("novel") NOVEL,
}

@Serializable
enum class PluginCapability {
    @SerialName("popular") POPULAR,
    @SerialName("latest") LATEST,
    @SerialName("search") SEARCH,
    @SerialName("feeds") FEEDS,
    @SerialName("lazy_page_resolve") LAZY_PAGE_RESOLVE,
    @SerialName("auth") AUTH,
    @SerialName("comments") COMMENTS,
    @SerialName("deep_link") DEEP_LINK,
}

@Serializable
data class RateLimitConfig(
    val permits: Int,
    val periodMs: Long,
)

@Serializable
data class PluginManifest(
    val id: String,
    val name: String,
    val version: String,
    val apiVersion: Int = 1,
    val minAppVersion: String,
    val lang: String,
    val mediaTypes: List<MediaType>,
    val nsfw: Boolean = false,
    val baseUrls: List<String> = emptyList(),
    val iconUrl: String? = null,
    val description: String? = null,
    val capabilities: List<PluginCapability> = emptyList(),
    val rateLimit: RateLimitConfig? = null,
)
