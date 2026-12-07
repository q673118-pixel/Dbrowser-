# Dbrowser

Dbrowser is an Android browser built with Kotlin, Jetpack Compose and Android WebView.

## Project configuration

- Application ID: `com.dbrowser.app`
- Minimum Android: API 26 (Android 8.0)
- Compile / target SDK: 35
- Kotlin: 2.0.21
- Gradle: 8.9
- UI: Jetpack Compose + Material 3 / Material You, with optional RX Playa-derived Liquid Glass browser chrome
- License: GPL-3.0-or-later

## Current development scope

Implemented in the current development branch:
- HTTPS-first address and search resolver with URL validation
- Google, Bing and DuckDuckGo search templates
- System, light and dark themes; Android 12+ dynamic Material You colors
- Regular tabs with URL/title and selected-tab restoration (up to 20 tabs)
- Persistent bookmarks and history
- DownloadManager integration with a download list, progress, open and remove actions
- Separate AndroidX WebKit private profile when the installed WebView supports multi-profile and browsing-data deletion
- Explicit per-origin camera, microphone and geolocation prompts with Android runtime permission checks
- System document picker for web file uploads
- Private tabs are excluded from persistent history, bookmarks and regular-tab restoration; private downloads are disabled
- SSL errors are explicitly cancelled; file/content access and JavaScript bridges are disabled

Still required before a production release:
- Final Liquid Glass refinement: full animated selection-droplet travel physics, accessibility/reduced-motion behavior and on-device GPU/performance tuning
- Permission management UI for reviewing/revoking saved per-origin decisions and broader permission types
- Fullscreen, find-in-page, share/context menus, zoom controls, clear-data UI and external-link handling
- Further tab lifecycle/memory tuning and state restoration beyond URL-level recovery
- Full UI/integration/instrumentation/accessibility/low-memory/R8 verification on supported devices

## CI variants

- `assembleDebug` — development APK
- `assembleRelease` — minified release APK
- `assembleBenchmark` — minified benchmark APK (not Macrobenchmark)

Release and Benchmark use the debug signing key unless all four distribution secrets are configured:
`DBROWSER_KEYSTORE_PATH`, `DBROWSER_KEYSTORE_PASSWORD`, `DBROWSER_KEY_ALIAS`, and `DBROWSER_KEY_PASSWORD`.
Artifacts signed with the debug key are for testing only, not Play Store distribution.

## Build

Use JDK 17, Android SDK platform 35, build-tools 35.0.0 and Gradle 8.9:

```bash
gradle testDebugUnitTest assembleDebug assembleRelease assembleBenchmark
```

A successful CI build is not proof of browser security or production readiness. Private-profile support depends on the installed Android System WebView's feature support.
