# Device testing checklist

Run this checklist on physical phones before publishing a final release. Emulator tests and CI builds do not cover biometrics, OEM settings panels, cameras, widgets, launcher role behaviour, or device memory limits.

Record the test environment once for each device:

| Field | Value |
|---|---|
| Manufacturer and model | |
| Android version and API level | |
| OEM skin and build number | |
| Build SHA and APK SHA-256 | |
| Test date and tester | |

Use at least two physical phones, ideally one running Android 8 to 10 and one running Android 14 or 15. Mark each item PASS, FAIL, BLOCKED, or NOT APPLICABLE. For every failure, attach a screenshot, logcat excerpt, or exact reproduction steps.

## Install and navigation

- Install the debug APK over an existing install without clearing app data, then verify the upgrade succeeds.
- Set GlassVault as the default Home app and press Home.
- Force-stop and cold-start; check for crashes, blank screens, and ANRs.
- Open the drawer, search installed apps, launch an app, rename an app, apply an icon override, and hide then unhide an app.
- Install a new app and uninstall an existing app; return to GlassVault and confirm the list refreshes.
- Press Back from Drawer, Studio, Control Center, Settings, and Vault; confirm it returns to Home.
- Test dock fallback actions when default dialer, messages, browser, or camera apps are unavailable.

## Widgets and home layout

- Add a widget that does not require bind permission.
- Add a widget that requires bind permission and complete the system prompt.
- Cancel the widget picker and check that no orphan ID or phantom card remains.
- Cancel the bind prompt and check that the allocated ID is released.
- Remove a widget, restart the app, and check the saved layout.
- Background and foreground the launcher; check that widgets update and listeners do not accumulate.

## Wallpapers, clocks, and motion

- Set separate Home and Lock wallpapers with the document picker.
- Force-stop, restart, and reboot; confirm persisted wallpaper access still works.
- Load a high-resolution wallpaper and check for out-of-memory errors, long freezes, or memory growth.
- Change blur intensity, clock styles, mesh generators, lock animations, and Reduced Motion.
- Rotate the device and change font size or display size; check for clipped controls.
- Toggle accelerometer parallax and confirm sensor sampling stops when the feature is off or the app is backgrounded.

## Control Center and permissions

- Change brightness before granting WRITE_SETTINGS; confirm the Android special-access screen opens and the app does not crash.
- Grant WRITE_SETTINGS, change brightness and auto-rotation, return to the launcher, and check that tile state reflects the system.
- Deny WRITE_SETTINGS and check that the explanation is clear and no success state is shown.
- Tap Flashlight without CAMERA permission and check the runtime permission prompt.
- Grant or deny CAMERA permission and test flashlight on devices with and without flash hardware.
- Test Wi-Fi, Bluetooth, mobile data, hotspot, DND, battery saver, and volume fallbacks; restricted controls should open the correct Android panel rather than show a fabricated toggle state.
- Revoke a permission in Android Settings and repeat the related action.

## Vault setup, authentication, and privacy

- Create a PIN and a 3x3 pattern; check that invalid or short values are rejected.
- Lock and unlock with the correct PIN and pattern; check that wrong credentials never unlock.
- Test biometric success, cancellation, system lockout, unsupported hardware, and PIN fallback.
- Enter five consecutive wrong PIN, pattern, or recovery key attempts; check the shared cooldown and countdown recovery.
- Confirm a correct recovery key unlocks only when cooldown rules permit it.
- Background the app, open Recents, and take a screenshot or screen recording while Vault is open; check Vault-only FLAG_SECURE and the configured Recents privacy behaviour.
- With Vault unlocked, press Home and open Recents; return to GlassVault and confirm authentication is required again.
- With Vault unlocked, turn the screen off with the power button, unlock the device, and confirm authentication is required again.
- From Vault, launch the system document picker for import or export; confirm the result callback completes.
- Use Flip-to-Lock while Vault is unlocked and confirm it locks without navigating away from unrelated screens.
- Disable each hardening option and confirm the behaviour changes immediately.

## Media integrity and recovery

- Import JPEG, PNG, WebP, GIF, video, PDF, and a generic file through the document picker.
- Check that JPEG, PNG, and WebP EXIF is removed where supported without changing pixels, and that unsupported formats are marked as not stripped.
- Preview supported images; unsupported media should show a clear message and create no plaintext temporary file.
- Delete a media item and confirm it stays deleted after restart.
- Export a portable archive with a unique passphrase of at least 12 characters.
- Export a recovery key archive and confirm the displayed key works as its archive password.
- Import each archive into a clean test install and confirm all items and metadata are restored.
- Try a wrong passphrase, a truncated archive, a tampered archive with trailing bytes, and a corrupted media item; confirm failure is reported without overwriting existing Vault content.
- If safe, interrupt an import or fill available storage and confirm partial files are cleaned up and the existing index and media remain intact.
- Confirm recovery archives restore media only, not launcher settings or the original device Keystore key.

## Intruder selfie and sensors

- Confirm Intruder Selfie is off by default.
- Enable it and confirm CAMERA permission is requested only after the explicit opt-in.
- Deny CAMERA permission and confirm the feature stays disabled while the Vault remains usable.
- With permission and a front camera available, perform three consecutive failed unlocks; confirm at most one capture is attempted and stored encrypted in app-private storage.
- Confirm no capture occurs when the feature is off and no duplicate event is created from camera callbacks or timeouts.
- Test without a front camera and with the camera already in use; check for graceful failure.
- Enable Flip-to-Lock, unlock the Vault, turn the device face-down, and confirm the Vault locks.

## Stability, accessibility, and data safety

- Repeat app background and foreground, process death, reboot, and low-memory conditions.
- Test low storage, revoked document URI permission, missing camera or flash hardware, and unsupported biometric hardware.
- Switch between Bangla and English; check visible labels, dialogs, errors, and settings.
- Test TalkBack, large font, high display scaling, and light, dark, and system themes.
- Check logcat for crashes, uncaught exceptions, StrictMode violations, leaked camera, sensor, or widget resources, and ANRs.

## Release sign-off

- The release build has green unit tests, lint, debug build, instrumented tests on API 26 and 34, and repository hygiene checks.
- Every applicable physical-device item above is PASS, and all FAIL or BLOCKED items are resolved or explicitly accepted by the tester.
- The signed APK is verified with apksigner, and its SHA-256 checksum and signing certificate fingerprint are recorded in `docs/release/device-testing-<version>.md`.
