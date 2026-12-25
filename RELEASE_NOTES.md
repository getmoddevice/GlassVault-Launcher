# Release Notes — GlassVault Launcher v1.0.0

**Developer:** GETMODDEVICE — Md Jubair  
**ডেভেলপড বাই মোহাম্মদ জুবায়ের**

**Status: Pre-release draft — not published.**

## Highlights in v1.0.0
- **Bright 3D Glass Icons (Copyright-Free, Original-Matched):**
  - Procedural 3D glass pipeline hue-matched to original app `Drawable` / `AdaptiveIconDrawable`, with specular rim, inner bevel, soft drop shadow, and gyro/touch parallax tilt.
  - Multi-Color Icon Pack Switcher (`Vivid Glass`, `Obsidian Mono`, `Neon Rim`, `Pastel Frost`, `Adaptive Original`), local `appfilter.xml` support, and per-app override/disguise.
- **Multi-Color Glass Control Center:**
  - 6 live glass themes (`Aurora Cyan`, `Emerald Glass`, `Sunset Coral`, `Royal Violet`, `Obsidian Clear`, `Custom Accent`) and 3 layout presets (`Compact Grid`, `Sliders First`, `Capsule Dock`) with safe Android Settings/System fallbacks.
- **Dual Wallpaper, Clocks & Lock Animations:**
  - Independent Home & Lock wallpapers with gallery picker, auto-blur, and 5 procedural mesh generators.
  - 5 clock styles (`Glass Stacked`, `Minimal Pill`, `Analog Chrono`, `Editorial Split`, `Digital Matrix`) synced with Bangla/English date and accent color.
  - 4 hardware-accelerated lock animations (`CRT Off`, `Glass Blur Fade`, `Shutter Slide`, `Ripple Collapse`) plus `Reduced Motion` toggle.
- **Privacy Vault, Auth & Hardening:**
  - PIN, 3x3 Pattern, `BiometricPrompt` (auto-hidden when hardware is unsupported), and 5-attempt cooldown.
  - AES-256-GCM Media Vault with EXIF stripping, in-memory decryption without plaintext temporary files, and `.vault` export/import.
  - Local 24-character Recovery Key + optional local Email/Phone hint and a passphrase-encrypted media archive.
  - Hardening: `FLAG_SECURE`, Recent-apps blur veil, Flip-to-Lock sensor, opt-in Intruder Selfie, and transparent non-root app-hiding notice.
- **Localization & Build Hygiene:**
  - Full in-app `বাংলা` & `English` (`strings.xml`), `Dark Glass` / `Light` / `System` themes, R8/ProGuard minification, `arm64-v8a` ABI-split APKs, and SHA-256 checksums.
