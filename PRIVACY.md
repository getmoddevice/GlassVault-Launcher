# Privacy Policy — GlassVault Launcher

**Developer:** GETMODDEVICE — Md Jubair (ডেভেলপড বাই মোহাম্মদ জুবায়ের)  
**Effective Date:** December 25, 2026

## 1. 100% Offline & Zero Telemetry
GlassVault Launcher operates entirely on your device. It contains **no analytics SDKs, no ad networks, no remote telemetry, no paid cloud backends, and no Play Console billing dependencies**.

## 2. Encrypted Media Vault
- Vaulted photos, videos, and files are stored strictly inside app-private storage (`filesDir/vault_media/`) and encrypted with **AES-256-GCM** using keys backed by the Android Keystore (`KeyGenParameterSpec`).
- EXIF metadata (GPS coordinates, camera model, timestamps) is stripped prior to encryption where supported.
- Vault content is decrypted into app memory when needed; the app does not write plaintext temporary files to shared storage.
- Portable `.vault` files contain the vaulted media archive only (not app settings or the device Keystore key) and are encrypted with **PBKDF2-HMAC-SHA256 + AES-256-GCM** using a passphrase of at least 12 characters or the displayed Recovery Key.
- The Vault locks when the user leaves the launcher for Home/Recents; system document-picker operations are allowed to complete their result callbacks.

## 3. Recovery & Optional Hints
- Recovery Keys are generated locally via `SecureRandom` and stored solely as salted hashes.
- Optional Email/Phone hints stay in app-private local preferences. Recovery exports are encrypted media archives that you save to a location you choose; they do not restore launcher settings or the original device Keystore key. No SMS or SMTP service is used.

## 4. Camera & Sensor Usage
- **Accelerometer:** Used in-memory for 3D icon parallax and optional Flip-to-Lock. Listeners run only while the launcher is foregrounded and a relevant feature is enabled.
- **Camera:** CAMERA permission is requested when the flashlight control or the opt-in Intruder Selfie feature needs it. Front-camera capture is disabled by default; if enabled, one capture is attempted on the third consecutive failed Vault unlock and saved only in app-private encrypted storage using AES-256-GCM.

## 5. Non-Root App Hiding Transparency
On standard non-rooted Android devices, hiding an app removes it from GlassVault Launcher's Home Screen, App Drawer, and Search results. Android's OS continues to display installed packages in **System Settings → Apps**.
