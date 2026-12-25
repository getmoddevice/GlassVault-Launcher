# GlassVault Launcher — Master Handoff Blueprint & Work History

**Project Path:** `/data/user/0/ai.antigem/files/home/projects/glassvault-launcher`  
**Package / App ID:** `com.getmoddevice.glassvaultlauncher`  
**Identity Lock:** `GETMODDEVICE — Md Jubair` | `ডেভেলপড বাই মোহাম্মদ জুবায়ের`  
**Last Updated:** 2026-12-25 — **READY_FOR_USER_RELEASE_DECISION (all local builds/signing/tests passed)**

---

## 1) Exact status (verified)

### Completed / passing
- **Source complete:** Kotlin + Jetpack Compose + Material 3 + Clean Architecture + DataStore + BiometricPrompt + ExifInterface + AES-256-GCM + PBKDF2-HMAC-SHA256 + `en`/`bn` strings + GitHub Actions CI/CD + docs (`README.md`, `RELEASE_NOTES.md`, `PRIVACY.md`, `LICENSE`).
- **JVM unit tests PASSED (7/7, 0 failures):** `:app:testDebugUnitTest` BUILD SUCCESSFUL (2026-12-25 04:33).
  - `com.getmoddevice.glassvaultlauncher.GlassIconAndAppFilterTest`
  - `com.getmoddevice.glassvaultlauncher.VaultCryptoEngineTest`
  - Test results: `app/build/test-results/testDebugUnitTest/TEST-*.xml`
- **Release compile/lint passed before stall:** `compileReleaseKotlin` and `lintVitalRelease` completed in the release run (seen in background task `task-233` log) before R8.
- **Web preview verified (browser_mcp, mobile WebView):** all key flows passed (icon packs/appfilter parsing, parallax tilt, Home/Lock dual wallpapers+blur, 5 clock styles, 4 lock animations + Reduced Motion, Control Center themes/accent/layouts/tiles, app override/disguise + drawer search, Vault PIN/Pattern/Biometric/auto-hide/5-attempt cooldown/Recovery Key/Media decrypt/Intruder Selfie/Recents blur/Flip-to-Lock, Bangla/English, Dark/Light, GETMODDEVICE attribution). `consoleErrorCount: 0`, `networkErrorCount: 0`.
- **Hygiene:** no TODO/FIXME/PLACEHOLDER markers; no Play Console / paid billing dependencies.

### Completed after handoff (2026-12-25)
- **Signing keystore created & integrated:** `signing/glassvault-release.jks` (PKCS12, RSA-2048, alias `glassvault`, SHA256 cert `c271b3f94e9c0ad8084ba822e442f4c19b4c1dbdd66eee1372261c9b132cce43`), configured via `keystore.properties` + `app/build.gradle.kts`; both gitignored.
- **Phone-storage backup:** `/sdcard/GlassVaultLauncher-signing/` (`glassvault-release.jks`, `keystore.properties.txt`, `SIGNING_BACKUP_README.txt`).
- **`:app:assembleDebug` BUILD SUCCESSFUL (5m54s).**
- **`:app:assembleRelease` BUILD SUCCESSFUL (10m14s, minify/shrink enabled)** with `--no-daemon --max-workers=1 -Dorg.gradle.jvmargs="-Xmx1792m -XX:MaxMetaspaceSize=640m"`.
- **Release APKs verified with apksigner:** v2 signature `Verifies`, signer DN `CN=Md Jubair, OU=GETMODDEVICE, O=GETMODDEVICE, L=Dhaka, ST=Dhaka, C=BD`.
- **Final artifacts + checksums:** `release-apks/` with 4 APKs + `SHA256SUMS.txt`.

---

## 2) Where it got stuck (exact bottleneck)

- **Stuck task (resolved on retry):** `:app:minifyReleaseWithR8` during earlier `./gradlew :app:assembleRelease ...` (background task `task-233`, started 2026-12-25 ~04:39). Raised metaspace (`640m`) + `--no-daemon --max-workers=1` succeeded on 2026-12-25 05:38.
- **Observed symptom:** build progressed through Kotlin compile/merge/lint stages, then made no further progress for >6 minutes at R8; task was cancelled (`04:46`).
- **Gradle warning seen:** `The Daemon will expire after the build after running out of JVM Metaspace. The project memory settings are likely not configured or are configured to an insufficient value.`
- **Device memory at the time (`free -m`):** total `5628 MB`, used `3619 MB`, free `422 MB`, available `2008 MB`, swap total `3071 MB`, swap used `2827 MB` (heavy swap pressure).
- **Root cause:** R8 release minify/shrink is memory-intensive on this low-RAM phone (Compose/Material class graph + limited available RAM + swap thrashing). This is an environment/resource bottleneck, not a Kotlin/test/compile error.

