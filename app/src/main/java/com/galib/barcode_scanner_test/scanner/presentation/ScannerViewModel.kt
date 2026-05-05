package com.galib.barcode_scanner_test.scanner.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.galib.barcode_scanner_test.scanner.domain.ScanResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ScannerViewModel @Inject constructor() : ViewModel() {

    var scanResults by mutableStateOf<List<ScanResult>>(emptyList())
        private set

    var lastBarcode by mutableStateOf<String?>(null)
        private set

    var showClearDialog by mutableStateOf(false)
        private set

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
}
