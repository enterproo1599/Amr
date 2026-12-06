# MASTER_SPEC — "الريف المصرى" (Al-Rif Al-Masry Field QC & GIS)

- **Project Code:** `alrif-app`
- **Android Application ID:** `com.aistudio.alrifalmasry.krmxvp` (Namespace: `com.example`)
- **Brand Name:** الريف المصرى
- **Client:** شركة تنمية الريف المصري الجديد
- **Supervision:** مكتب أ.د/ حسن مهدي للاستشارات الهندسية (مكتب د/ حسن مهدي)
- **Creator & Super Admin:** م/ عمرو حسين عيسى (`01032258579` / `amerhussine9@gmail.com`)

---

## 1. Ground-Truth Engineering Projects (Verified from Attached Executive Reports)
1. **P1 — مشروع مزرعتك في مصر (غرب غرب المنيا 154.5 كم):**
   - 46 road axes (`MR1`–`MR*`, `SR*`, `LINK*`) with WGS84 & UTM 36N (`EPSG:32636`) geometry and 778 delivery sections bundled in `app/src/main/assets/base_data.json`.
   - Contractors breakdown (`153.5 km` tabulated): ام تي ناشيونال، الخليج، الأندلس، الأندلس 2، الفرماوي، الفرماوي 2، فادماك.
2. **P2 — مشروع المجمع الخدمي الصناعي (7 كم بغرب غرب المنيا):**
   - 6.73 km tabulated across الفتح (2.2 كم)، سيفن ستار (2.4 كم)، المصرية (2.2 كم).
3. **BASINS — أحواض التجميع (6000 م³ و 1000 م³):**
   - 32 basins (6000 m³) and 192 basins (1000 m³) across العلا، الخليج، جمعة بدر، سيفن ستار.
4. **Custom Imported Projects:** Supports creating/importing new projects via `.kmz` / `.kml`, `.dxf`, `.csv`, or WhatsApp structured messages.

---

## 2. Architecture Stack (ADR-001 & ADR-002)
- **UI:** Native Kotlin + Jetpack Compose + Material 3, RTL Arabic primary (`ar`) + English (`en`), `Cairo`, `IBM Plex Sans Arabic`, and `Aref Ruqaa` (creator signature calligraphy) bundled locally in `res/font/`.
- **Local-First Store:** Room SQLite (`al_rif_al_masry_qc.db`) + Jetpack DataStore (`al_rif_settings`) + offline `SyncOutboxEntity` queue with deterministic interval deduplication (`dedupeKey`).
- **Cloud Backend & Auth:** Firebase Authentication (Google Sign-In via Jetpack Credential Manager `GetSignInWithGoogleOption`), Cloud Firestore (`ai-studio-android-af2361f9-a9ee-4a86-99af-ca56201b264c`) with zero-trust `firestore.rules`, Firebase App Check (`ConfigureAppCheck`), and Firebase AI Logic (`Firebase.ai`: `gemini-4-hydrogen` + `gemini-3.5-flash-lite` fallback) for field Q&A and voice-note structured proposals.
- **Guest Mode Isolation:** Strict offline-capable `GUEST` sandbox rendered from anonymized `SampleGuestData`—zero Firestore queries, zero contractor names, zero WIR details, zero financial figures, zero lab records, and zero write controls.
- **Default Engineering Tolerances (`DEFAULT – verify against project specification`):**
  - Subgrade / Subbase Compaction Minimum: `95.0%` (Admin-configurable)
  - Station Level Elevation Tolerance: `±20.0 mm` (Admin-configurable)
  - GIS Alignment Length Reconciliation Tolerance: `±0.5%` (Admin-configurable)
