<div align="center">

# 👑 Baba Dola Signature 3.0.1

### Android customization module for LSPosed

**System UI · Launcher · Custom Control Center**

</div>

## Features in this foundation build

- Personal name/photo styling for selected System UI text elements.
- Music-aware floating island prototype.
- Launcher icon styling hooks for supported Launcher3-based launchers.
- Optional home navigation bar overlay in supported launcher processes.
- Standalone custom Control Center activity with shortcuts and brightness/volume controls.
- Main module screen for the signature settings and opening the Control Center.

## LSPosed scopes

Enable only the scopes you actually want to test:

- `com.android.systemui` – status bar and System UI hooks.
- `com.android.launcher3` – AOSP Launcher3-based launcher hooks.
- `com.oplus.launcher` – OPlus/Realme launcher candidate; behavior depends on firmware internals.

Start with one scope at a time. If System UI becomes unstable, disable the module using LSPosed Safe Mode and remove the problematic scope.

## Important limitations

- The custom Control Center is currently an in-app panel. It does not replace the native Android Quick Settings shade.
- Launcher internals vary by manufacturer and firmware; a package scope does not guarantee every hook is compatible.
- This source has not yet been validated on a physical Android 15 device. Confirm the GitHub Actions build and test carefully on-device.

## Build

The repository includes a GitHub Actions workflow. Open **Actions → Baba Dola Build** and download the `Baba-Dola-APK` artifact after a successful run.

## Signing safety

Never commit `.jks`, `.keystore`, signing passwords, or encoded signing bundles to a public repository. Use GitHub Actions Secrets for release signing. If signing material was already exposed publicly, replace it before using it for releases.


## 3.0.1 stability fixes

- Hardened the Save action and made system-setting writes permission-aware.
- Removed direct SharedPreferences file permission manipulation.
- Added guarded launches and error handling to the custom Control Center.
- Made the Control Center activity internal to the app.


## Version 3.1 – Status bar and lock-screen controls

- Adds independent switches for the System UI clock signature and date signature.
- Keeps the existing custom Control Center and its working brightness/volume/flash controls unchanged.
- Settings are stored locally and mirrored to Android System Settings when the user grants the app the Modify System Settings permission.
- System UI changes require the LSPosed `com.android.systemui` scope and a System UI restart/reboot.
- Lock-screen date styling depends on the text views exposed by the device's System UI; Realme UI may use custom clock views that are not hookable through the generic TextView hook.

This source update has not been built or device-tested in this environment. Build it with the repository GitHub Actions workflow before installing.


## Version 3.1.1 – Quickstep stability update

- Removed Launcher/Quickstep from the default LSPosed scope.
- Launcher package injection is intentionally disabled in this stability build because the previous launcher hooks may conflict with Realme/OPlus Quickstep.
- System UI remains the only default scope; the custom Control Center remains an in-app activity.
- Launcher customization is deferred until it can be implemented and tested against the exact Realme launcher classes.

Build with GitHub Actions before installing. Keep the previous APK available so you can roll back if needed.
