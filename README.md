# MRAPRGUILD Chromium Browser

MRAPRGUILD Chromium Browser is an Android browser app with a native Android interface and the Mozilla GeckoView browser engine. It is not a WebView wrapper and is not the complete Chromium source tree. GeckoView is an embedded browser engine from Mozilla; this project is independent of Mozilla, Google and the Chromium project.

## Features

- Embedded GeckoView engine with native Android address bar, navigation controls and menus
- 30 selectable browser interface templates with branded visual previews: Crimson, Ruby, Rose, Coral, Amber, Sunset, Gold, Lime, Forest, Emerald, Mint, Teal, Ocean, Cyan, Sky, Azure, Indigo, Violet, Amethyst, Purple, Fuchsia, Magenta, Berry, Slate, Graphite, Silver, Chocolate, Copper, Arctic and Neon
- Light or dark appearance automatically follows Android system appearance
- Native browser toolbar with a branded address bar and compact navigation; the More options sheet uses grouped Android-style rows, crimson icons, and lightweight entrance animations
- Grouped detailed settings for browser behavior, privacy, appearance, Android permissions and downloads
- Search engine selection: Google, DuckDuckGo, Bing, Brave Search and Gemini Web (opens Gemini in GeckoView; no API key required by this app)
- Home page setting, bookmarks, share, back, forward, home, refresh and search/address navigation
- Desktop site setting with mobile/desktop user-agent and viewport modes; changes reload the current page
- Private GeckoView sessions; private session data is not saved as normal browsing storage. Websites and network providers can still see the connection
- GeckoView tracking protection toggle for ads and known trackers
- Optional Google Safe Browsing v5 URL checks through a user-configured HTTPS backend, with warning prompts and Google advisory links
- Browser-only DNS-over-HTTPS selection with Google, Control D, Quad9, OpenDNS Home, Cloudflare, AdGuard DNS, CleanBrowsing, Android System DNS, custom HTTPS DoH, and optional uBlockDNS device-profile URL
- First-run permission setup requests location, camera, microphone and (Android 13+) notifications; site access remains separately user-approved
- Live download manager with refreshing progress bars, percentages, transferred bytes, estimated transfer speed and remaining time when available; open timestamps and in-app image, audio, video and PDF previews; files are saved by Android Download Manager into `Download/Mraprguild Browser/` without broad storage access
- Advanced music preview controls: playback seek, 10-second rewind, 30-second forward, repeat, playback speed and volume
- Custom toolbar background image picker, plus original crimson artwork bundled with the app and selectable as a template
- Supported web audio background playback with Android media notification and lock-screen controls where the website permits it
- Browsing data clearing through GeckoView storage controls
- Checks the public GitHub Releases API for newer versions and shows an in-app update notice, requests Android's install-from-this-app permission when needed, downloads the matching APK, then opens the Android installer for confirmation
- Dedicated crimson Mraprguild Browser launcher logo with adaptive, round and density-specific icons
- GitHub Actions debug workflow, producing separate ARM64 and ARMv7 APKs for phones

## Repository and APK build

