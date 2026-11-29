package app.spent.core

import kotlinx.serialization.json.Json

/** One shared parser. The server adds fields over time, so unknown ones are ignored, not errors. */
val AppJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    explicitNulls = false
    encodeDefaults = true
}
