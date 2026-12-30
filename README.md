# QR Scanner (Android)

A modern, offline-capable native Android QR & Barcode Scanner and Generator built with **Kotlin**, **Jetpack Compose**, **Material 3**, **CameraX**, **ML Kit Barcode Scanning**, and **ZXing**.

Includes an instant **English / বাংলা** language toggle throughout the app.

## Features

- **Live Camera Scanner (`Scan` / `স্ক্যান`)**
  - CameraX live preview with bundled offline ML Kit barcode scanning (QR Code, EAN-13/8, UPC-A/E, Code 128/39/93, PDF417, Aztec, Data Matrix, ITF, Codabar)
  - Rounded viewfinder overlay with animated scan bar
  - Flashlight toggle, front/back camera switch, pinch-to-zoom + `1×`/`2×` toggle
  - **Scan from Gallery** using Android Photo Picker (no legacy storage permission required)
- **Smart Result Sheet**
  - Automatically detects **Website**, **Wi-Fi**, **Phone**, **SMS**, **Email**, **Location (Geo)**, **Contact (vCard)**, and **Plain Text / UTF-8 Bangla**
  - One-tap actions (Open Website, Copy Wi-Fi Password, Open Wi-Fi Settings, Call, Send SMS, Send Email, Open in Maps, Save Contact, Search Web, Copy, Share)
- **Offline QR Generator (`Create` / `তৈরি`)**
  - Create QR codes for **Text**, **Website**, **Wi-Fi**, **Phone**, **WhatsApp (`wa.me`)**, and **Email**
  - 4 color presets
  - Save crisp PNG directly to `Pictures/QRScanner` (`MediaStore`) or share via `FileProvider`
- **History & Settings (`History` / `হিস্ট্রি`)**
  - Search and filter (`All` / `Scanned` / `Created`) persisted locally via `SharedPreferences`
  - Instant **English / বাংলা** switch (`EN` / `বাং`) in every screen header and inside Settings
  - Toggle vibrate, beep sound, auto-copy, and auto-open links

## Requirements

- Android Studio (or Gradle `8.8` + JDK `17`/`21` + Android SDK `35`)
- Android `7.0` (`minSdk 24`) or newer

## Build & Test

```bash
# Run unit tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug

# Build signed release APKs (arm64-v8a + universal)
gradle assembleRelease
```

### Release Signing

1. Generate a keystore (kept outside git):
   ```bash
   mkdir -p keystore
   keytool -genkeypair -v -keystore keystore/release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias qrscanner
   ```
2. Copy `keystore.properties.example` to `keystore.properties` and fill in your credentials.
3. Run `gradle assembleRelease`. Outputs will be placed in:
   - `app/build/outputs/apk/release/app-arm64-v8a-release.apk` (smaller, for modern 64-bit phones)
   - `app/build/outputs/apk/release/app-universal-release.apk` (compatible with all architectures)
