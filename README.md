# MRAPRGUILD Chromium Browser

MRAPRGUILD Chromium Browser is an Android browser app with a native Android interface and the Mozilla GeckoView browser engine. It is not a WebView wrapper and is not the complete Chromium source tree. GeckoView is an embedded browser engine from Mozilla; this project is independent of Mozilla, Google and the Chromium project.

## Features

- Embedded GeckoView engine with native Android address bar, navigation controls and menus
- 30 free color themes: Crimson, Ruby, Rose, Coral, Amber, Sunset, Gold, Lime, Forest, Emerald, Mint, Teal, Ocean, Cyan, Sky, Azure, Indigo, Violet, Amethyst, Purple, Fuchsia, Magenta, Berry, Slate, Graphite, Silver, Chocolate, Copper, Arctic and Neon
- Separate light and dark appearance modes; selection is saved on device
- Minimal shortcuts strip for bookmarks, private browsing, theme selection and search entry
- Search engine selection: Google, DuckDuckGo, Bing and Brave Search
- Home page setting, bookmarks, share, back, forward, home, refresh and search/address navigation
- Private GeckoView sessions; private session data is not saved as normal browsing storage. Websites and network providers can still see the connection
- GeckoView tracking protection toggle for ads and known trackers
- Secure-origin prompts for website camera, microphone and location permissions, with Android runtime permission checks
- Android notification permission status/request and downloads via Android Download Manager
- Browsing data clearing through GeckoView storage controls
- VPN settings shortcut opens Android system VPN settings; this app does not provide a VPN tunnel
- Mraprguild custom launcher artwork and GitHub Actions debug APK workflow

## Repository and APK build

Repository: [Mraprguild/Chromium-Browser](https://github.com/Mraprguild/Chromium-Browser), branch `main`. The `Build Android APK` workflow builds on pushes and pull requests and can be run from **Actions → Build Android APK → Run workflow**. It uploads the `mraprguild-chromium-browser-debug-apk` artifact for 14 days.

## Build locally

1. Install Android Studio, JDK 17 and Android SDK Platform 37.
2. Open the project folder and sync Gradle. Gradle resolves GeckoView from Mozilla's Maven repository.
3. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

Or, with Gradle 9.3.1 installed:

```bash
gradle --no-daemon assembleDebug
```

## App identity

- Application ID: `online.mraprguild.chromiumbrowser`
- Version: `1.3.0`
- Minimum Android version: Android 7.0 (API 24)
- Compile SDK: API 37; target SDK: API 36
- Java: 17; Android Gradle Plugin 9.1.1; Gradle 9.3.1
- Browser engine: GeckoView `161.0.20261130185826`

## Permissions and privacy

The app does not ask for location, camera, microphone or notification permission at install. Android permissions are requested when a site requests a supported capability or the user asks to enable notifications. Site requests require HTTPS and a browser confirmation. You can review Android-level permission state in browser settings and change permissions in Android settings.

Private browsing is a reduced-persistence session, not an anonymity service. VPN settings opens the device's system VPN configuration; configure a VPN provider separately if needed. The debug APK produced by GitHub Actions is debug-signed for testing. Configure a private release signing key before distributing a production release.
