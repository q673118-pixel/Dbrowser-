# Dbrowser

Kotlin + Jetpack Compose Android browser powered by Android WebView.

## Configuration
- Application ID: `com.dbrowser.app`
- Minimum Android: API 26 (Android 8.0)
- Compile / target SDK: 35
- Kotlin: 2.0.21
- UI: Jetpack Compose + Material 3
- License: GPL-3.0-or-later

## CI build variants
- `assembleDebug` — development APK
- `assembleRelease` — minified release APK
- `assembleBenchmark` — minified benchmark APK

CI currently signs Release and Benchmark with the debug key unless all four
distribution secrets are configured: `DBROWSER_KEYSTORE_PATH`,
`DBROWSER_KEYSTORE_PASSWORD`, `DBROWSER_KEY_ALIAS`, and
`DBROWSER_KEY_PASSWORD`. These CI artifacts are not a Play Store release
until a production signing key and release process are configured.

## Security baseline
- Bare domains are upgraded to HTTPS.
- Executable and local URI schemes are not sent to WebView.
- WebView file/content access is disabled.
- No JavaScript bridge is exposed.
- SSL certificate errors are not overridden.
- JavaScript remains enabled for compatibility with modern sites.

## Status
The first implementation commit establishes the Android build, WebView browser
shell, basic navigation, tab switching, and an initial in-memory bookmark list.
History persistence, download management, isolated private browsing, permission
prompts, complete settings, and the final Liquid Glass renderer still require
implementation and verification. A successful build is not proof of browser
security or production readiness.

## Build
Use JDK 17, Android SDK platform 35, and Gradle 8.9:
```bash
gradle testDebugUnitTest assembleDebug assembleRelease assembleBenchmark
```
