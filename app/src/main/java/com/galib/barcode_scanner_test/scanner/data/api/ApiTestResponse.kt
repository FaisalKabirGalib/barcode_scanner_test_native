package com.galib.barcode_scanner_test.scanner.data.api

import kotlinx.serialization.Serializable

@Serializable
data class ApiTestResponse(
    val url: String = "",
    val origin: String = "",
    val headers: Map<String, String> = emptyMap(),
)
