package com.miori.core.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonClassDiscriminator
import kotlinx.serialization.json.JsonElement

@Serializable
data class FilterOption(
    val value: String,
    val label: String,
)

@Serializable
data class SortDefault(
    val value: String,
    val ascending: Boolean = false,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface FilterDef {
    val id: String

    @Serializable
    @SerialName("header")
    data class Header(override val id: String, val label: String) : FilterDef

    @Serializable
    @SerialName("separator")
    data class Separator(override val id: String) : FilterDef

    @Serializable
    @SerialName("text")
    data class Text(
        override val id: String,
        val label: String,
        val placeholder: String? = null,
        val default: String? = null,
    ) : FilterDef

    @Serializable
    @SerialName("checkbox")
    data class CheckBox(
        override val id: String,
        val label: String,
        val default: Boolean = false,
    ) : FilterDef

    @Serializable
    @SerialName("tristate")
    data class TriState(
        override val id: String,
        val label: String,
        val default: Int = 0,
    ) : FilterDef

    @Serializable
    @SerialName("select")
    data class Select(
        override val id: String,
        val label: String,
        val options: List<FilterOption>,
        val default: String? = null,
    ) : FilterDef

    @Serializable
    @SerialName("multiselect")
    data class MultiSelect(
        override val id: String,
        val label: String,
        val options: List<FilterOption>,
        val default: List<String> = emptyList(),
    ) : FilterDef

    @Serializable
    @SerialName("sort")
    data class Sort(
        override val id: String,
        val label: String,
        val options: List<FilterOption>,
        val default: SortDefault? = null,
    ) : FilterDef

    @Serializable
    @SerialName("group")
    data class Group(
        override val id: String,
        val label: String,
        val collapsed: Boolean = false,
        val children: List<FilterDef>,
    ) : FilterDef
}

@Serializable
data class FeedDef(
    val id: String,
    val title: String,
    val mediaType: MediaType? = null,
    val filters: List<FilterDef> = emptyList(),
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonClassDiscriminator("type")
sealed interface SettingDef {
    val key: String
    val title: String
    val summary: String?

    @Serializable
    @SerialName("select")
    data class Select(
        override val key: String,
        override val title: String,
        override val summary: String? = null,
        val options: List<FilterOption>,
        val default: String,
    ) : SettingDef

    @Serializable
    @SerialName("switch")
    data class Switch(
        override val key: String,
        override val title: String,
        override val summary: String? = null,
        val default: Boolean,
    ) : SettingDef

    @Serializable
    @SerialName("input")
    data class Input(
        override val key: String,
        override val title: String,
        override val summary: String? = null,
        val default: String,
        val regex: String? = null,
    ) : SettingDef

    @Serializable
    @SerialName("action")
    data class Action(
        override val key: String,
        override val title: String,
        override val summary: String? = null,
        val buttonText: String,
    ) : SettingDef
}

@Serializable
data class TagSearchRoute(
    val query: String,
    val filters: Map<String, JsonElement> = emptyMap(),
)

@Serializable
data class DeepLinkTarget(
    val mediaType: MediaType,
    val mediaId: String,
)
