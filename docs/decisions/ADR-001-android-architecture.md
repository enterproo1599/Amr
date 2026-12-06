# ADR-001: Native Android Kotlin + Jetpack Compose + Room + Firebase Architecture

## Status
Accepted (2026-12-06)

## Context
The target environment is an Android Kotlin / Jetpack Compose runtime (`com.aistudio.alrifalmasry.krmxvp`, minSdk 24, targetSdk 36) with Firebase Firestore, Firebase Auth (Google Sign-In via Jetpack Credential Manager), Firebase AI Logic (`Firebase.ai`), and Room SQLite pre-configured.

## Decision
1. **UI & Platform**: Implement natively in Kotlin + Jetpack Compose with Material 3, RTL-first Arabic layout (with English toggle), bundled Cairo & IBM Plex Sans Arabic fonts, and three field themes (Day, Night, Sunlight High-Contrast).
2. **Offline-First & Cloud Sync**: Use **Room** (SQLite) as the local offline-first store for the bundled Minya road network geometry, WIR offline drafts, sand-cone calibrations/tests, station sheets, and an outbox sync queue (`SyncOutboxEntity`), synchronized with **Firebase Firestore** (using the provisioned enterprise database ID) whenever authenticated & online.
3. **Security & Isolation**: Enforce zero-trust `firestore.rules` with `userId` / `memberUids` isolation, `isValid*` schema validation helpers, server timestamps (`FieldValue.serverTimestamp()`), and Google Sign-In via `CredentialManager`.
4. **AI Copilot**: Use Firebase AI Logic (`gemini-4-hydrogen` with `ThinkingLevel.LOW` + `gemini-3.5-flash-lite` failover) behind an Admin feature flag (OFF by default), configured with App Check in `MainActivity.onCreate()`.
5. **GIS & Survey**: Implement WGS84 <-> UTM 36N (EPSG:32636) & Egypt 1907 belts coordinate projection, stationing (`K+MMM`) with Unicode LTR isolates (`\u2066...\u2069`), interactive pan/zoom/tap Canvas map with 46 Minya roads + station markers + GPS locator, KMZ/KML/CSV/DXF/WhatsApp text parsing, and Android PrintManager A4 RTL WIR PDF generation with QR verification payload & SHA-256 hash.
