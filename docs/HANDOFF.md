# HANDOFF.md — Engineering Continuity & Next Actions

## Current Checkpoint
- **Local Verification (`VERIFIED`):** `verify_manifest_exported.sh` (`PASS`), `gradle :app:testDebugUnitTest :app:assembleDebug` (`16/16` unit/Robolectric tests passing, APK `31,966,022 bytes` at `app/app-debug.apk` & `app-debug.apk`), `compile_applet` (`Build succeeded`).
- **Remote GitHub Actions Status (`https://github.com/enterproo1599/Amr`):** Diagnosed Runs #1–#5 and applied fixes to `.github/workflows/build-apk.yml` + `AuthViewModel.kt`.

## Exact Root Causes Diagnosed on `enterproo1599/Amr`
1. `android-actions/setup-android@v3` with multiline `packages: |` failed at Step 4 in Runs #4–#5 (`7594c6d`, `0a8fcdc`).
2. Runs #1–#3 failed at `:app:testDebugUnitTest` due to missing Android SDK `platforms;android-36.1` + SDK license acceptance and JDK mismatch.
3. Remote repo lacks `debug.keystore` / `debug.keystore.base64` (needed by `signingConfigs.debugConfig`) and `app/google-services.json` (which previously generated `R.string.default_web_client_id`).

## Hard External Blocker (Why Push Stopped Here)
- Container workspace has **no `.git` directory**, **no `gh` CLI**, and **no SSH/PAT credentials** to authenticate a write push to `https://github.com/enterproo1599/Amr`.

## Next Steps for User / Next Session with Git Auth
1. Push updated workspace to `https://github.com/enterproo1599/Amr` (`main`) using **AI Studio Settings -> Push to GitHub** or locally:
   - `git add .github/workflows/build-apk.yml app/src/main/java/com/example/ui/AuthViewModel.kt PROJECT_STATE.md docs/HANDOFF.md`
   - `git commit -m "ci: fix setup-android v4, API 36.1 sdkmanager, debug keystore fallback, and google-services safe lookup"`
   - `git push -u origin main`
2. *(Optional for live Google Sign-In on CI-built APKs)*: In GitHub repo **Settings -> Secrets and variables -> Actions**, add `GOOGLE_SERVICES_JSON` containing `app/google-services.json`.
3. Verify Run #6 on **Actions** passes all steps and publishes `app-debug.apk` + `app-debug.apk.sha256` under **Releases (`latest-debug`)**.
