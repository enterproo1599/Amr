# PROJECT_STATE — الريف المصرى (Al-Rif Al-Masry)

## Status: v6 P0 + S0–S8 COMPLETE & LOCALLY VERIFIED

### Identity & Firebase
- **App Name:** `الريف المصرى` (Supervision: `مكتب أ.د/ حسن مهدي للاستشارات الهندسية` | Creator: `م/ عمرو حسين عيسى`)
- **Project ID:** `gen-lang-client-0453109611`
- **Firestore Database ID:** `ai-studio-android-af2361f9-a9ee-4a86-99af-ca56201b264c`
- **Package Name:** `com.aistudio.alrifalmasry.krmxvp` (`namespace = com.example`, `minSdk = 24`, `targetSdk = 36`)
- **App Check:** `configureAppCheck(this, intent)` first inside `MainActivity.onCreate()`.

### Latest Verification Results (`VERIFIED`)
- **Manifest Guard (`scripts/verify_manifest_exported.sh`):** PASS (`android:exported` explicit, `allowBackup=false`, `usesCleartextTraffic=false`).
- **Static Auth & Firestore Audit:** `CLEAN_ZERO_MATCHES` (zero `signInAnonymously`, zero `signInWithEmailAndPassword`, zero parameterless Firestore).
- **Secret Scan:** `SECRET_SCAN_CLEAN`.
- **File Modularity:** All `.kt` files `<= 600` lines (max `579` lines in `MainViewModel.kt`).
- **Tests (`gradle :app:testDebugUnitTest`):** **BUILD SUCCESSFUL** — 16/16 passing (`ExampleUnitTest`, `EngineeringEnginesTest`, `ExampleRobolectricTest`, `V6RegressionTest`).
- **APK (`gradle :app:assembleDebug` + `aapt2` + `apksigner`):** `/app-debug.apk` (31MB, SHA-256 `4f31ac80...`, `minSdk=24`, all 4 ABIs, v2 verified).
- **CI Workflow:** `.github/workflows/build-apk.yml` ready; `.gitignore` ignores `.env`, keystores, build caches, and `*.apk`.
