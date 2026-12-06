# PROJECT_STATE — الريف المصرى (Al-Rif Al-Masry)

## Status: LOCAL BUILD & TESTS VERIFIED; GITHUB CI FIXES READY TO PUSH

### Remote Repository Inspection (`https://github.com/enterproo1599/Amr`)
- Inspected remote `main` (`0a8fcdc`) and GitHub Actions runs #1–#5 (`47682474383` .. `47689052722`):
  1. **Runs #4–#5 failed at Step 4 (`Set up Android SDK & install API 36.1`)**: `android-actions/setup-android@v3` with multiline `packages: |` failed before Gradle started.
  2. **Runs #1–#3 failed at Step 7 (`Run JVM & Robolectric unit tests`)**: missing `platforms;android-36.1` SDK setup & licenses on `ubuntu-latest`.
  3. **Missing CI-excluded files in remote repo**: `debug.keystore` / `debug.keystore.base64` and `app/google-services.json` are excluded from the pushed repo contents, which would break `:app:validateSigningDebug` and `R.string.default_web_client_id` resolution on CI.

### Fixes Applied Locally (`VERIFIED` via Gradle + `compile_applet`)
- Updated `.github/workflows/build-apk.yml`:
  - Uses `android-actions/setup-android@v4` + explicit `sdkmanager` license acceptance and `--install` with `--channel=1` / `--channel=3` fallbacks for `platforms;android-36.1`.
  - Restores `debug.keystore` from `debug.keystore.base64` or generates a standard Android debug keystore via JDK 21 `keytool` when absent.
  - Restores `app/google-services.json` from optional GitHub Secret `GOOGLE_SERVICES_JSON` if configured.
- Updated `AuthViewModel.kt` to resolve `default_web_client_id` via `resources.getIdentifier(...)` so CI compilation and unit tests pass even when `app/google-services.json` is omitted from Git.

### External Blocker Preventing Automated `git push` From Container
- **No `.git` repository or GitHub write credentials exist in this container** (`fatal: not a git repository`, no `gh`, SSH keys, or PAT).
- **Next action required by user:** Push changes to `https://github.com/enterproo1599/Amr` (`main`) via AI Studio **Settings -> Push to GitHub** (or local `git push`), and optionally add repository secret `GOOGLE_SERVICES_JSON` for full Firebase/Google Sign-In inside CI-built APKs.
