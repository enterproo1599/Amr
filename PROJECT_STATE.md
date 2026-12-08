# PROJECT_STATE — الريف المصرى (Al-Rif Al-Masry)

## Status: GMAIL REMOVED; OFFLINE ACCESS CODES, TESTS & DEBUG APK VERIFIED

### Built-In Access Codes (No Gmail / No Google Sign-In Required)
- **Super Admin (مدير النظام الأعلى):** `AMR-2026`
- **Consultant Engineer (مهندس الاستشاري):** `CONS-2026`
- **Survey Consultant (استشاري المساحة):** `SURV-2026`
- **Owner Engineer (مهندس المالك):** `OWNER-2026`
- **Contractors (مقاولي الشركات):** `KH-2026` (الخليج), `AN-2026` (الأندلس), `FR-2026` (الفرماوي), `FD-2026` (فادماك), `FT-2026` (الفتح), `SS-2026` (سيفن ستار), `OL-2026` (العلا), `GM-2026` (جمعة بدر)
- Enter any code on the Login Screen (`AuthGateScreen`) OR inside **المزيد ← الإعدادات والإدارة ← تبديل الصلاحية / إدارة أكواد الدخول**. Super Admin (`AMR-2026`) can create, copy, toggle, or delete custom codes inside the app.

### Verified Locally (`PASS`)
- `bash scripts/verify_manifest_exported.sh` — **PASS**
- `gradle :app:testDebugUnitTest :app:assembleDebug` — **BUILD SUCCESSFUL** (19/19 unit & Robolectric tests passing)
- `compile_applet` — **Build succeeded**
- Debug APK outputs (`31,470,527` bytes, SHA-256 `8b118d867a734d6c13128341de9769f373cb29e93af8e691082d9b48a691bfe9`):
  - `app-debug.apk`
  - `app/app-debug.apk`
  - `docs/evidence/build/app-debug.apk`
  - `app/build/outputs/apk/debug/app-debug.apk`
