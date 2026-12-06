# Build & APK Compatibility Audit (`docs/evidence/build/build_audit.md`)

**Target Baseline:** Samsung Galaxy Tab A7 (SM-T505, Snapdragon 665, `arm64-v8a` / `armeabi-v7a`, Android API 24+)

## 1. Gradle, Ignore Rules & Release CI (`VERIFIED`)
- **Single Build Source of Truth:** `app/build.gradle.kts` (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`, `applicationId = "com.aistudio.alrifalmasry.krmxvp"`, `namespace = "com.example"`).
- **Automated Dual APK Copy Task:** `:app:copyDebugApkToRoot` automatically copies `app-debug.apk` to both `./app/app-debug.apk` and `./app-debug.apk` after `:app:assembleDebug`.
- **Workspace Visibility Rules (`.gitignore`):** Generic `*.apk` files remain ignored while `!app/app-debug.apk` and `!app-debug.apk` keep the primary debug APK outputs visible in tracked project files.
- **GitHub Release Automation (`.github/workflows/build-apk.yml`):** Grants `contents: write` to publish rolling `latest-debug` prereleases on `main`/`master` pushes and versioned releases on `v*` tags with `app/app-debug.apk` and `app-debug.apk.sha256` attached.
- **Manifest Exported Audit (`bash scripts/verify_manifest_exported.sh`):** PASS (`android:exported` explicit, `allowBackup=false`, `usesCleartextTraffic=false`).

## 2. Compiled APK Inspection (`VERIFIED`)
- **Paths:** `./app/app-debug.apk` and `./app-debug.apk` (`31,966,022 bytes` / `31 MB`)
- **SHA-256:** `4f31ac80f7bf511c090b0ee9d8716bdf3f6071f8d774a05f68cbb1a64b82360a`
- **Universal Native ABIs:** `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`
- **APK Signature:** Verified APK Signature Scheme v2 (`apksigner`)
