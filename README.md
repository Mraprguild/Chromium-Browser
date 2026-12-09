# MRAPRGUILD Chromium Browser

MRAPRGUILD Chromium Browser is an Android browser app with a native Android interface and the Mozilla GeckoView browser engine. It is not a WebView wrapper and is not the complete Chromium source tree. GeckoView is an embedded browser engine from Mozilla; this project is independent of Mozilla, Google and the Chromium project.

## Features

- Embedded GeckoView engine with native Android address bar, navigation controls and menus
- 30 free color themes: Crimson, Ruby, Rose, Coral, Amber, Sunset, Gold, Lime, Forest, Emerald, Mint, Teal, Ocean, Cyan, Sky, Azure, Indigo, Violet, Amethyst, Purple, Fuchsia, Magenta, Berry, Slate, Graphite, Silver, Chocolate, Copper, Arctic and Neon
- Separate light and dark appearance modes; selection is saved on device
- Native browser toolbar with a branded address bar, compact navigation bar, and visual browser tools grid; the extra shortcuts strip and duplicate bottom menu have been removed
- Grouped detailed settings for browser behavior, privacy, appearance, Android permissions and downloads
- Search engine selection: Google, DuckDuckGo, Bing and Brave Search
- Home page setting, bookmarks, share, back, forward, home, refresh and search/address navigation
- Desktop site setting with mobile/desktop user-agent and viewport modes; changes reload the current page
- Private GeckoView sessions; private session data is not saved as normal browsing storage. Websites and network providers can still see the connection
- GeckoView tracking protection toggle for ads and known trackers
- Secure-origin prompts for website camera, microphone and location permissions, with Android runtime permission checks
- Android notification permission status/request and downloads via Android Download Manager
- Browsing data clearing through GeckoView storage controls
- Checks the public GitHub Releases API for newer versions and shows an in-app update notice with release details and a link to the official APK downloads
- Proton VPN shortcut launches the installed Proton app, with official download and Android VPN settings fallbacks; Proton/Android manage the tunnel and GeckoView traffic uses the active system VPN
- Optional native WireGuard config import and connect/disconnect controls; profiles are encrypted with an Android Keystore AES-GCM key and stored privately on device
- Dedicated crimson Mraprguild Browser launcher logo with adaptive, round and density-specific icons
- GitHub Actions debug workflow, producing separate ARM64 and ARMv7 APKs for phones

## Repository and APK build

Repository: [Mraprguild/Chromium-Browser](https://github.com/Mraprguild/Chromium-Browser), branch `main`. The `Build Android APK` workflow builds on pushes and pull requests and can be run from **Actions → Build Android APK → Run workflow**. It uploads the `mraprguild-chromium-browser-debug-apk` artifact for 14 days.

The public v1.3.7 release includes separate ARM64 and ARMv7 debug APKs, the dedicated browser launcher logo, a streamlined browser toolbar, a visual options grid, detailed grouped settings, a GitHub release update notice, desktop site mode, a Proton VPN app shortcut and a WireGuard profile backend. Choose the APK that matches the phone's processor architecture.

## Build locally

1. Install Android Studio, JDK 17 and Android SDK Platform 36.
2. Open the project folder and sync Gradle. Gradle resolves GeckoView from Mozilla's Maven repository.
3. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. The ARM64 and ARMv7 debug APKs are in `app/build/outputs/apk/debug/`.

Or, with Gradle 8.13 installed:

```bash
gradle --no-daemon assembleDebug
```

## App identity

- Application ID: `online.mraprguild.chromiumbrowser`
- Version: `1.3.7`
- Minimum Android version: Android 8.0 (API 26)
- Compile/target SDK: API 36
- Java: 17; Android Gradle Plugin 8.13.2; Gradle 8.13
- Browser engine: GeckoView `150.0.20260511200624`
- WireGuard backend: `com.wireguard.android:tunnel:1.0.20260102`

## Permissions and privacy

The app does not ask for location, camera, microphone or notification permission at install. Android permissions are requested when a site requests a supported capability or the user asks to enable notifications. Site requests require HTTPS and a browser confirmation. You can review Android-level permission state in browser settings and change permissions in Android settings.

Private browsing is a reduced-persistence session, not an anonymity service. Use the Proton VPN app separately, or import a WireGuard `.conf` profile from a VPN provider in **Settings → VPN connection → Import WireGuard config**. Android asks for VPN approval before the first connection. WireGuard routes device traffic while connected, not only browser traffic, and cannot run at the same time as another Android VPN app. The imported profile is encrypted locally with Android Keystore and is not included in GitHub or the APK. The debug APK produced by GitHub Actions is debug-signed for testing. Configure a private release signing key before distributing a production release.
