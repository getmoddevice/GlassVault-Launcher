# GlassVault Launcher — Physical Device QA Checklist

**Status:** Required before any final release. The HTML preview and GitHub CI do not replace this checklist.

## Test device record

| Field | Value |
|---|---|
| Device manufacturer / model | |
| Android version / API level | |
| OEM skin / build number | |
| GlassVault version / commit SHA | |
| Test date | |
| Tester | |

Test at least one primary target device and, where available, one older supported Android version (minSdk 26). Record PASS, FAIL, BLOCKED, or NOT APPLICABLE. Attach a screen recording, screenshot, logcat excerpt, or exact reproduction steps for every failure.

## A. Install, launcher role, and navigation

- [ ] Install the latest CI **debug** APK; verify install/upgrade succeeds without clearing app data.
- [ ] Set GlassVault as the default Home app; press Home and confirm the launcher appears.
- [ ] Force-stop and cold-start; confirm no crash, blank screen, or ANR.
- [ ] Open Drawer, search installed apps, launch apps, rename an app, apply an icon override, and hide/unhide an app.
- [ ] Install a new app and uninstall an existing app; return to GlassVault and verify the app list refreshes.
- [ ] Test Back from Drawer, Studio, Control Center, Settings, and Vault; confirm it returns to Home without unexpected exit or stale screen.
- [ ] Test dock fallback actions when default dialer, messages, browser, or camera apps are unavailable.

## B. Widgets and Home layout

- [ ] Add a widget that requires no bind permission.
- [ ] Add a widget that requires bind permission and complete the system prompt.
- [ ] Cancel the widget picker; verify no orphan widget ID or phantom card remains.
- [ ] Cancel widget bind permission; verify the allocated ID is released.
- [ ] Remove a widget, restart the app, and verify the saved layout is correct.
- [ ] Background and foreground the launcher; verify widgets update and do not keep unnecessary host listeners active.

## C. Wallpaper, clocks, and motion

- [ ] Set separate Home and Lock wallpapers using the document picker.
- [ ] Force-stop/restart and reboot; verify persisted wallpaper access still works.
- [ ] Load a high-resolution wallpaper; verify no OOM, long freeze, or excessive memory growth.
- [ ] Change blur intensity, clock styles, mesh generators, lock animations, and Reduced Motion.
- [ ] Rotate the device and change system font/display size; verify no clipped or inaccessible controls.
- [ ] Enable/disable accelerometer parallax and verify sensor sampling stops when the feature is off or the app is backgrounded.

## D. Control Center and Android permissions

- [ ] Change brightness before granting WRITE_SETTINGS; verify the correct Android special-access screen opens and the app does not crash.
- [ ] Grant WRITE_SETTINGS; change brightness and auto-rotation; return to the launcher and verify actual system state refreshes.
- [ ] Deny WRITE_SETTINGS; verify a clear explanation appears and no false success is shown.
- [ ] Tap Flashlight without CAMERA permission; verify the runtime permission prompt appears.
- [ ] Grant/deny CAMERA permission and test flashlight on a device with and without flash hardware.
- [ ] Test Wi-Fi, Bluetooth, mobile data, hotspot, DND, battery saver, and volume fallbacks; confirm restricted controls open the correct Android settings/panels and do not display fabricated toggle states.
- [ ] Revoke a permission in Android Settings and repeat the relevant action.

## E. Vault setup, authentication, and privacy

- [ ] Create a PIN and a 3×3 Pattern; verify invalid/short values are rejected.
- [ ] Lock/unlock with correct PIN and Pattern; verify wrong credentials never unlock.
- [ ] Test biometric prompt success, cancellation, system lockout, unsupported hardware, and PIN fallback.
- [ ] Enter five consecutive wrong PIN/Pattern/Recovery Key attempts; verify the shared cooldown blocks further attempts and the countdown recovers correctly.
- [ ] Verify a correct Recovery Key unlocks only after cooldown rules permit it.
- [ ] Background the app, open Recents, take screenshots, and screen-record while Vault is open; verify Vault-only FLAG_SECURE and configured Recents privacy behavior.
- [ ] While Vault is unlocked, press Home and open Recents; return to GlassVault and verify authentication is required again.
- [ ] While Vault is unlocked, turn the screen off with the power button; unlock the device and verify Vault authentication is required again.
- [ ] From Vault, launch the system document picker for import/export; verify the result callback completes and the selected operation is not lost.
- [ ] Navigate away while Vault is unlocked, use Flip-to-Lock, and verify it locks the Vault without unexpectedly navigating from unrelated screens.
- [ ] Disable each hardening option and verify the behavior changes immediately.

## F. Media Vault integrity and recovery

- [ ] Import JPEG, PNG, WebP, GIF, video, PDF, and a generic file through the document picker.
- [ ] Verify JPEG/PNG/WebP EXIF is removed where supported without changing image pixels; unsupported formats remain unchanged and are marked as not stripped.
- [ ] Preview supported images; verify unsupported media types show a clear message and no plaintext temp file is created.
- [ ] Delete a media item; verify it disappears and stays deleted after restart.
- [ ] Export a portable archive using a unique passphrase of at least 12 characters.
- [ ] Export a Recovery Key archive; verify the displayed key is accepted as its archive password.
- [ ] Import each archive into a clean test install; verify every item and metadata is restored.
- [ ] Try a wrong passphrase, truncated archive, trailing-byte/tampered archive, and corrupted media item; verify failure is reported without overwriting existing Vault content.
- [ ] Fill available storage or interrupt an import if safe to do so; verify partial files are cleaned up and the existing index/media remain intact.
- [ ] Confirm recovery archives restore media only; they do not restore launcher settings or the original device Keystore key.

## G. Intruder Selfie and sensors

- [ ] Confirm Intruder Selfie is disabled by default.
- [ ] Enable it; verify CAMERA permission is requested only after the explicit opt-in.
- [ ] Deny CAMERA permission; verify the feature stays disabled and the Vault remains usable.
- [ ] With permission and front camera available, perform three consecutive failed Vault unlocks; verify at most one capture is attempted on the third failure and the event is stored encrypted in app-private storage.
- [ ] Verify no camera capture occurs when the feature is off, and no duplicate event is created from camera callbacks/timeouts.
- [ ] Test without a front camera and with camera already in use; verify graceful failure and no crash.
- [ ] Enable Flip-to-Lock, unlock the Vault, turn the device face-down, and verify the Vault locks; verify unrelated screens are not forcibly navigated.

## H. Stability, accessibility, and data safety

- [ ] Test repeated app background/foreground, process death, reboot, and low-memory conditions.
- [ ] Test low storage, revoked document URI permission, missing camera/flash hardware, and unsupported biometric hardware.
- [ ] Switch বাংলা / English; verify all visible labels, dialogs, errors, and settings are translated.
- [ ] Test TalkBack, large font, high display scaling, and light/dark/system themes.
- [ ] Confirm no network traffic is required for core launcher/Vault functions.
- [ ] Check logcat for crashes, uncaught exceptions, StrictMode violations, leaked camera/sensor/widget resources, and ANRs.

## Release gate

- [ ] Latest branch head has green Unit Tests, Android Lint, Debug APK Build, and Artifact Upload.
- [ ] Every applicable physical-device test above is PASS; all FAIL/BLOCKED items are resolved or explicitly accepted by the user.
- [ ] Signed release APK is built and verified with apksigner; certificate fingerprint and SHA-256 checksums are recorded.
- [ ] User explicitly approves merge/release.

**Never treat CI success, the HTML preview, or a successful install as proof that the physical-device checklist has passed.**