### Config/state notes (verified)
- `gradle.properties`: `org.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8` (metaspace already raised from 384m).
- `app/build.gradle.kts`: uses `androidx.compose.material:material-icons-core` (no `material-icons-extended` dependency). 
- `JAVA_HOME=/data/data/com.termux/files/usr/lib/jvm/java-21-openjdk`, `ANDROID_HOME=/data/user/0/ai.antigem/files/home/.android-sdk`, ARM64 `aapt2` override: `/data/user/0/ai.antigem/files/usr/bin/aapt2`.

---

## 3) Exact next steps for the next model (copy/paste)

Run from project root:

```bash
cd /data/user/0/ai.antigem/files/home/projects/glassvault-launcher
export JAVA_HOME=/data/data/com.termux/files/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME=/data/user/0/ai.antigem/files/home/.android-sdk
export PATH=$JAVA_HOME/bin:$PATH

# 1) Sanity: tests (re-run after any code change)
./gradlew :app:testDebugUnitTest --no-daemon --max-workers=1 -Pandroid.aapt2FromMavenOverride=/data/user/0/ai.antigem/files/usr/bin/aapt2 --console=plain

# 2) Build debug APK
./gradlew :app:assembleDebug --no-daemon --max-workers=1 -Pandroid.aapt2FromMavenOverride=/data/user/0/ai.antigem/files/usr/bin/aapt2 --console=plain

# 3) Build release APK (constrained to reduce R8 memory pressure)
./gradlew --stop
./gradlew :app:assembleRelease --no-daemon --max-workers=1 -Dorg.gradle.jvmargs="-Xmx1792m -XX:MaxMetaspaceSize=640m" -Pandroid.aapt2FromMavenOverride=/data/user/0/ai.antigem/files/usr/bin/aapt2 --console=plain

# 4) Collect APKs + checksums
mkdir -p release-apks
cp -f app/build/outputs/apk/debug/app-debug.apk release-apks/
cp -f app/build/outputs/apk/release/app-release.apk release-apks/
cd release-apks && sha256sum app-debug.apk app-release.apk > SHA256SUMS.txt && cat SHA256SUMS.txt
```

If R8 still stalls on this same phone:
- Stop Gradle daemons (`./gradlew --stop`), close other heavy apps, ensure free RAM/swap, retry step 3.
- If still constrained, build the **release** APK on a machine with >=8GB RAM using the same repo + the same keystore env vars (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Do **not** disable `minify`/`shrinkResources` unless the user explicitly accepts that tradeoff.
- Do **not** publish/tag to Play/GitHub release without explicit user approval.

---

## 4) Key file map

- `app/src/main/java/com/getmoddevice/glassvaultlauncher/` — app entry, domain, data, system, UI, vault.
- `app/src/main/res/xml/appfilter.xml` — icon-pack mapping/filter.
- `app/src/main/res/values/strings.xml`, `app/src/main/res/values-bn/strings.xml` — EN/BN.
- `app/src/test/java/com/getmoddevice/glassvaultlauncher/` — unit tests (crypto + icon/appfilter).
- `web-preview/` — browser-verifiable UI preview.
- `.github/workflows/android-ci.yml` — CI.
- `RELEASE_NOTES.md`, `README.md`, `PRIVACY.md`, `LICENSE` — docs.

---

## 5) Chronological work history (this effort)

1. Inspected workspace and Termux Android SDK (`android-35`, build-tools `35.0.0`, ARM64 `aapt2`, Gradle 8.10.2, cached deps).
2. Created full Android project at `projects/glassvault-launcher` (Gradle config, manifest, resources, Kotlin source, tests, CI, docs).
3. Built `web-preview/` mirroring launcher flows and verified interactively via `browser_mcp` (0 console errors, 0 network errors).
4. Fixed build/test issues found during validation (version catalog plugin aliases, appfilter XML loading via resources, pure-JVM color math in icon engine, Base64/JVM-safe crypto test compatibility, icon imports) and got `testDebugUnitTest` to PASS (7/7).
5. Started `assembleRelease`; compile/lint passed but R8 minify stalled on low-RAM device (metaspace warning + swap pressure). Cancelled stuck build and documented blocker.
6. Confirmed no APK artifacts were produced; prepared this handoff.

---

## 6) Suggested first prompt for the next model

```text
Read /data/user/0/ai.antigem/files/home/projects/glassvault-launcher/HANDOFF_BLUEPRINT.md fully. Then finish the pending builds on this device: run :app:testDebugUnitTest (if needed), :app:assembleDebug, and :app:assembleRelease using --no-daemon --max-workers=1 and the Termux aapt2 override. If R8 stalls, retry after ./gradlew --stop and report the exact failing/stalling task with evidence; do not disable minify/shrink unless I explicitly accept. When builds succeed, copy APKs to release-apks/ and generate SHA256SUMS.txt. Report final APK paths, sizes, SHA256, and test result. Do NOT publish or tag any release.
```
