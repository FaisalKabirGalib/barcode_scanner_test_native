package com.galib.barcode_scanner_test.scanner.domain

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class ScanResult(
    val barcode: String,
    val scannedAt: LocalDateTime = LocalDateTime.now(),
    val scanCount: Int = 1,
) {
    fun formattedTime(): String = scannedAt.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
}
