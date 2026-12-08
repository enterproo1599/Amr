# HANDOFF.md — Engineering Continuity & Next Actions

## Current Checkpoint
- **Authentication:** Gmail / Google Sign-In completely removed (`CredentialManager` & `googleid` commented out in `app/build.gradle.kts`). Replaced with 100% offline **Access Code** authentication (`AccessCodeDefaults`, `AuthViewModel`, DataStore session & code registry).
- **In-App Code Entry & Management:** Users can enter a code on the Login screen (`AuthGateScreen`) OR switch roles inside **المزيد ← الإعدادات والإدارة**. Super Admin (`AMR-2026`) can view, copy, enable/disable, add, or delete codes inside the app.
- **Local Verification (`VERIFIED`):**
  - `scripts/verify_manifest_exported.sh` (`PASS`)
  - `gradle :app:testDebugUnitTest :app:assembleDebug` (`BUILD SUCCESSFUL`, 19/19 tests passing)
  - `compile_applet` (`Build succeeded`)
  - APK size: `31,470,527` bytes | SHA-256: `8b118d867a734d6c13128341de9769f373cb29e93af8e691082d9b48a691bfe9` at `app-debug.apk`, `app/app-debug.apk`, `docs/evidence/build/app-debug.apk`, and `app/build/outputs/apk/debug/app-debug.apk`.
