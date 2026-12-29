# Baba Dola Signature 3.0 – Foundation update

## Changes
- Added explicit LSPosed scopes for Android System UI, AOSP Launcher3, and the OPlus/Realme launcher package.
- Launcher hooks now run only in the launcher processes; System UI hooks remain isolated to System UI.
- Connected the custom Control Center activity to the main module screen so it can be opened directly.
- Updated app version metadata to 3.0.
- Added `.gitignore` rules for local signing material and build outputs.

## Important compatibility notes
- The `com.oplus.launcher` scope is an additional candidate for OPlus/Realme-based software. Individual launcher internals can differ by firmware version; unsupported classes are skipped by the existing guarded hook code.
- The custom Control Center is currently an in-app panel. It does not replace Android's native Quick Settings shade.
- Test one LSPosed scope at a time. If System UI becomes unstable, disable the module from LSPosed Safe Mode and remove the System UI scope before continuing.
- This source update has not been built on a real Android 15 device. GitHub Actions must confirm compilation, then test each feature on-device.

## Signing safety
`signing.b64` was removed from this source archive because it contains PKCS#12 signing material. Do not commit signing keys or passwords to a public repository. If the file was already pushed to a public repository, treat that key as exposed and replace it before using it for releases.
