# REQ.md — Requirements Registry ("الريف المصرى")

Status Key: `[DONE]` = Implemented & Locally Verified | `[DONE-STATIC / DEVICE-UNVERIFIED]` = Built & verified statically/unit-tested; hardware run pending user device | `[WIP]` = Scheduled

## P0 — Hotfixes, Compatibility & Security
- **REQ-P0-01** `[DONE]` Set `minSdk = 24`, universal ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), no Arabic resource stripping, `app-debug.apk` auto-copied to project root after `assembleDebug`.
- **REQ-P0-02** `[DONE]` Harden `AndroidManifest.xml`: explicit `android:exported` on all components, `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`, verified with `verify_manifest_exported.sh`, `aapt2`, and `apksigner`.
- **REQ-P0-03** `[DONE]` Native uncaught exception handler (`CrashGuard`) persisting sanitized crash notes (zero PII/tokens) with boot-loop breaker & Arabic/English Crash Recovery screen (`إعادة المحاولة`, `الدخول كضيف`, `نسخ تقرير الخطأ`).
- **REQ-P0-04** `[DONE]` Back-navigation exit confirmation dialog (`هل تريد الخروج من التطبيق؟`) on Login and Home root + `try/catch` DataStore/asset hydration fallbacks.
- **REQ-P0-05** `[DONE]` Offline-capable Read-Only Guest Mode (`دخول كضيف (عرض فقط)`) entering immediately with zero network calls, persistent `"وضع العرض فقط (ضيف)"` banner, `"تسجيل الدخول"` action, strict isolation from contractor/financial/WIR/lab/photo/admin data, and ephemeral session cleared on exit.
- **REQ-P0-06** `[DONE]` GitHub Actions APK workflow (`.github/workflows/build-apk.yml`) with JDK 17, Gradle cache, manifest `exported` audit, unit tests, `assembleDebug`, artifact upload, and `.gitignore` secret/APK/large-file hygiene (live remote push `UNVERIFIED` pending user repo URL).

## S1–S3 — Visual System, Splash, Login, Roles & Settings
- **REQ-UI-01** `[DONE]` "Desert Road at Dawn" themes: Day (`#FAF7F0` / `#0F172A`), Night (`#0B1220` / `#121B2E` / `#E3B04B` / `#2FC7B8`), Sunlight High-Contrast (`#FFFFFF` / `#000000` / `#003399`, `2dp` borders, zero gradients/alpha, `>= 7:1`).
- **REQ-UI-02** `[DONE]` Bundled `Aref Ruqaa` font strictly for creator signature (`إنشاء م/ عمرو حسين عيسى`), `Cairo` + `IBM Plex Sans Arabic` with `tabular-nums` & `\u2066...\u2069` BIDI isolates.
- **REQ-UI-03** `[DONE]` Minimal high-craft Splash (brand mark + office credit + gold calligraphy creator signature), respecting `reduceMotion` and Settings toggle.
- **REQ-UI-04** `[DONE]` Responsive Phone (`imePadding`) & Tablet (`>= 600dp` RTL split) Login screen with quick theme & language toggles, Google Sign-In (`CredentialManager`), Guest CTA, Pending Account Request flow, and Forgot-Password / Account help sheet.
- **REQ-UI-05** `[DONE]` User-defined PIN / Biometric-fallback App Lock (`>= 48dp` keypad, salted SHA-256 hash, zero hardcoded PIN) + Reduce Motion toggle + Font Scale (`100%–200%`) + First-time Onboarding + In-app Styleguide.
- **REQ-UI-06** `[DONE]` Role-based UI & Firestore RLS guards for `SUPER_ADMIN`, `PROJECT_SUPERVISOR`, `CONSULTANT_ENGINEER`, `SURVEY_CONSULTANT`, `OWNER_ENGINEER`, `CONTRACTOR` (company-isolated), and `GUEST`.

## S4–S7 — Field Workflows, GIS/KMZ/CAD, Ingestion, Print & AI
- **REQ-FLD-01** `[DONE]` Dashboard project selector + **Project Completeness Checklist** & missing-data alerts.
- **REQ-FLD-02** `[DONE]` Interactive Vector GIS Map with KMZ/KML/DXF/CSV file picker (`OpenDocument`), preserved attributes, color + geometric shape markers (sunlight/colorblind-safe), search, GPS/level check (`±20 mm DEFAULT`).
- **REQ-FLD-03** `[DONE]` Deduplicated WhatsApp & CSV/Excel delivery ingestion + structured WhatsApp export (deterministic SHA-256 IDs preventing duplicate records).
- **REQ-FLD-04** `[DONE]` Direct Android PrintManager WIR & Executive Summary PDF printing with paper size, orientation, copies, and margin presets.
- **REQ-FLD-05** `[DONE]` Voice-note / dictation to structured improvement proposal workflow (`Firebase.ai` + Room v2 `LocalProposalEntity` + Admin approval queue) & Admin app display-name / role customization.
