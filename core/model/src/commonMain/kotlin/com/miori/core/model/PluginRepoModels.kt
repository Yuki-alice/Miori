package com.miori.core.model

import kotlinx.serialization.Serializable

@Serializable
data class PluginRepoIndex(
    val name: String? = null,
    val description: String? = null,
    val plugins: List<RepoPluginEntry> = emptyList(),
)

@Serializable
data class RepoPluginEntry(
    val id: String,
    val name: String,
    val version: String,
    val apiVersion: Int = 1,
    val lang: String = "zh-CN",
    val mediaTypes: List<MediaType> = listOf(MediaType.COMIC),
    val nsfw: Boolean = false,
    val description: String? = null,
    val iconUrl: String? = null,
    val scriptUrl: String,
    val sha256: String? = null,
)
