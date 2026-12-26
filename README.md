# Aux

A standalone, deliberately small Android shell for YouTube Music.

- App name: Aux
- Creator: Cod3uchiha
- Application ID: `com.cod3uchiha.aux`
- Minimum Android: 8.0 (API 26)
- Designed to run on Android 12 / API 31
- UI palette: pure black and champagne gold
- No Metrolist source code or dependencies
- No bundled playback engine; uses the Android System WebView

## Build

Open this project in Android Studio or run:

```bash
gradle :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

Both debug and release variants use the requested package ID `com.cod3uchiha.aux`. The debug APK is signed with the standard Android debug key and is suitable for testing. The release APK is minified but unsigned until a private release keystore is configured.

## YouTube Music behavior

Aux loads the official YouTube Music web experience inside Android System WebView. Availability, account login, playback, and media behavior depend on YouTube's current web policies and the device's installed WebView.

Google may restrict account sign-in inside embedded WebViews. If that happens, use of the official YouTube Music Android app or a supported browser may be required. This first build is a lightweight web-based client shell, not a native InnerTube stream extractor or a complete background-media implementation.

## Size target

The app intentionally has no third-party runtime libraries and relies on the system WebView. Release minification and resource shrinking are enabled. The 3–5 MB target must be confirmed against the actual generated APK; APK size varies with Android Gradle Plugin and build tooling.
