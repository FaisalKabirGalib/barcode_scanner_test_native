package com.galib.barcode_scanner_test.scanner.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.galib.barcode_scanner_test.scanner.domain.ScanResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    scanResults: List<ScanResult>,
    lastBarcode: String?,
    showClearDialog: Boolean,
    apiTestState: ScannerViewModel.ApiTestState,
    onDismissClearDialog: () -> Unit,
    onConfirmClear: () -> Unit,
    onClearClick: () -> Unit,
    onTestApiClick: () -> Unit,
    onDismissApiTestResult: () -> Unit,
) {
    val totalScans = scanResults.sumOf { it.scanCount }
    val uniqueCount = scanResults.size
    val repeats = totalScans - uniqueCount

    val dotColor by animateColorAsState(
        targetValue = if (lastBarcode != null) Color(0xFF00E676) else Color(0xFF999999),
        label = "statusDot",
    )

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(apiTestState) {
        when (val state = apiTestState) {
            is ScannerViewModel.ApiTestState.Success ->
                snackbarHostState.showSnackbar("✓ API OK — origin: ${state.origin}")
            is ScannerViewModel.ApiTestState.Error ->
                snackbarHostState.showSnackbar("✗ API failed: ${state.message}")
            else -> Unit
        }
        if (apiTestState is ScannerViewModel.ApiTestState.Success ||
            apiTestState is ScannerViewModel.ApiTestState.Error
        ) {
            onDismissApiTestResult()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                    }
                },
                actions = {
                    IconButton(
                        onClick = onTestApiClick,
                        enabled = apiTestState !is ScannerViewModel.ApiTestState.Loading,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Api,
                            contentDescription = "Test API",
                            tint = when (apiTestState) {
                                is ScannerViewModel.ApiTestState.Loading -> Color(0xFFFF9800)
                                else -> Color(0xFF999999)
                            },
                        )
                    }
                    IconButton(onClick = onClearClick) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear all",
                            tint = Color(0xFF999999),
                        )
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
