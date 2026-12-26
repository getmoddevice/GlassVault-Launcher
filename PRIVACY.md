# Privacy Policy — GlassVault Launcher

Developer: GETMODDEVICE — Md Jubair (ডেভেলপড বাই মোহাম্মদ জুবায়ের)
Effective date: December 25, 2026

## Data Handling

GlassVault Launcher runs on the device. The manifest declares no `INTERNET` permission, and the app includes no analytics SDKs, ad networks, remote telemetry, or cloud sync. CI fails if the merged manifest contains `android.permission.INTERNET`.

The app reads the list of installed launchable packages to populate the home screen, dock picker, app drawer, and search. `QUERY_ALL_PACKAGES` is declared for that purpose. App labels and icons stay on the device; they are not sent anywhere.

Preferences, app overrides, and hidden-app settings are stored in app-private DataStore. The media vault stores files in `filesDir/vault_media/` encrypted with AES-256-GCM using a key backed by Android Keystore. Imported images are stripped of EXIF metadata for JPEG, PNG, and WebP where supported; other formats are stored unchanged. Media import and `.vault` archive export currently buffer file bytes in memory and do not write decrypted temporary files to shared storage.

The optional recovery key is generated locally with `SecureRandom` and shown to the user once. Recovery backups are local files chosen by the user through the system file picker; the app does not transmit or host them. An optional contact hint is stored locally.

## Device Access

- Gyroscope and accelerometer: used in memory for icon parallax and optional flip-to-lock.
- Front camera: opt-in intruder selfie, off by default. When enabled, a capture is taken after repeated failed unlock attempts and kept inside app-private storage.
- Biometrics: `BiometricPrompt` is used only to unlock the vault when the device supports it.
- Flashlight, Wi-Fi, Bluetooth, volume, brightness, rotation, DND, and battery saver: controlled through Android system APIs or settings panels. `ACCESS_WIFI_STATE` and `ACCESS_NETWORK_STATE` are used to read tile state only.

## App Hiding

On a non-rooted Android device, hiding an app removes it from GlassVault Launcher's home screen, drawer, and search. Android System Settings and the app store still list installed packages.

## Lock Screen & Device Admin

GlassVault Launcher offers an in-app **Lock Animation Preview** and optional **Device Admin** (`DevicePolicyManager.lockNow()`) so double-tap can truly lock the screen. Users can also apply built-in or gallery wallpapers to the system Lock Screen via `WallpaperManager.FLAG_LOCK`. On non-rooted Android devices, launchers cannot replace the OEM biometric/PIN keyguard itself.

## Backups

`allowBackup="false"` and `fullBackupContent="false"` are set, and `data_extraction_rules.xml` excludes app data from cloud and device-to-device backup. On Android 12 and later, the system may still transfer app data between devices during setup; see the repository README for current limits.
