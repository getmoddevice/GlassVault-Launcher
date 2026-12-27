# Changelog

## v1.1.0 — Hardening, Streaming Vault & Full Launcher Features
### CI & Repository
- Merged PR #7 (`chore(ci): Phase 1 wrapper cleanup and verification gate`).
- Fixed `Verification comment` workflow wrong `actions/download-artifact` SHA.
- Ensured `ci-result` artifact uploads even when `Verification summary` exits non-zero.
- Deduplicated `android-ci.yml` against `verify.yml`, added `concurrency` cancel-in-progress, and configured `v*` tag signed release with AAB, ABI splits (`arm64-v8a`, `armeabi-v7a`, universal), `apksigner --print-certs`, and GitHub Release publishing.

### P0 Fixes & Cleanup
- Added `Context.findFragmentActivity()` extension for reliable `BiometricPrompt` invocation.
- Scoped `FLAG_SECURE` strictly to the Privacy Vault screen (screenshots work on Home).
- Registered `LauncherApps.Callback` for live app install/update/remove refresh.
- Stopped optimistic Control Center tile flips; refreshed real system states on `onResume()`.
- Hardened `AppWidgetHost` bind/reject/delete/resize handling and WallpaperManager downsampling.
- Upgraded `IntruderSelfieCapture` to modern Camera2 `SessionConfiguration` (API 28+) with timeout guard.
- Removed duplicate `createConfigurationContext` locale override in favor of `AppCompatDelegate.setApplicationLocales`.
- Removed invalid `FLASHLIGHT` permission, replaced `material-icons-extended` with `material-icons-core` + lightweight `GlassIcons`, replaced 220 KB PNG adaptive launcher icons with crisp vector drawables, deduplicated `appfilter.xml`, and localized all ViewModel status messages (EN + BN parity).
- Hardened `AppFilterParser` against XXE and oversized XML imports.

### Architecture, Vault Crypto & Features
- Added `kotlinx.serialization` for DataStore models and full encrypted launcher backups (backward-compatible with v1.0.0 JSON keys).
- Added lightweight SQLite `LauncherLocalDatabase` for folders and recent launches.
- Upgraded `VaultCryptoEngine` & `MediaVaultRepository` to streaming chunked AES-256-GCM (`GVS2`/`GVP2` ZIP archives) with AAD chunk ordering/finality checks, password/key clearing, atomic index writes, strict ID validation, partial import rollback, decoy vault mode, and v1.0.0 backward compatibility.
- Added home folders (create/rename/delete), long-press app actions (`App Info`, `Uninstall`, `Pin to Dock`, shortcuts), universal fuzzy search, All/Recent/Work drawer tabs, A–Z fast scroll, optional unread notification badges (`GlassNotificationListener`), double-tap to lock, first-run onboarding wizard, and encrypted launcher backup/restore.
- Expanded R8/ProGuard rules, unit tests, and Play Store / signing documentation.

## v1.0.0 — Initial Release
- Offline-only Material You + Glass launcher with Privacy Vault, Control Center, Studio, and EN/BN localization.
