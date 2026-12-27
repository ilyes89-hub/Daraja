# AGENTS.md — Daraja Repository Rules

Permanent rules for all edits in `ilyes89-hub/Daraja`:

## Identity, Build & Signing
- Keep `applicationId = "com.aistudio.daraja.pgrwbt"` in `app/build.gradle.kts`.
- Preserve the `ciRelease` signing config and AI Studio `release` / `debugConfig` signing configs in `app/build.gradle.kts`.
- Do not modify release signing secrets, `KEY_ALIAS`, or temporary keystore cleanup in `.github/workflows/build.yml`.
- Never commit `*.jks`, `*.keystore`, `*.apk`, `.env`, or `local.properties`.

## Security
- Never use `rememberSaveable` on passwords, PINs, or other secret credential inputs (use `remember` only).

## Features to Preserve
- ONOU meal booking `today+1..3` window.
- Meal Auto-Booking and its 5-minute retry behavior.
- `EncryptedAcademicCache` local encrypted caching.
- MyBus local bundled Leaflet 1.9.4 assets in `app/src/main/assets/leaflet/` (do not switch back to `unpkg.com`).
- 3D card faces (`OfficialCardFaces.kt`) and PDF generation features.
- `DarajaSlowNetworkLoader` without `"موجة الدرجات"` copy.
- Centered global language-switch popup overlay (`DarajaLanguageTransitionOverlay`).

## UI & Copy Constraints
- Do not re-add "Replay Splash Screen" or the developer name to Settings / About.
- Do not mention AI tools/models in `README.md` or release notes.
