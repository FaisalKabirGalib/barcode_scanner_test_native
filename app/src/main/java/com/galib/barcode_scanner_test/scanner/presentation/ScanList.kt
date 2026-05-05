package com.galib.barcode_scanner_test.scanner.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.galib.barcode_scanner_test.scanner.domain.ScanResult

@Composable
fun ScanList(results: List<ScanResult>) {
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
                    text = "📡 Broadcast",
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
