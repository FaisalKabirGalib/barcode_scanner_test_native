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
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private var scanResults by mutableStateOf<List<ScanResult>>(emptyList())
    private var lastBarcode by mutableStateOf<String?>(null)
    private var showClearDialog by mutableStateOf(false)

    private var scanReceiver: BroadcastReceiver? = null

    private val keyBuffer = StringBuilder()
    private var isBuffering = false
    private val handler = Handler(Looper.getMainLooper())
    private var lastKeyTime = 0L

    companion object {
        private const val TAG = "BarcodeScanner"
        private const val KEY_BUFFER_TIMEOUT = 150L
        private const val MIN_BARCODE_LENGTH = 2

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                ScannerScreen(
                    scanResults = scanResults,
                    lastBarcode = lastBarcode,
                    showClearDialog = showClearDialog,
                    onDismissClearDialog = { showClearDialog = false },
                    onConfirmClear = {
                        scanResults = emptyList()
                        lastBarcode = null
                        showClearDialog = false
                    },
                    onClearClick = { showClearDialog = true },
                )
            }
        }
        registerScanReceiver()
    }

    // ── Keyboard Wedge ────────────────────────────────────────────────

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_TAB -> {
                    if (isBuffering) {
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
                        lastKeyTime = System.currentTimeMillis()
                        Log.d(TAG, "Key: '${unicodeChar.toChar()}', buffer: $keyBuffer")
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
            }
        }
    }

    // ── Broadcast receiver ────────────────────────────────────────────

    private fun registerScanReceiver() {
        unregisterScanReceiver()
        scanReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent) {
                Log.d(TAG, "Broadcast received: action=${intent.action}, extras=${intent.extras}")
                extractBarcode(intent)?.let {
                    Log.d(TAG, "Broadcast barcode: $it")
                    addScan(it, ScanSource.BROADCAST)
                }
            }
        }
        val filter = IntentFilter()
        for (action in SCAN_ACTIONS) filter.addAction(action)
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

    // ── Common ────────────────────────────────────────────────────────

    private fun addScan(barcode: String, source: ScanSource) {
        val existingIndex = scanResults.indexOfFirst { it.barcode == barcode }
        if (existingIndex != -1) {
            val existing = scanResults[existingIndex]
            scanResults = scanResults.toMutableList().apply {
                this[existingIndex] = existing.copy(scanCount = existing.scanCount + 1)
            }
        } else {
            scanResults = listOf(ScanResult(barcode = barcode, source = source)) + scanResults
        }
        lastBarcode = barcode
        Toast.makeText(this, "Scanned: $barcode", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        handler.removeCallbacks(flushRunnable)
        unregisterScanReceiver()
        super.onDestroy()
    }
}

// ── Compose UI ────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    scanResults: List<ScanResult>,
    lastBarcode: String?,
    showClearDialog: Boolean,
    onDismissClearDialog: () -> Unit,
    onConfirmClear: () -> Unit,
    onClearClick: () -> Unit,
) {
    val totalScans = scanResults.sumOf { it.scanCount }
    val uniqueCount = scanResults.size
    val repeats = totalScans - uniqueCount

    val dotColor by animateColorAsState(
        targetValue = if (lastBarcode != null) Color(0xFF00E676) else Color(0xFF999999),
        label = "statusDot",
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = lastBarcode ?: "Waiting for scan...",
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (lastBarcode != null) Color.White else Color(0xFF999999),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = onClearClick) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Clear all",
                                tint = Color(0xFF999999),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1A1A),
                    titleContentColor = Color.White,
                ),
            )
        },
        containerColor = Color(0xFF121212),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Text(
                text = buildString {
                    if (totalScans == 0) {
                        append("No scans yet")
                    } else {
                        append("$totalScans scanned · $uniqueCount code")
                        if (uniqueCount != 1) append('s')
                        if (repeats > 0) append(" · $repeats repeat${if (repeats == 1) "" else "s"}")
                    }
                },
                color = Color(0xFF666666),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(modifier = Modifier.height(1.dp))

            if (scanResults.isEmpty()) {
                EmptyState()
            } else {
                ScanList(scanResults)
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = onDismissClearDialog,
            title = { Text("Clear all scans?") },
            text = { Text("Remove all scanned barcodes from the list.") },
            confirmButton = {
                TextButton(onClick = onConfirmClear) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = onDismissClearDialog) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ScanList(results: List<ScanResult>) {
    val clipboardManager = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(results, key = { it.barcode }) { scan ->
            ScanItem(
                scan = scan,
                onCopy = { clipboardManager.setText(AnnotatedString(scan.barcode)) },
            )
        }
    }
}

@Composable
private fun ScanItem(scan: ScanResult, onCopy: () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        modifier = Modifier.fillMaxWidth(),
        onClick = onCopy,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when (scan.source) {
                        ScanSource.KEYBOARD_WEDGE -> "⌨ Keyboard"
                        ScanSource.BROADCAST -> "📡 Broadcast"
                    },
                    fontSize = 11.sp,
                    color = Color(0xFF00E676),
                )
                if (scan.scanCount > 1) {
                    Text(
                        text = "×${scan.scanCount}",
                        fontSize = 12.sp,
                        color = Color(0xFFFF9800),
                        fontFamily = FontFamily.Default,
                    )
                }
            }
            Text(
                text = scan.barcode,
                modifier = Modifier.padding(top = 8.dp),
                fontSize = 16.sp,
                fontFamily = FontFamily.Monospace,
                color = Color.White,
            )
            Text(
                text = scan.formattedTime(),
                modifier = Modifier.padding(top = 4.dp),
                fontSize = 12.sp,
                color = Color(0xFF666666),
            )
        }
    }
}

@Composable
private fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "📋", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No barcodes scanned yet",
                color = Color(0xFF999999),
                fontSize = 16.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Press the hardware scan button",
                color = Color(0xFF666666),
                fontSize = 13.sp,
            )
        }
    }
}
