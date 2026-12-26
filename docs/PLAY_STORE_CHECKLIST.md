# Google Play Store Readiness Checklist

## 1. Required Policy Declarations
- **`QUERY_ALL_PACKAGES`** (Core Functionality — Home Screen Launcher):
  - Justification: GlassVault Launcher is a full Android `HOME` replacement launcher (`android.intent.category.HOME`). Listing, searching, launching, grouping into folders, and hiding installed applications requires visibility into all launchable packages on the device.
- **Device Admin (`BIND_DEVICE_ADMIN`)**:
  - Policy declared: `force-lock` only (`res/xml/device_admin_policies.xml`).
  - Justification: Strictly optional, user-enabled toggle used exclusively to lock the screen on double-tap or lock-animation action.
- **Notification Access (`BIND_NOTIFICATION_LISTENER_SERVICE`)**:
  - Strictly optional, user-enabled in Android System Settings. Used only to display unread badge counts in RAM. No notification content is stored, indexed, or transmitted.
- **Zero Network / Data Safety**:
  - `android.permission.INTERNET` is **NOT declared** (enforced automatically by CI on both debug and release merged manifests).
  - Data Safety form: **No data collected, no data shared, no network transmission.**

## 2. Store Listing Graphic Assets (Owner Action Required)
- **App Icon**: `512 × 512 px` PNG (32-bit with alpha)
- **Feature Graphic**: `1024 × 500 px` PNG or JPEG (no transparency)
- **Phone Screenshots** (2–8 required): min `320 px`, max `3840 px`, recommended `1080 × 2400 px` (9:20) covering:
  1. Home screen with glass dock & widgets
  2. App drawer with A–Z scroll & universal search
  3. Glass Control Center
  4. Customization Studio (icon packs & wallpapers)
  5. Privacy Vault (hidden apps & streaming Media Vault)
- **Privacy Policy URL**: Host `PRIVACY.md` publicly (e.g., GitHub Pages or raw public repo URL).

## 3. Signing & Release Checklist
- Upload the signed **`.aab`** (`app-release.aab`) to Play Console Internal Testing first.
- Keep your upload keystore backed up securely in **two offline locations outside your phone**.
- Run physical-device QA (biometrics, OEM panels, widgets, launcher role, backup/restore) before promoting to Production.
