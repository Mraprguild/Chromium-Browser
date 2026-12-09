# MRAPRGUILD Chromium Browser

An Android browser using Android System WebView, the Chromium-based component installed on the device. It is not the full Chromium source tree or a bundled independent Chromium engine, and is not affiliated with Google or the Chromium project.

## Features

- Custom Mraprguild red-and-black launcher artwork with adaptive, round and legacy density icons
- Address/search bar, back, forward, home, refresh, bookmarks and share
- Search engine selector: Google, DuckDuckGo, Bing and Brave Search
- Built-in ad/tracker host filter, on by default; it blocks a compact set of known domains and is not a full EasyList filter
- Settings for home page, JavaScript, third-party cookies, built-in ad/tracker host blocking and permission status
- Private browsing mode that disables WebView cookies, DOM storage and cache while active; visited-page state is not saved across restarts
- HTTPS-only site prompts for location, camera and microphone, followed by Android runtime permission dialogs
- Android notification permission request on supported versions
- Downloads saved to the Downloads folder through Android Download Manager; Android 9 and earlier request storage permission when needed
- VPN settings button opens the device's Android VPN settings; it does not create or provide a VPN service
- GitHub Actions workflow builds and uploads a debug APK

## GitHub repository and APK build

Repository: [Mraprguild/Chromium-Browser](https://github.com/Mraprguild/Chromium-Browser), branch `main`. The `Build Android APK` workflow builds on pushes and pull requests, and can be run manually from **Actions → Build Android APK → Run workflow**. The artifact is named `mraprguild-chromium-browser-debug-apk` and is retained for 14 days.

## Build locally

1. Install Android Studio, JDK 17 and Android SDK Platform 36.
2. Open the project folder and sync Gradle.
3. Choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

Or run with Gradle 8.13 installed:

```bash
gradle --no-daemon assembleDebug
```

## App identity

- Application ID: `online.mraprguild.chromiumbrowser`
- Version: 1.2.0
- Minimum Android version: Android 7.0 (API 24)
- Compile/target SDK: API 36
- Java: 17; Android Gradle Plugin 8.13.2; Gradle 8.13

## Permission and privacy notes

The browser asks for Android permission only after the user selects Continue for a secure site's request. Users can deny or later revoke access in Android app settings. The browser does not request location, camera, microphone or notification permission at install time.

Private browsing is a reduced-persistence WebView mode, not a separate Chromium profile or anonymity service. The site and network provider can still see the connection. VPN opens Android's system VPN configuration; configure a VPN provider separately if one is required. WebView does not provide browser push notifications by itself.

The APK produced by the workflow is debug-signed for testing. Configure a private release signing key before distributing a production release.
