# Privacy Policy — GlassVault Launcher

**Developer:** GETMODDEVICE — Md Jubair (ডেভেলপড বাই মোহাম্মদ জুবায়ের)  
**Effective Date:** December 25, 2026

## 1. 100% Offline & Zero Telemetry
GlassVault Launcher operates entirely on your device. It contains **no analytics SDKs, no ad networks, no remote telemetry, no paid cloud backends, and no Play Console billing dependencies**.

## 2. Encrypted Media Vault
- Vaulted photos, videos, and files are stored strictly inside app-private storage (`filesDir/vault_media/`) and encrypted with **AES-256-GCM** using keys backed by the Android Keystore (`KeyGenParameterSpec`).
- EXIF metadata (GPS coordinates, camera model, timestamps) is stripped prior to encryption where supported.
- Decryption streams directly into memory without writing plaintext temporary files to shared storage.
- Portable `.vault` export files are encrypted with **PBKDF2-HMAC-SHA256 + AES-256-GCM** using your chosen passphrase or Recovery Key.

## 3. Recovery & Optional Hints
- Recovery Keys are generated locally via `SecureRandom` and stored solely as salted hashes.
- Optional Email/Phone hints and encrypted backups remain 100% local files you control — zero paid SMS or SMTP services are used.

## 4. Camera & Sensor Usage
- **Gyroscope / Accelerometer:** Used exclusively in-memory for 3D icon parallax tilt and optional Flip-to-Lock Vault protection.
- **Front Camera (Opt-in Intruder Selfie):** Disabled by default. Only requested if you explicitly opt in, and captures are saved strictly inside app-private encrypted storage after 3+ failed unlock attempts.

## 5. Non-Root App Hiding Transparency
On standard non-rooted Android devices, hiding an app removes it from GlassVault Launcher's Home Screen, App Drawer, and Search results. Android's OS continues to display installed packages in **System Settings → Apps**.
