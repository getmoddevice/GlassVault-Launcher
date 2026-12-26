# Trademarks and Brand Assets

The source code of GlassVault Launcher is licensed under the MIT License (see [LICENSE](LICENSE)).

The MIT License does not grant rights to use the project's trademarks or personal brand assets in a way that suggests endorsement or confuses users about the origin of a modified build.

## Protected Names and Assets

- The names "GlassVault", "GlassVault Launcher", and "GETMODDEVICE"
- `app/src/main/res/drawable-nodpi/brand_logo.jpg`
- `app/src/main/res/drawable-nodpi/developer_photo.jpg`
- Launcher icon artwork under `app/src/main/res/drawable-nodpi/ic_launcher_*`

## Requirements for Forks and Redistribution

If you distribute a modified version or fork of this repository:

1. Change `applicationId` in `app/build.gradle.kts` away from `com.getmoddevice.glassvaultlauncher`.
2. Change the app name (`app_name` in `strings.xml`) so it is distinct from "GlassVault Launcher".
3. Replace the launcher icon, `brand_logo.jpg`, and `developer_photo.jpg` with your own assets.
4. Keep the existing copyright and permission notice in [LICENSE](LICENSE) intact.
