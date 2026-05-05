package com.galib.barcode_scanner_test.scanner.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.galib.barcode_scanner_test.scanner.data.api.TestApi
import com.galib.barcode_scanner_test.scanner.domain.ScanResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val testApi: TestApi,
) : ViewModel() {

    var scanResults by mutableStateOf<List<ScanResult>>(emptyList())
        private set

    var lastBarcode by mutableStateOf<String?>(null)
        private set

    var showClearDialog by mutableStateOf(false)
        private set

    var apiTestState by mutableStateOf<ApiTestState>(ApiTestState.Idle)
        private set

    sealed interface ApiTestState {
        data object Idle : ApiTestState
        data object Loading : ApiTestState
        data class Success(val origin: String) : ApiTestState
        data class Error(val message: String) : ApiTestState
    }

    fun onBarcodeScanned(barcode: String) {
        val existingIndex = scanResults.indexOfFirst { it.barcode == barcode }
        if (existingIndex != -1) {
            val existing = scanResults[existingIndex]
            scanResults = scanResults.toMutableList().apply {
                this[existingIndex] = existing.copy(scanCount = existing.scanCount + 1)
            }
        } else {
            scanResults = listOf(ScanResult(barcode = barcode)) + scanResults
        }
        lastBarcode = barcode
    }

    fun showClearDialog() {
        showClearDialog = true
    }

    fun dismissClearDialog() {
        showClearDialog = false
    }

    fun clearAll() {
        scanResults = emptyList()
        lastBarcode = null
        showClearDialog = false
    }

    fun testApi() {
        viewModelScope.launch {
            apiTestState = ApiTestState.Loading
            try {
                val response = testApi.ping()
                apiTestState = ApiTestState.Success(response.origin)
            } catch (e: Exception) {
                apiTestState = ApiTestState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun dismissApiTestResult() {
        apiTestState = ApiTestState.Idle
    }
}
