# GlassVault Launcher

> **Beta.** The vault has not had an independent security review yet. Keep another copy of anything important.

GETMODDEVICE — Md Jubair
ডেভেলপড বাই মোহাম্মদ জুবায়ের

GlassVault Launcher is an offline Android home launcher with a private media vault, built with Kotlin, Jetpack Compose, Material 3, and Android Keystore AES-256-GCM. It declares no `INTERNET` permission and uses no analytics, ad SDKs, or remote services.

## Current Capabilities

- Home screen with an `AppWidgetHost` canvas, 4-slot dock, and vertical or horizontal app drawer.
- App icon styling with 5 procedural palettes (`Vivid Glass`, `Obsidian Mono`, `Neon Rim`, `Pastel Frost`, `Adaptive Original`), local `appfilter.xml` import, and per-app label, tint, or disguise overrides.
- Control Center with accent themes, layout presets, flashlight toggle, media volume slider, and shortcuts to Android settings panels for Wi-Fi, Bluetooth, mobile data, DND, battery saver, and hotspot.
- In-launcher backgrounds (gallery picker or 5 procedural gradient meshes with blur), 5 clock styles, and 4 in-launcher lock preview animations with a Reduced Motion option.
- Privacy Vault (Beta): PIN, 3x3 pattern, or biometric prompt gate; 5-attempt 30-second cooldown; app-private media storage (`filesDir/vault_media/`) encrypted with Android Keystore AES-256-GCM; EXIF stripping on imported images; `.vault` archive export/import; local recovery key display; `FLAG_SECURE`, recents privacy veil, flip-to-lock, and opt-in intruder selfie.
- English and Bangla (`বাংলা`) localization and Dark Glass, Light, or System theme modes.

## Known Limitations

- Non-root app hiding removes apps only from GlassVault Launcher (home, drawer, search). System Settings and Play Store still list installed packages.
- Lock screen wallpapers and animations are in-launcher previews. A third-party launcher cannot replace the Android system lock screen.
- Media imports and newly created `.vault` archives use chunked encrypted streams to limit peak memory use; images are decoded and re-encoded in memory to strip metadata. Legacy v1.0.0 `.vault` archives remain importable, but legacy import temporarily buffers its JSON/Base64 payload.
- Recovery key export currently writes a local file with the optional hint and verification suffix; full vault key recovery is not yet implemented.
- `QUERY_ALL_PACKAGES` is declared solely so the launcher can list installed launchable apps in the drawer, dock picker, and hidden-apps list on-device.

## Build and Test

Requires JDK 17 and Android SDK Platform 35 (minSdk 26, targetSdk 35).

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

## Contributing, Security, and Trademarks

- [CONTRIBUTING.md](CONTRIBUTING.md)
- [SECURITY.md](SECURITY.md)
- [TRADEMARKS.md](TRADEMARKS.md)
- [PRIVACY.md](PRIVACY.md)
- [Vault archive format](docs/VAULT_ARCHIVE_FORMAT.md)
- [LICENSE](LICENSE)
