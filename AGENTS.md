# Agent Context — Barcode Scanner Test

## Project Identity

Native Android app for testing hardware barcode scanners on PDA/POS devices. Captures scanner broadcasts, extracts barcode data, displays in a Compose UI. Package: `com.galib.barcode_scanner_test`.

## Tech Stack

- **Kotlin 2.1.0**, JDK 17, AGP 8.7.3
- **Jetpack Compose** + Material 3, Compose BOM 2024.12.01
- **Min SDK 24**, Target/Compile SDK 35
- Gradle Kotlin DSL

## Architecture

Single-activity app. No fragments, no navigation, no DI framework.

```
app/src/main/java/com/galib/barcode_scanner_test/
├── MainActivity.kt    — Activity (broadcast receiver, state, all Compose UI)
└── ScanResult.kt      — data class (barcode: String, scannedAt: LocalDateTime, scanCount: Int)
```

### State Management

- `mutableStateOf` in Activity for `scanResults: List<ScanResult>`, `lastBarcode: String?`, `showClearDialog: Boolean`
- No ViewModel. State lives in the Activity.
- Compose UI is stateless — receives data and callbacks as parameters.

### Broadcast Receiver

- `SCAN_ACTIONS` — 14 broadcast actions from scanner vendors (Zebra, Honeywell, Datalogic, Sunmi, XCheng, UTE, etc.)
- `BARCODE_KEYS` — 16 intent extra keys to try extracting barcode string
- Fallback: iterates all extras for any `String` ≥ 2 chars
- Registers in `onCreate`, unregisters in `onDestroy`
- Logs all received intents and extras to Logcat (`TAG: BarcodeScanner`)

### Compose UI

Single screen with `Scaffold` + `TopAppBar` + `LazyColumn`. Dark theme (hardcoded colors `#121212` bg, `#1E1E1E` cards). Cards are tappable to copy barcode to clipboard.

## Build & Run

```bash
./run.sh  # assembleDebug + adb install + launch
```

Manual: `./gradlew assembleDebug` → APK at `app/build/outputs/apk/debug/app-debug.apk`

## Key Constraints

- No camera scanning — hardware scanner broadcasts only
- No persistence — scan list is in-memory only, lost on process death
- No ViewModel/Repository pattern — intentional simplicity for a test tool
- Theme colors are hardcoded in Compose, not pulled from the XML theme (XML theme only sets status/nav bar colors)
- `release` build type has `isMinifyEnabled = false`
