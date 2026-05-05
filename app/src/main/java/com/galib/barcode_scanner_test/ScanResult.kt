package com.galib.barcode_scanner_test

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class ScanResult(
    val barcode: String,
    val scannedAt: LocalDateTime = LocalDateTime.now(),
    val source: ScanSource,
    val scanCount: Int = 1,
) {
    fun formattedTime(): String = scannedAt.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
}

enum class ScanSource {
    KEYBOARD_WEDGE,
    BROADCAST,
}
