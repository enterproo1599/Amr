# PROJECT_STATE — الريف المصرى (Al-Rif Al-Masry)

## Status: V6 OVERHAUL, UNIT/ROBOLECTRIC TESTS & DEBUG APK VERIFIED; EXTERNAL GIT PUSH REQUIRED

### Super Admin Account
- **Admin Sign-In Email:** `amerhussine9@gmail.com` (Google Sign-In / Gmail)
- Configured in `AppCredits.SUPER_ADMIN_EMAIL`, `RolePermissions.effectiveRole(...)`, `FirestoreRepository`, `MainViewModel`, and `firestore.rules` (`isVerifiedAdminEmail()`).
- Standard Gmail accounts sign in cleanly without crashing as `GUEST` (pending admin activation) and can be promoted inside **الإعدادات والإدارة**.

### Verified Locally (`PASS`)
- `bash scripts/verify_manifest_exported.sh` — **PASS**
- `gradle :app:testDebugUnitTest :app:assembleDebug` — **BUILD SUCCESSFUL** (all unit & Robolectric tests in `V6RegressionTest` + debug APK build)
- `compile_applet` — **Build succeeded**
- `app/google-services.json` — Real Firebase project configured (`project_id: "gen-lang-client-0453109611"`, package `com.aistudio.alrifalmasry.krmxvp`, Android SHA-1 `d0228bbf05a5617ba46d1888bc51d14de97e0406` + Web client ID).
- Debug APK outputs (`31M`, SHA-256 `9206d5e9c7fa13ed5fe004f2e2377214871ada4e00f84b5b6b212afcae69e95e`):
  - `app-debug.apk`
  - `app/app-debug.apk`
  - `app/build/outputs/apk/debug/app-debug.apk`

### External Blocker Preventing Automated `git push` From Container
- **No `.git` repository or GitHub write credentials exist in this container** (`fatal: not a git repository`, no `gh`, SSH keys, or PAT).
- **Next action required by user:** Push changes to `https://github.com/enterproo1599/Amr` (`main`) via AI Studio **Settings -> Push to GitHub** (or local `git push`). `.github/workflows/build-apk.yml` is ready for automated CI build & APK Release publishing.
