# Release Notes — GlassVault Launcher (Beta)

> **Beta.** The vault has not had an independent security review yet. Keep another copy of anything important.

Developer: GETMODDEVICE — Md Jubair
ডেভেলপড বাই মোহাম্মদ জুবায়ের

## Summary of Current State

- Home launcher with `AppWidgetHost` placement, 4-slot dock, and vertical/horizontal app drawer.
- Five procedural icon palettes, local `appfilter.xml` parsing, and per-app label/hue/disguise overrides.
- Control Center with theme accents, layout presets, flashlight toggle, media volume slider, and system panel shortcuts.
- Dual in-launcher background meshes/wallpapers, 5 clock styles, and 4 in-launcher lock preview animations.
- Privacy Vault (Beta) with PIN/pattern/biometric gate, 5-attempt cooldown, Android Keystore AES-256-GCM file encryption in `filesDir/vault_media/`, `.vault` archive export/import, and local recovery key generation.
- English and Bangla (`res/values/strings.xml` and `res/values-bn/strings.xml`) UI localization.

## Notes

- CI builds debug APKs for verification. Final signed releases are gated on physical-device testing and maintainer approval.
- See [README.md](README.md) for current limitations regarding large media buffering, non-root app hiding, and in-launcher lock previews.
