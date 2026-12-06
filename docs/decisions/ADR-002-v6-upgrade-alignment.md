# ADR-002: Native Kotlin/Compose & Firebase Alignment for v6 Upgrade

## Status
Accepted (2026-12-06)

## Context
Master Build Prompt v6 lists research items referencing Flutter, Supabase, and HTML/JS conventions alongside core Android product requirements (`PROJECT: alrif-app`, `minSdk = 24`, Samsung Galaxy Tab A7 `SM-T505`, Kotlin/Compose APK, CrashGuard, Offline Guest Mode, Desert Road at Dawn UI, WIR/Sand-Cone/KMZ/DXF/WhatsApp/AI/Print).

Inspection of the existing repository confirms:
1. The project is a verified, compiled native **Android Kotlin + Jetpack Compose + Room + Firebase** application (`com.aistudio.alrifalmasry.krmxvp`).
2. Firebase project `gen-lang-client-0453109611` and Firestore database `ai-studio-android-af2361f9-a9ee-4a86-99af-ca56201b264c` are already provisioned with deployed zero-trust `firestore.rules`.

## Decision
- Retain native **Kotlin + Jetpack Compose + Material 3 + Room + Firebase Firestore + Credential Manager + Firebase AI Logic** rather than rewriting into Flutter or Supabase.
- Satisfy every functional, security, compatibility (`minSdk = 24`, universal ABIs), offline-first, real-time multi-device sync, guest isolation, crash recovery, GIS/KMZ/CAD/GPS, direct printing, voice-note-to-proposal, and CI/CD APK workflow requirement natively in Kotlin/Compose.
- Document real-time Web Portal parity note in `docs/HANDOFF.md` (same Firebase project & `firestore.rules` can drive a companion web view directly without schema changes).
