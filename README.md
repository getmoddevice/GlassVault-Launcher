# GlassVault Launcher

**GETMODDEVICE — Md Jubair**  
**ডেভেলপড বাই মোহাম্মদ জুবায়ের**

A 100% offline, privacy-first, procedural 3D Glass Android Home Launcher built with **Kotlin, Jetpack Compose, Material 3, Android Keystore AES-256-GCM**, and zero paid APIs or Play Console dependencies.

## Features
1. **Procedural 3D Glass Icons**
   - Procedural 3D glass pipeline extracting dominant hues from each installed app's `Drawable` / `AdaptiveIconDrawable`, rendering specular rim, inner bevel, soft drop shadow, and accelerometer/touch parallax tilt.
   - Multi-Color Icon Pack Switcher: `Vivid Glass`, `Obsidian Mono`, `Neon Rim`, `Pastel Frost`, `Adaptive Original`.
   - Local `appfilter.xml` icon pack mapping support + per-app rename, tint override, and disguise presets.
2. **Multi-Color Glass Control Center**
   - Live glass themes (`Aurora Cyan`, `Emerald Glass`, `Sunset Coral`, `Royal Violet`, `Obsidian Clear`, `Custom Accent`) + 3 presets (`Compact Grid`, `Sliders First`, `Capsule Dock`).
   - Uses Android API/Settings fallbacks for Wi-Fi, Bluetooth, Brightness, Volume, Flashlight, Rotation, DND, and Battery Saver where direct control is restricted by the OS or OEM.
3. **Dual Wallpaper, Clocks & Lock Animations**
   - Independent Home & Lock wallpapers (gallery picker, live auto-blur, and 5 procedural mesh generators).
   - 5 clock styles synced with Bangla/English localized dates and accent colors.
   - 4 hardware-accelerated lock animations (`CRT Off`, `Glass Blur Fade`, `Shutter Slide`, `Ripple Collapse`) + `Reduced Motion` toggle.
4. **Privacy Vault, Auth & Hardening**
   - PIN, 3x3 Pattern, `BiometricPrompt` (automatically hidden if unsupported), and 5-attempt cooldown shared by PIN, Pattern, and Recovery Key failures.
   - Encrypted Media Vault (`filesDir/vault_media/`, AES-256-GCM), EXIF stripping, in-memory decryption (no plaintext temporary files), and portable `.vault` export/import.
   - Local 24-character Recovery Key + optional local Email/Phone hint and a passphrase-encrypted media archive (no paid SMS/SMTP).
   - Hardening: `FLAG_SECURE`, Recent-apps privacy blur, auto-lock on Home/Recents, Flip-to-Lock, opt-in Intruder Selfie, and an honest UI disclosure regarding non-root Android app-hiding limitations.
5. **Localization & Themes**
   - Full in-app `বাংলা` & `English` switching (`res/values/strings.xml` & `res/values-bn/strings.xml`).
   - `Dark Glass`, `Light`, and `System` theme modes.

## Build, Test & Release Verification
**Release gate:** do not create or distribute a final release until the current branch passes CI and the debug build has been tested on real Android devices. The HTML preview is not a substitute for native-device QA. Signed release builds are manual and require all four signing secrets.

```bash
# Run JVM unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Build R8-minified ABI-split Release APKs (arm64-v8a + universal)
./gradlew assembleRelease

# Generate SHA-256 checksums
sha256sum app/build/outputs/apk/release/*.apk > SHA256SUMS.txt
```

## Interactive Web Preview
An interactive HTML5 preview mirroring every launcher, Control Center, Wallpaper/Clock/Lock Animation, Vault, and Localization flow lives at `web-preview/index.html`.
