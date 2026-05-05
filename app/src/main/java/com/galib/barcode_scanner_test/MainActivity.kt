package com.galib.barcode_scanner_test

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import com.galib.barcode_scanner_test.scanner.data.BarcodeScannerReceiver
import com.galib.barcode_scanner_test.scanner.presentation.ScannerScreen
import com.galib.barcode_scanner_test.scanner.presentation.ScannerViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: ScannerViewModel by viewModels()

    @Inject
    lateinit var scannerReceiver: BarcodeScannerReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        scannerReceiver.setOnBarcodeScannedListener { barcode ->
            viewModel.onBarcodeScanned(barcode)
            Toast.makeText(this, "Scanned: $barcode", Toast.LENGTH_SHORT).show()
        }

        setContent {
            MaterialTheme {
                ScannerScreen(
                    scanResults = viewModel.scanResults,
                    lastBarcode = viewModel.lastBarcode,
                    showClearDialog = viewModel.showClearDialog,
                    apiTestState = viewModel.apiTestState,
                    onDismissClearDialog = viewModel::dismissClearDialog,
                    onConfirmClear = viewModel::clearAll,
                    onClearClick = viewModel::showClearDialog,
                    onTestApiClick = viewModel::testApi,
                    onDismissApiTestResult = viewModel::dismissApiTestResult,
                )
            }
        }
        scannerReceiver.register(this)
    }

    override fun onDestroy() {
        scannerReceiver.unregister(this)
        super.onDestroy()
    }
}
