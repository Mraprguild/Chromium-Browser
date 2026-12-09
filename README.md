# MRAPRGUILD Chromium Browser

MRAPRGUILD Chromium Browser is an Android browser app with a native Android interface and the Mozilla GeckoView browser engine. It is not a WebView wrapper and is not the complete Chromium source tree. GeckoView is an embedded browser engine from Mozilla; this project is independent of Mozilla, Google and the Chromium project.

## Features

- Embedded GeckoView engine with native Android address bar, navigation controls and menus
- 30 selectable browser interface templates with branded visual previews: Crimson, Ruby, Rose, Coral, Amber, Sunset, Gold, Lime, Forest, Emerald, Mint, Teal, Ocean, Cyan, Sky, Azure, Indigo, Violet, Amethyst, Purple, Fuchsia, Magenta, Berry, Slate, Graphite, Silver, Chocolate, Copper, Arctic and Neon
- Light or dark appearance automatically follows Android system appearance
- Native browser toolbar with a branded address bar, compact navigation bar, and visual browser tools grid; the extra shortcuts strip and duplicate bottom menu have been removed
- Grouped detailed settings for browser behavior, privacy, appearance, Android permissions and downloads
- Search engine selection: Google, DuckDuckGo, Bing, Brave Search and Gemini AI with real-time Google Search grounding and streaming answers
- Home page setting, bookmarks, share, back, forward, home, refresh and search/address navigation
- Desktop site setting with mobile/desktop user-agent and viewport modes; changes reload the current page
- Private GeckoView sessions; private session data is not saved as normal browsing storage. Websites and network providers can still see the connection
- GeckoView tracking protection toggle for ads and known trackers
- Browser-only DNS-over-HTTPS selection with Google, Control D, Quad9, OpenDNS Home, Cloudflare, AdGuard DNS, CleanBrowsing, Android System DNS, custom HTTPS DoH, and optional uBlockDNS device-profile URL
- First-run permission setup requests location, camera, microphone and (Android 13+) notifications; site access remains separately user-approved
- Download history with progress, open timestamps and in-app image, audio, video and PDF previews; files are saved by Android Download Manager into `Download/Mraprguild Browser/` without broad storage access
- Advanced music preview controls: playback seek, 10-second rewind, 30-second forward, repeat, playback speed and volume
- Custom toolbar background image picker, plus original crimson artwork bundled with the app and selectable as a template
- Optional Gemini API key stored encrypted with Android Keystore; AI Search streams progress and answer text, and can include live Google Search citations
- Supported web audio background playback with Android media notification and lock-screen controls where the website permits it
- Browsing data clearing through GeckoView storage controls
- Checks the public GitHub Releases API for newer versions and shows an in-app update notice, requests Android's install-from-this-app permission when needed, downloads the matching APK, then opens the Android installer for confirmation
- Dedicated crimson Mraprguild Browser launcher logo with adaptive, round and density-specific icons
- GitHub Actions debug workflow, producing separate ARM64 and ARMv7 APKs for phones

## Repository and APK build

Repository: [Mraprguild/Chromium-Browser](https://github.com/Mraprguild/Chromium-Browser), branch `main`. The `Build Android APK` workflow builds on pushes and pull requests and can be run from **Actions → Build Android APK → Run workflow**. It uploads the `mraprguild-chromium-browser-debug-apk` artifact for 14 days.

The public v1.3.18 release keeps uBlockDNS optional and device-specific: each user enters their own profile DoH URL, and no profile URL is bundled in the public app. Gemini AI Search now includes in-app API-key setup, clearer streaming error reporting and Google AI Studio key access. GeckoView tracking protection remains enabled by default. The earlier v1.3.17 features remain: Gemini live web search, media/PDF previews, a dedicated browser download folder and centered download shortcut, interface templates, custom background images, and original bundled crimson artwork. VPN features are not included. Choose the APK that matches the phone's processor architecture.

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
- Version: `1.3.18`
- Minimum Android version: Android 8.0 (API 26)
- Compile/target SDK: API 36
- Java: 17; Android Gradle Plugin 8.13.2; Gradle 8.13
- Browser engine: GeckoView `150.0.20260511200624`

## Permissions and privacy

The app does not ask for location, camera, microphone or notification permission at install. Android permissions are requested when a site requests a supported capability or the user asks to enable notifications. Site requests require HTTPS and a browser confirmation. You can review Android-level permission state in browser settings and change permissions in Android settings.

Private browsing is a reduced-persistence session, not an anonymity service. DNS provider selection changes lookups inside GeckoView only; it does not change Android or other apps and is not a VPN. uBlockDNS is a third-party service: paste your device profile URL from its dashboard, and DNS queries from the browser are sent to that service, which maintains a DNS query history for its dashboard under its privacy policy. The uBlockDNS client source is at [ugzv/ublockdnsclient](https://github.com/ugzv/ublockdnsclient); this Android browser uses its per-device DoH endpoint and does not bundle the desktop system-service client. VPN features are not included in this browser. Gemini AI Search needs the user’s own Google AI Studio API key. The key is encrypted on-device and Google may apply quotas or charges. Browser downloads use Android Download Manager, so real speed depends on the connection and file host. The debug APK produced by GitHub Actions is debug-signed for testing. Configure a private release signing key before distributing a production release.
