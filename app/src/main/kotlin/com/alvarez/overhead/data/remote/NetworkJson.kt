package com.alvarez.overhead.data.remote

import kotlinx.serialization.json.Json

val networkJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}
