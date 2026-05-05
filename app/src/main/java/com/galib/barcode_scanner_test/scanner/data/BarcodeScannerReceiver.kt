package com.galib.barcode_scanner_test.scanner.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BarcodeScannerReceiver @Inject constructor() {

    private var receiver: BroadcastReceiver? = null
    private var onBarcodeScanned: ((String) -> Unit)? = null

    companion object {
        private const val TAG = "BarcodeScanner"

        private val SCAN_ACTIONS = listOf(
            "com.xcheng.scanner.action.BARCODE_DECODING_BROADCAST",
            "com.xcheng.scanner.action.BARCODE_DECODING_BROADCAST_INPUT",
            "com.xcheng.scanner.action.BARCODE_DECODING_ERROR",
            "com.movfast.scanner.ACTION",
            "com.android.server.scannerservice.broadcast",
            "com.android.server.scannerservice.nonstop",
            "android.intent.ACTION_SCANNER_RESULT",
            "com.symbol.barcode.RESULT",
            "com.honeywell.barcode.RESULT",
            "com.zebra.decode.intent.EDIT",
            "com.datalogic.decode.intent",
            "com.ute.intent.action.SCANNER_RESULT",
            "com.android.scan.result",
            "com.sunmi.scanner.ACTION_SCAN_RESULT",
        )

        private val BARCODE_KEYS = listOf(
            "data", "barcode", "scannerdata", "value", "scanResult",
            "decode_data", "barcode_string", "decodedData", "scan_data",
            "text", "scannerdata_string", "barcode_data", "result",
            "decoder_result", "barcode_result", "scanner_result",
        )
    }

    fun setOnBarcodeScannedListener(listener: (String) -> Unit) {
        onBarcodeScanned = listener
    }

    fun register(context: Context) {
        unregister(context)
        receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent) {
                Log.d(TAG, "Broadcast received: action=${intent.action}, extras=${intent.extras}")
                extractBarcode(intent)?.let { barcode ->
                    Log.d(TAG, "Barcode: $barcode")
                    onBarcodeScanned?.invoke(barcode)
                }
            }
        }
        val filter = IntentFilter().apply {
            SCAN_ACTIONS.forEach { addAction(it) }
        }
        context.registerReceiver(receiver, filter)
        Log.d(TAG, "Broadcast receiver registered for ${SCAN_ACTIONS.size} actions")
    }

    fun unregister(context: Context) {
        receiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        receiver = null
    }

    private fun extractBarcode(intent: Intent): String? {
        val extras = intent.extras
        if (extras != null) {
            for (key in extras.keySet()) {
                val value = extras.get(key)
                Log.d(TAG, "  extra: $key = $value (${value?.javaClass?.simpleName})")
            }
        }

        for (key in BARCODE_KEYS) {
            val value = intent.getStringExtra(key)
            if (!value.isNullOrEmpty()) return value.trim()
        }

        if (extras != null) {
            for (key in extras.keySet()) {
                val value = extras.get(key)
                if (value is String && value.trim().isNotEmpty() && value.trim().length >= 2) {
                    Log.d(TAG, "  fallback: using extra '$key' = '$value'")
                    return value.trim()
                }
            }
        }
        return null
    }
}
