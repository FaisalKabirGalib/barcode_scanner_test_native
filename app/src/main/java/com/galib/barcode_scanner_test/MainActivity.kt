package com.galib.barcode_scanner_test

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import com.galib.barcode_scanner_test.scanner.data.BarcodeScannerReceiver
import com.galib.barcode_scanner_test.scanner.presentation.ScannerScreen
import com.galib.barcode_scanner_test.scanner.presentation.ScannerViewModel

class MainActivity : ComponentActivity() {

    private val viewModel = ScannerViewModel()
    private val scannerReceiver = BarcodeScannerReceiver { barcode ->
        viewModel.onBarcodeScanned(barcode)
        Toast.makeText(this, "Scanned: $barcode", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                ScannerScreen(
                    scanResults = viewModel.scanResults,
                    lastBarcode = viewModel.lastBarcode,
                    showClearDialog = viewModel.showClearDialog,
                    onDismissClearDialog = viewModel::dismissClearDialog,
                    onConfirmClear = viewModel::clearAll,
                    onClearClick = viewModel::showClearDialog,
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
