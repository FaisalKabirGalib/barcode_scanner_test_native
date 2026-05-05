# Barcode Scanner Test

A native Android app that captures barcode scans from hardware scanners via broadcast intents and displays them in a clean, dark-themed list.

Built for testing and debugging barcode scanner integrations on Android devices (PDA scanners, POS terminals, etc.).

## Features

- Listens for **14 broadcast actions** from common scanner vendors (Zebra, Honeywell, Datalogic, Sunmi, XCheng, UTE, and more)
- Extracts barcode data from **16 known intent keys** with fallback to any string extra
- Tracks **repeat scans** — same barcode scanned multiple times shows a count
- One-tap **copy to clipboard** on any scan card
- **Clear all** with confirmation dialog
- Dark theme UI built with Jetpack Compose and Material 3

## Tech Stack

| Layer | Tech |
|---|---|
| Language | Kotlin 2.1 |
| UI | Jetpack Compose + Material 3 |
| Min SDK | 24 (Android 7.0) |
| Target SDK | 35 |
| Build | Gradle (Kotlin DSL), AGP 8.7.3 |

## Project Structure

```
app/src/main/java/com/galib/barcode_scanner_test/
├── MainActivity.kt    # Activity, broadcast receiver, Compose UI
└── ScanResult.kt      # Data class for scan results
```

## Build & Run

### Prerequisites

- Android SDK with compileSdk 35
- JDK 17+
- Connected Android device or emulator (min SDK 24)

### Quick Install

```bash
./run.sh
```

This builds a debug APK, installs it via `adb`, and launches the app.

### Manual

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.galib.barcode_scanner_test/.MainActivity
```

## How It Works

1. On launch, registers a `BroadcastReceiver` for 14 scanner-related broadcast actions
2. When a broadcast arrives, iterates known barcode intent keys to extract the scanned value
3. Falls back to any string extra ≥ 2 characters if known keys yield nothing
4. Displays results in a reverse-chronological list — duplicates increment a counter instead of adding a new entry
5. Tapping a card copies the barcode to clipboard

## Supported Scanner Broadcasts

| Vendor/Source | Broadcast Action |
|---|---|
| XCheng | `com.xcheng.scanner.action.BARCODE_DECODING_BROADCAST` |
| XCheng (Input) | `com.xcheng.scanner.action.BARCODE_DECODING_BROADCAST_INPUT` |
| Movfast | `com.movfast.scanner.ACTION` |
| Generic | `com.android.server.scannerservice.broadcast` |
| Generic (Non-stop) | `com.android.server.scannerservice.nonstop` |
| Generic | `android.intent.ACTION_SCANNER_RESULT` |
| Zebra/Symbol | `com.symbol.barcode.RESULT` |
| Honeywell | `com.honeywell.barcode.RESULT` |
| Zebra | `com.zebra.decode.intent.EDIT` |
| Datalogic | `com.datalogic.decode.intent` |
| UTE | `com.ute.intent.action.SCANNER_RESULT` |
| Generic | `com.android.scan.result` |
| Sunmi | `com.sunmi.scanner.ACTION_SCAN_RESULT` |

## License

Private project.
