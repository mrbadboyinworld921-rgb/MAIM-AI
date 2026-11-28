# MAIM AI

MAIM AI is an Android personal assistant with voice commands, AI chat, device
actions, and a PIN/biometric-protected local vault.

## Install

**[Download the latest MAIM AI APK](https://github.com/mrbadboyinworld921-rgb/MAIM-AI/releases/latest/download/MAIM-AI.apk)**

Install the downloaded APK on an Android device running Android 7.0 (API 24) or
newer. If Android asks, allow your browser or file manager to install unknown
apps, then open the APK to install it.

The APK attached to GitHub Releases is debug-signed for direct installation.
When installing an APK signed with a different key over an existing copy, you
may need to uninstall the old app first; uninstalling removes its local data.

## Build from source

Requirements: JDK 17 or newer, Gradle 9.3.1, and Android SDK Platform 36 with
Build Tools 36.0.0. Add the Firebase Android configuration at
`app/google-services.json` before building; it supplies the Google Sign-In
client ID required by the app.

```sh
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Rename it to
`MAIM-AI.apk` if you want to attach it to a release.

## Claude Code Copilot

Choose **Claude** in AI Mind Provider settings, sign in, and activate **Claude
Code Copilot** from the skills row to get Claude-powered coding and debugging
help. The Firebase backend keeps the Anthropic API key server-side. Configure
the `ANTHROPIC_API_KEY` Firebase secret and deploy the Functions backend to use
this feature.

The app can request up to 128,000 output tokens from Claude Sonnet 5.5. This is
the model's maximum output, not unlimited usage; Anthropic billing, account
limits, and request timeouts still apply.

## Publish a release

Push a version tag beginning with `v` (for example, `v1.0.0`). GitHub Actions
sets up the Android SDK, builds the debug APK, and attaches
`MAIM-AI.apk` to that GitHub Release. The download link above always points to
the latest release asset and works after the first release is published.

Before tagging, configure these repository Actions secrets:

- `GOOGLE_SERVICES_JSON_BASE64`: the Base64-encoded Firebase Android config for
  this app (for example, `base64 -w0 app/google-services.json`).
- `ANTHROPIC_PROXY_URL`: the deployed HTTPS URL of the Firebase Claude function.

Also set the `ANTHROPIC_API_KEY` Firebase Functions secret and deploy the
Functions backend. The workflow validates its Firebase config and fails rather
than publishing an APK if required configuration is missing.
