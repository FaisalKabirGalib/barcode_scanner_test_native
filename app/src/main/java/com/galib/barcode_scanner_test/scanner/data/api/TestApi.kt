package com.galib.barcode_scanner_test.scanner.data.api

import retrofit2.http.GET

interface TestApi {

    @GET("get")
    suspend fun ping(): ApiTestResponse
}
