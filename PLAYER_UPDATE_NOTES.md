# Nabd Player - Native music library update

This update keeps the existing RTL landing page and adds a native Android music library.

## What changed
- Added a floating orange `مكتبتي الموسيقية` button to the existing WebView page.
- Added a JavaScript bridge from the page to the Android app.
- Added `MusicLibraryActivity`, which requests audio-library permission, reads local music through MediaStore, lists tracks, and plays/pause/skip tracks with Android MediaPlayer.
- Added Android 13+ `READ_MEDIA_AUDIO` permission and legacy `READ_EXTERNAL_STORAGE` permission for Android 12L and earlier.

## Build
Run the existing GitHub Actions workflow (`Build APK`) or run `gradle assembleDebug` in an Android build environment.

## Current scope
This is the first native playback milestone: local audio library and basic playback. Background playback controls/notification, playlists, seek bar, video playback, and a system audio equalizer are not included yet.
