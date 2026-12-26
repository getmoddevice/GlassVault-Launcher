# Signing & Release Guide

GlassVault Launcher never commits keystores, passwords, or signing properties to Git.

## Required GitHub Repository Secrets
Configure under **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64` — base64-encoded release `.jks` keystore (`base64 -w0 release.jks`)
- `STORE_PASSWORD` — keystore password
- `KEY_ALIAS` — key alias (must match existing release key for updates; do NOT change `applicationId` or alias)
- `KEY_PASSWORD` — private key password

## Triggering a Signed Release
Push a version tag matching `v*`:
```bash
git tag v1.1.0
git push origin v1.1.0
```
The `Release Artifacts & Signed Release` workflow (`.github/workflows/android-ci.yml`) will:
1. Run `testDebugUnitTest`, `assembleRelease`, and `bundleRelease` (ABI splits: `arm64-v8a`, `armeabi-v7a`, universal + Play Store `.aab`).
2. Verify the merged release manifest contains zero `android.permission.INTERNET` declaration.
3. Verify APK signatures with `apksigner verify --verbose --print-certs`.
4. Generate `SHA256SUMS.txt` and publish all artifacts to a GitHub Release.
5. Delete the temporary keystore file unconditionally (`if: always()`).

> **Important**: Never lose your release keystore. Back it up in encrypted offline storage outside your phone.
