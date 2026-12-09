# Void.

A minimal, offline journaling app for Android. Use it to put thoughts, ideas, plans, preparation and brainstorms into words. The look is inspired by dot-matrix hardware design and uses only three colours: true black, white and one red.

**[Download the APK](https://github.com/arunkumarpatil24j2007-cmd/void-journal/releases/latest/download/Void-1.0.apk)**

## Features
- **Five modes:** Thought, Idea, Plan, Prep and Brainstorm. Each one starts with a light template.
- **Analyze:** runs on the device and shows recurring themes, open questions (`?`), tasks (`- [ ]`, which you can tick off in the panel) and ideas (`* `).
- **Focus mode:** hides the system bars and keeps the screen on.
- **Writing toolbar:** sits above the keyboard and inserts a task, an idea bullet, the time or a divider.
- **Fingerprint / screen-lock protection:** also blanks the app preview in Recents.
- **Backups:** JSON export and import. The app needs no account and no network permission.

## Galaxy S25 tuning
- True-black AMOLED UI drawn edge to edge, so it works around the camera cutout.
- Targets Android 15 (SDK 35) and supports predictive back.
- Themed monochrome icon, Android 12+ splash screen and launcher shortcuts.
- Uses the ultrasonic fingerprint sensor through BiometricPrompt and the system's crisp haptics.

## Build
Requires JDK 17 and the Android SDK (platform 35).

```bash
echo "sdk.dir=/path/to/android/sdk" > local.properties
./gradlew assembleRelease
```

Release signing reads `keystore.properties`, which is not committed. Without that file the build falls back to the debug key.

Stack: Kotlin 2.0, Jetpack Compose and Material 3, with no other runtime dependencies.
