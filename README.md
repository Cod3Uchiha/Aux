# Aux

A standalone Android music player created by Cod3uchiha.

- Application ID: `com.cod3uchiha.aux`
- Minimum Android: 8.0 (API 26)
- Target: Android 12 and newer
- Interface: pure black with champagne-gold accents
- Playback: native AndroidX Media3 / ExoPlayer and MediaSession
- Music API and stream extraction: InnerTubeX
- No WebView-based music playback
- No Metrolist UI, branding, or application source copied into Aux

## Build

```bash
gradle :app:assembleDebug
gradle :app:assembleRelease
```

The GitHub Actions workflow builds both variants and uploads them as an artifact.

## Current implementation

Aux searches YouTube Music for songs using InnerTubeX, resolves audio streams, and sends the resulting media source to Media3. Direct and HLS streams use native HTTP data sources. SABR audio is passed to Media3 through a streaming data-source bridge. Playback runs in a MediaSessionService so Android can keep it playing in the background and expose system media controls.

The InnerTubeX integration currently runs without an account session or PO-token provider. Some YouTube streams may therefore fail when YouTube requires account authentication or additional bot-attestation tokens. Google sign-in and account synchronization are not implemented yet.

## Size

The previous 3–5 MB goal is unlikely to be achievable with a full InnerTubeX + Media3 playback stack. The actual APK size must be measured from a successful CI build; no size claim is made before that build.
