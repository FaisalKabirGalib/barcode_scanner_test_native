# Agent Context — Barcode Scanner Test

## Project Identity

Native Android app for testing hardware barcode scanners on PDA/POS devices. Captures scanner broadcasts, extracts barcode data, displays in a Compose UI. Package: `com.galib.barcode_scanner_test`.

## Tech Stack

- **Kotlin 2.1.0**, JDK 17, AGP 8.7.3
- **Jetpack Compose** + Material 3, Compose BOM 2024.12.01
- **Hilt 2.55** (DI, KSP backend)
- **Retrofit 3.0.0** + OkHttp 4.12.0 + Kotlinx Serialization
- **Min SDK 24**, Target/Compile SDK 35
- Gradle Kotlin DSL, KSP 2.1.0-1.0.29

## Architecture

Single-activity app. No fragments, no navigation, no DI framework.
Feature-based package structure under `scanner/`.

```
app/src/main/java/com/galib/barcode_scanner_test/
├── MainActivity.kt                              — Thin activity, wires ViewModel + receiver
└── scanner/
    ├── data/
    │   └── BarcodeScannerReceiver.kt            — Broadcast receiver + barcode extraction
    ├── domain/
    │   └── ScanResult.kt                         — data class (barcode, scannedAt, scanCount)
    └── presentation/
        ├── ScannerViewModel.kt                   — State holder + business logic
        ├── ScannerScreen.kt                      — Scaffold + TopAppBar + dialog + stats
        ├── ScanList.kt                           — LazyColumn + ScanItem card
        └── EmptyState.kt                         — Empty placeholder composable
```

### State Management

- `ScannerViewModel` holds `mutableStateOf` for `scanResults`, `lastBarcode`, `showClearDialog`
- Not a Jetpack ViewModel — plain class, lifecycle tied to Activity.
- Compose UI is stateless — receives data and callbacks as parameters.

### Broadcast Receiver

- `BarcodeScannerReceiver` — isolated class, takes `onBarcodeScanned` callback
- `SCAN_ACTIONS` — 14 broadcast actions from scanner vendors (Zebra, Honeywell, Datalogic, Sunmi, XCheng, UTE, etc.)
- `BARCODE_KEYS` — 16 intent extra keys to try extracting barcode string
- Fallback: iterates all extras for any `String` ≥ 2 chars
- Registers in Activity `onCreate`, unregisters in `onDestroy`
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
