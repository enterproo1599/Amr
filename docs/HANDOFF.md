# HANDOFF.md — Engineering Continuity & Next Actions

## Current Checkpoint
- **Status:** **P0 + S0–S8 COMPLETE** (`gradle :app:testDebugUnitTest :app:assembleDebug` + `compile_applet` verified).
- **Latest Audit:** See `docs/evidence/build/build_audit.md` and `docs/critic/S8_final_audit.md`.
- **Root APK:** `/app-debug.apk` (`minSdk = 24`, universal ABIs `arm64-v8a` / `armeabi-v7a` / `x86` / `x86_64`, v2 signed).

## Key Guardrails
- `applicationId`: `com.aistudio.alrifalmasry.krmxvp` (do not change)
- `namespace`: `com.example` (do not change)
- Mandatory Auth Rule: Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption`); NEVER use `signInAnonymously()` or `signInWithEmailAndPassword()`.
- Mandatory Firestore Rule: Always pass `context.getString(R.string.firestore_database_id)`; NEVER use parameterless `FirebaseFirestore.getInstance()`.
- Mandatory App Check Rule: `configureAppCheck(this, intent)` remains the first call in `MainActivity.onCreate()`.
- Mandatory Font: `Aref Ruqaa` bundled locally at `app/src/main/res/font/aref_ruqaa.ttf`.
- Line Limit Rule: Every Kotlin file under `app/src/main/java` is `<= 600` lines.

## Pending Outside Container (`UNVERIFIED` Here)
- **Physical Device Install:** Install `/app-debug.apk` on Samsung Galaxy Tab A7 (SM-T505) via USB/ADB to confirm live GPS, PrintManager PDF spooling, and physical touch layout.
- **GitHub Remote Push:** Container has no `.git` remote configured. Configure remote repo URL locally (`git init`, `git remote add origin <repo>`), push branch to `main`, and `.github/workflows/build-apk.yml` will build & attach `app-debug.apk` automatically (`*.apk` and secrets are excluded via `.gitignore`).
