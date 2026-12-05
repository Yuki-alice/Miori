package com.miori.core.model

import kotlinx.serialization.json.Json

/**
 * Canonical JSON codec shared across contract models, database serialization, and plugin runtime.
 */
val ContractJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
    isLenient = true
    classDiscriminator = "type"
}