Repository: [Mraprguild/Chromium-Browser](https://github.com/Mraprguild/Chromium-Browser), branch `main`. The `Build Android APK` workflow builds on pushes and pull requests and can be run from **Actions → Build Android APK → Run workflow**. It uploads the `mraprguild-chromium-browser-debug-apk` artifact for 14 days.

The public v1.3.23 release adds optional Google Safe Browsing v5 URL checks through a user-configured HTTPS backend, with warning prompts for suspected threats and backend failures. The API key is kept on the backend. Deployable Cloudflare Worker source and setup steps are in `backend/safe-browsing-worker/`. Google's Safe Browsing APIs are for non-commercial use; review the current guidance before deploying. The v1.3.22 release adds a native animated start page with a translucent compact-browser layout, theme-matched shortcut tiles, search, editable quick links, and a browser protection status card. Home can use this built-in page or a custom HTTPS address. The v1.3.21 release adds a live Downloads dashboard that refreshes Android Download Manager progress while open, showing percentage, transferred/total bytes, measured speed and ETA when enough data is available. The v1.3.20 release redesigned the More options panel as a grouped, animated Android-style tools sheet with crimson accents. The v1.3.19 release removed Gemini API-key entry and API calls completely. Gemini Web opens in the native GeckoView browser without an API key, and upgrading clears the legacy Gemini key and Android Keystore alias stored by earlier versions. The uBlockDNS DoH setting remains optional and user-specific; no profile URL is bundled in the public app. GeckoView tracking protection remains enabled by default. Earlier browser features remain: Gemini Web, media/PDF previews, a dedicated browser download folder and centered download shortcut, interface templates, custom background images, and original bundled crimson artwork. VPN features are not included. Choose the APK that matches the phone's processor architecture.

## Build locally

1. Install Android Studio, JDK 17 and Android SDK Platform 36.
2. Open the project folder and sync Gradle. Gradle resolves GeckoView from Mozilla's Maven repository.
3. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. The ARM64 and ARMv7 debug APKs are in `app/build/outputs/apk/debug/`.

Or, with Gradle 8.13 installed:

```bash
gradle --no-daemon assembleDebug
```

## Configure signed GitHub releases

The GitHub workflow can build the signed `release` APKs with a permanent signing key. The keystore and passwords are never stored in this repository. In **Repository → Settings → Secrets and variables → Actions**, add these repository secrets:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64 text of `Mraprguild-Browser-release-key.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | Contents of the private password file |
| `ANDROID_KEY_ALIAS` | `mraprguild-browser` |
| `ANDROID_KEY_PASSWORD` | Same password as the keystore password file |

On Linux, create the base64 value with `base64 -w 0 Mraprguild-Browser-release-key.jks`. In PowerShell, use `[Convert]::ToBase64String([IO.File]::ReadAllBytes('Mraprguild-Browser-release-key.jks'))`. Paste the result into GitHub’s secret form and clear it from the clipboard afterward. Do not add the `.jks` or password file to GitHub source.

After saving all four secrets, open **Actions → Build Android APK → Run workflow**, set **Publish a signed public APK release** to `true`, and run it. It builds the signed APKs and publishes v1.3.24. Without all four secrets, the workflow builds only the debug APKs and skips public release publishing.

This key’s SHA-1 is `4F:29:C1:F9:F9:77:F0:6E:C5:E9:84:A5:6A:93:0A:A0:F7:A6:D0:C8`. The existing v1.3.23 APKs are debug-signed and do not match this certificate; users installing the first release signed by this key may need to uninstall the old APK before installing it. Keep the keystore and password backed up securely. Every later update must use the same signing key.

## App identity

- Application ID: `online.mraprguild.chromiumbrowser`
- Version: `1.3.24`
- Minimum Android version: Android 8.0 (API 26)
- Compile/target SDK: API 36
- Java: 17; Android Gradle Plugin 8.13.2; Gradle 8.13
- Browser engine: GeckoView `150.0.20260511200624`

## Permissions and privacy

The app does not ask for location, camera, microphone or notification permission at install. Android permissions are requested when a site requests a supported capability or the user asks to enable notifications. Site requests require HTTPS and a browser confirmation. You can review Android-level permission state in browser settings and change permissions in Android settings.

Private browsing is a reduced-persistence session, not an anonymity service. DNS provider selection changes lookups inside GeckoView only; it does not change Android or other apps and is not a VPN. uBlockDNS is a third-party service: paste your device profile URL from its dashboard, and DNS queries from the browser are sent to that service, which maintains a DNS query history for its dashboard under its privacy policy. The uBlockDNS client source is at [ugzv/ublockdnsclient](https://github.com/ugzv/ublockdnsclient); this Android browser uses its per-device DoH endpoint and does not bundle the desktop system-service client. VPN features are not included in this browser. Gemini Web opens the Gemini website inside GeckoView; Google account access and Gemini availability depend on Google’s service and the user’s account. The app does not include or request a Gemini API key. Browser downloads use Android Download Manager, so real speed depends on the connection and file host. The debug APK produced by GitHub Actions is debug-signed for testing. Configure a private release signing key before distributing a production release.
