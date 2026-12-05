package com.miori.feature.browse.filter

import com.miori.core.model.FilterDef
import com.miori.core.model.SortDefault
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Pure KMP state helper for building, mutating, and counting active Mihon-grade [FilterDef] values
 * serialized directly to the JS plugin `FilterValues` map.
 */
object FilterStateReducer {

    fun defaultValues(defs: List<FilterDef>): Map<String, JsonElement> {
        val out = linkedMapOf<String, JsonElement>()
        collectDefaults(defs, out)
        return out
    }

    private fun collectDefaults(defs: List<FilterDef>, out: MutableMap<String, JsonElement>) {
        for (def in defs) {
            when (def) {
                is FilterDef.Header, is FilterDef.Separator -> Unit
                is FilterDef.Text -> {
                    val v = def.default.orEmpty()
                    if (v.isNotEmpty()) out[def.id] = JsonPrimitive(v)
                }
                is FilterDef.CheckBox -> {
                    out[def.id] = JsonPrimitive(def.default)
                }
                is FilterDef.TriState -> {
                    out[def.id] = JsonPrimitive(def.default.coerceIn(0, 2))
                }
                is FilterDef.Select -> {
                    val first = def.default ?: def.options.firstOrNull()?.value
                    if (first != null) out[def.id] = JsonPrimitive(first)
                }
                is FilterDef.MultiSelect -> {
                    out[def.id] = JsonArray(def.default.map(::JsonPrimitive))
                }
                is FilterDef.Sort -> {
                    val fallback = def.options.firstOrNull()?.let { SortDefault(it.value, ascending = false) }
                    val sortDef = def.default ?: fallback
                    if (sortDef != null) {
                        out[def.id] = JsonObject(
                            mapOf(
                                "value" to JsonPrimitive(sortDef.value),
                                "ascending" to JsonPrimitive(sortDef.ascending),
                            ),
                        )
                    }
                }
                is FilterDef.Group -> collectDefaults(def.children, out)
            }
        }
    }

    fun updateText(
        current: Map<String, JsonElement>,
        id: String,
        text: String,
    ): Map<String, JsonElement> = current.toMutableMap().apply {
        if (text.isEmpty()) remove(id) else put(id, JsonPrimitive(text))
    }

    fun updateCheckBox(
        current: Map<String, JsonElement>,
        id: String,
        checked: Boolean,
    ): Map<String, JsonElement> = current + (id to JsonPrimitive(checked))

    fun cycleTriState(
        current: Map<String, JsonElement>,
        id: String,
    ): Map<String, JsonElement> {
        val prev = current[id]?.jsonPrimitive?.intOrNull ?: 0
        val next = (prev + 1) % 3
        return current + (id to JsonPrimitive(next))
    }

    fun setTriState(
        current: Map<String, JsonElement>,
        id: String,
        state: Int,
    ): Map<String, JsonElement> = current + (id to JsonPrimitive(state.coerceIn(0, 2)))

    fun updateSelect(
        current: Map<String, JsonElement>,
        id: String,
        value: String,
    ): Map<String, JsonElement> = current + (id to JsonPrimitive(value))

    fun toggleMultiSelect(
        current: Map<String, JsonElement>,
        id: String,
        value: String,
    ): Map<String, JsonElement> {
        val prev = current[id]?.jsonArray?.mapNotNull { it.jsonPrimitive.content }?.toMutableSet()
            ?: linkedSetOf()
        if (!prev.add(value)) {
            prev.remove(value)
        }
        return current + (id to JsonArray(prev.map(::JsonPrimitive)))
    }

    fun updateSort(
        current: Map<String, JsonElement>,
        id: String,
        optionValue: String,
    ): Map<String, JsonElement> {
        val obj = runCatching { current[id]?.jsonObject }.getOrNull()
        val prevValue = obj?.get("value")?.jsonPrimitive?.content
        val prevAsc = obj?.get("ascending")?.jsonPrimitive?.booleanOrNull ?: false
        val nextAsc = if (prevValue == optionValue) !prevAsc else prevAsc
        return current + (
            id to JsonObject(
                mapOf(
                    "value" to JsonPrimitive(optionValue),
                    "ascending" to JsonPrimitive(nextAsc),
                ),
            )
        )
    }

    fun readText(values: Map<String, JsonElement>, def: FilterDef.Text): String =
        values[def.id]?.jsonPrimitive?.content ?: def.default.orEmpty()

    fun readCheckBox(values: Map<String, JsonElement>, def: FilterDef.CheckBox): Boolean =
        values[def.id]?.jsonPrimitive?.booleanOrNull ?: def.default

    fun readTriState(values: Map<String, JsonElement>, def: FilterDef.TriState): Int =
        (values[def.id]?.jsonPrimitive?.intOrNull ?: def.default).coerceIn(0, 2)

    fun readSelect(values: Map<String, JsonElement>, def: FilterDef.Select): String? =
        values[def.id]?.jsonPrimitive?.content ?: def.default ?: def.options.firstOrNull()?.value

    fun readMultiSelect(values: Map<String, JsonElement>, def: FilterDef.MultiSelect): Set<String> =
        runCatching {
            values[def.id]?.jsonArray?.mapNotNull { it.jsonPrimitive.content }?.toSet()
        }.getOrNull() ?: def.default.toSet()

    fun readSort(values: Map<String, JsonElement>, def: FilterDef.Sort): SortDefault? {
        val obj = runCatching { values[def.id]?.jsonObject }.getOrNull()
        if (obj != null) {
            val v = obj["value"]?.jsonPrimitive?.content
            val asc = obj["ascending"]?.jsonPrimitive?.booleanOrNull ?: false
            if (v != null) return SortDefault(v, asc)
        }
        return def.default ?: def.options.firstOrNull()?.let { SortDefault(it.value, ascending = false) }
    }

    fun activeFilterCount(defs: List<FilterDef>, values: Map<String, JsonElement>): Int {
        val defaults = defaultValues(defs)
        var count = 0
        countDifferences(defs, defaults, values) { count++ }
        return count
    }

    private fun countDifferences(
        defs: List<FilterDef>,
        defaults: Map<String, JsonElement>,
        values: Map<String, JsonElement>,
        onDiff: () -> Unit,
    ) {
        for (def in defs) {
            when (def) {
                is FilterDef.Header, is FilterDef.Separator -> Unit
                is FilterDef.Group -> countDifferences(def.children, defaults, values, onDiff)
                else -> {
                    val a = defaults[def.id]
                    val b = values[def.id]
                    if (a != b) onDiff()
                }
            }
        }
    }
}
