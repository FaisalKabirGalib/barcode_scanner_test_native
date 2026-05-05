package com.galib.barcode_scanner_test

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.KeyEvent
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.galib.barcode_scanner_test.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val adapter = ScanAdapter()
    private var scanReceiver: BroadcastReceiver? = null

    // Keyboard wedge buffering
    private val keyBuffer = StringBuilder()
    private var isBuffering = false
    private val handler = Handler(Looper.getMainLooper())
    private var lastKeyTime = 0L

    companion object {
        private const val TAG = "BarcodeScanner"
        private const val KEY_BUFFER_TIMEOUT = 150L
        private const val MIN_BARCODE_LENGTH = 2

        private val SCAN_ACTIONS = listOf(
            // XCheng / Movfast Ranger 2 (primary)
            "com.xcheng.scanner.action.BARCODE_DECODING_BROADCAST",
            "com.xcheng.scanner.action.BARCODE_DECODING_BROADCAST_INPUT",
            "com.xcheng.scanner.action.BARCODE_DECODING_ERROR",
            // Generic fallbacks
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        binding.buttonClear.setOnClickListener { showClearDialog() }

        registerScanReceiver()
        updateStats()
    }

    // ── Keyboard Wedge: intercept key events ──────────────────────────

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val now = System.currentTimeMillis()

            when (event.keyCode) {
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_TAB -> {
                    if (isBuffering) {
                        Log.d(TAG, "Enter/Tab received, flushing buffer")
                        flushBuffer()
                        return true
                    }
                }
                else -> {
                    val unicodeChar = event.unicodeChar
                    if (unicodeChar in 32..126) {
                        if (!isBuffering) {
                            isBuffering = true
                            Log.d(TAG, "Keyboard wedge: started buffering")
                        }
                        keyBuffer.append(unicodeChar.toChar())
                        lastKeyTime = now
                        Log.d(TAG, "Key: '${unicodeChar.toChar()}' (0x${unicodeChar.toString(16)}), buffer: $keyBuffer")

                        handler.removeCallbacks(flushRunnable)
                        handler.postDelayed(flushRunnable, KEY_BUFFER_TIMEOUT)
                        return true
                    }
                }
            }
        }

        if (isBuffering) return true

        return super.dispatchKeyEvent(event)
    }

    private val flushRunnable = Runnable { flushBuffer() }

    private fun flushBuffer() {
        handler.removeCallbacks(flushRunnable)
        isBuffering = false

        if (keyBuffer.isNotEmpty()) {
            val barcode = keyBuffer.toString().trim()
            keyBuffer.clear()

            if (barcode.length >= MIN_BARCODE_LENGTH) {
                Log.d(TAG, "Keyboard wedge complete: $barcode")
                addScan(barcode, ScanSource.KEYBOARD_WEDGE)
            } else {
                Log.d(TAG, "Too short, ignoring: $barcode")
            }
        }
    }

    // ── Broadcast receiver ────────────────────────────────────────────

    private fun registerScanReceiver() {
        unregisterScanReceiver()

        scanReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent) {
                Log.d(TAG, "Broadcast received: action=${intent.action}, extras=${intent.extras}")
                val barcode = extractBarcode(intent)
                if (barcode != null) {
                    Log.d(TAG, "Broadcast barcode: $barcode")
                    addScan(barcode, ScanSource.BROADCAST)
                }
            }
        }

        val filter = IntentFilter()
        for (action in SCAN_ACTIONS) {
            filter.addAction(action)
        }
        registerReceiver(scanReceiver, filter)
        Log.d(TAG, "Broadcast receiver registered for ${SCAN_ACTIONS.size} actions")
    }

    private fun unregisterScanReceiver() {
        scanReceiver?.let {
            try { unregisterReceiver(it) } catch (_: Exception) {}
        }
        scanReceiver = null
    }

    private fun extractBarcode(intent: Intent): String? {
        // Log all extras for debugging
        val extras = intent.extras
        if (extras != null) {
            for (key in extras.keySet()) {
                val value = extras.get(key)
                Log.d(TAG, "  extra: $key = $value (${value?.javaClass?.simpleName})")
            }
        } else {
            Log.d(TAG, "  no extras in intent")
        }

        for (key in BARCODE_KEYS) {
            val value = intent.getStringExtra(key)
            if (!value.isNullOrEmpty()) return value.trim()
        }

        // Fallback: any string extra that looks like barcode data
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

    // ── Common ────────────────────────────────────────────────────────

    private fun addScan(barcode: String, source: ScanSource) {
        adapter.addScan(ScanResult(barcode = barcode, source = source))
        binding.textLastBarcode.text = barcode
        updateStats()
        Toast.makeText(this, "Scanned: $barcode", Toast.LENGTH_SHORT).show()
    }

    private fun updateStats() {
        val total = adapter.totalCount()
        val unique = adapter.uniqueCount()
        val repeats = total - unique
        binding.textStats.text = buildString {
            append("$total scanned · $unique code")
            if (unique != 1) append('s')
            if (repeats > 0) append(" · $repeats repeat${if (repeats == 1) "" else "s"}")
        }
    }

    private fun showClearDialog() {
        AlertDialog.Builder(this)
            .setTitle("Clear all scans?")
            .setMessage("Remove all scanned barcodes from the list.")
            .setPositiveButton("Clear") { _, _ ->
                adapter.clear()
                binding.textLastBarcode.text = "Waiting for scan..."
                updateStats()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroy() {
        handler.removeCallbacks(flushRunnable)
        unregisterScanReceiver()
        super.onDestroy()
    }
}
