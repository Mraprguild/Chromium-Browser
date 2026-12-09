# MRAPRGUILD Chromium Browser

An Android browser starter project using **Android System WebView**, the Chromium-based browser component installed and updated on the device. This is not the full Chromium source tree, does not bundle a separate Chromium engine, and is not affiliated with Google or the Chromium project.

## Included

- Android browser UI with address/search bar, back, forward, home, refresh and new-address controls
- HTTPS-first navigation, Google search fallback, and external handling for `tel:`, `mailto:` and other app links
- JavaScript and DOM storage enabled for modern sites; mixed HTTP/HTTPS content blocked; local file access disabled; Safe Browsing enabled
- Website file chooser and Download Manager integration
- Saved bookmarks, desktop-site toggle, page sharing, and clear browsing data
- GitHub Actions workflow that builds and uploads a debug APK on pushes, pull requests, and manual runs

## Create the GitHub repository

1. Create an empty repository named `MRAPRGUILD-Chromium-Browser` in your GitHub account. Do not initialize it with a README because this project already includes one.
2. Extract this ZIP, open a terminal in the project folder, then run:

   ```bash
   git init
   git add .
   git commit -m "Initial MRAPRGUILD Browser project"
   git branch -M main
   git remote add origin https://github.com/YOUR_GITHUB_USERNAME/MRAPRGUILD-Chromium-Browser.git
   git push -u origin main
   ```

3. Open the repository's **Actions** tab. The `Build Android APK` workflow runs automatically. Download `mraprguild-chromium-browser-debug-apk` from the completed workflow run's Artifacts section.

## Build locally with Android Studio

1. Install Android Studio and a JDK 17.
2. Open this project folder in Android Studio and allow Gradle sync. Install Android SDK Platform 36 when prompted.
3. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

Or, with Gradle 8.13 and Android SDK Platform 36 installed:

```bash
gradle --no-daemon assembleDebug
```

## Release signing

The workflow intentionally creates a debug APK for development. Before publishing, create a private release keystore and configure Gradle signing. Keep the keystore and passwords out of Git; store them only as encrypted GitHub Actions secrets. Every update to a published app must use the same signing identity. A debug APK is not the correct artifact for Google Play publishing.

## App identity

- Application ID: `online.mraprguild.chromiumbrowser`
- Minimum Android version: Android 7.0 (API 24)
- Target / compile SDK: API 36
- Java: 17
- Android Gradle Plugin: 8.13.2; Gradle: 8.13

Change the app ID in `app/build.gradle` and the Java package path/declaration together before creating a public release.

## Important limitations

This is a WebView-based browser shell. Rendering and codec/network support depend on the Android System WebView version on each device. It does not include Chromium's complete desktop/mobile browser feature set, independent browser updates, extension engine, sync, or a bundled media codec stack. WebView's behavior and supported features can vary across Android versions and device vendors.
