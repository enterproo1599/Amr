# Build & APK Compatibility Audit (`docs/evidence/build/build_audit.md`)

**Timestamp:** 2026-12-06T17:22Z  
**Target Baseline:** Samsung Galaxy Tab A7 (SM-T505, Snapdragon 665, `arm64-v8a` / `armeabi-v7a`, Android API 24+)

## 1. Gradle & Manifest Verification (`VERIFIED`)
- **Single Build Source of Truth:** `app/build.gradle.kts` (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`, `applicationId = "com.aistudio.alrifalmasry.krmxvp"`, `namespace = "com.example"`).
- **Root APK Copy Task:** `:app:copyDebugApkToRoot` automatically runs after `:app:assembleDebug` and places `app-debug.apk` in the project root directory.
- **Manifest Exported Audit (`bash scripts/verify_manifest_exported.sh`):**
  - `PASS: All manifest components declare explicit android:exported, allowBackup=false, usesCleartextTraffic=false.`

## 2. Compiled APK Inspection (`VERIFIED`)
- **File:** `/app-debug.apk` (`31M` / `31,966,022 bytes`)
- **SHA-256:** `4f31ac80f7bf511c090b0ee9d8716bdf3f6071f8d774a05f68cbb1a64b82360a`
- **`aapt2 dump badging app-debug.apk`:**
  - `package: name='com.aistudio.alrifalmasry.krmxvp' versionCode='1' versionName='1.0' compileSdkVersion='36'`
  - `minSdkVersion:'24'`
  - `targetSdkVersion:'36'`
  - `application-label:'الريف المصرى'` (including `-ar`)
- **Universal Native ABIs (`unzip -l app-debug.apk`):**
  - `lib/arm64-v8a/libandroidx.graphics.path.so`, `lib/arm64-v8a/libdatastore_shared_counter.so`
  - `lib/armeabi-v7a/libandroidx.graphics.path.so`, `lib/armeabi-v7a/libdatastore_shared_counter.so`
  - `lib/x86/libandroidx.graphics.path.so`, `lib/x86/libdatastore_shared_counter.so`
  - `lib/x86_64/libandroidx.graphics.path.so`, `lib/x86_64/libdatastore_shared_counter.so`
- **`apksigner verify --print-certs -v app-debug.apk`:**
  - `Verifies` (APK Signature Scheme v2: `true`, Signer #1 SHA-256: `279de5fa60261bebb99ed8bddbec3afe1777c83dc74e1ea1f43360ab3e8ca195`)

## 3. Code Modularity & Hygiene (`VERIFIED`)
- **All Kotlin files `<= 600` lines** (largest: `MainViewModel.kt` = `579` lines, `GisMapScreen.kt` = `560` lines, `MainActivity.kt` = `527` lines, `IngestionParsers.kt` = `496` lines, `SplashAndLogin.kt` = `491` lines).
- **Static Auth & Firestore Audit:** `CLEAN_ZERO_MATCHES` (zero `signInAnonymously`, zero `signInWithEmailAndPassword`, zero parameterless `FirebaseFirestore.getInstance()` or `Firebase.firestore`).
- **Secret Scan (`app/src`, `.github`, `scripts`):** `SECRET_SCAN_CLEAN`.
- **Gitignore Hygiene:** `*.apk`, `.build-outputs/`, `app/build/`, `.env`, `*.jks`, `*.keystore`, `*.p12` ignored cleanly.
