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
`app/google-services.json` before building. Firebase Authentication Phone
sign-in must also be enabled in the Firebase project.

```sh
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Rename it to
`MAIM-AI.apk` if you want to attach it to a release.

## Cross-app screen help and Google learning

Open **Security → Set Up Cross-App Screen Helper** and enable MAIM in Android's
Accessibility settings. A small MAIM bubble then appears in other apps. MAIM
reads accessible, non-editable visible text only when you tap the bubble; it
does not capture screenshots, click, or type. Review the preview before asking
for an explanation. If Claude is selected, the reviewed screen text is sent to
that configured cloud provider only after you choose **Explain Screen**. If
ElevenLabs voice is enabled, the generated spoken reply is also sent to
ElevenLabs.

To learn a topic from a page, enter it in **Briefing → Learn this topic with
Google**. Google opens visibly; choose a result, tap the MAIM bubble, review the
page preview, and select **Learn Page**. MAIM saves only a short summary to its
mind (and may sync that summary through an already-connected MAIM cloud
account); it does not crawl Google or copy a page in the background.
Accessibility text availability varies by app, and secure or inaccessible
views may not be readable.

## GitHub Codespaces

Open **Briefing → GitHub Codespaces App Workspace**, enter a GitHub repository
URL, and explicitly tap **Open Repo Workspace** (or browse templates). GitHub
sign-in, the cloud terminal, preview, builds, and installation are handled in
the external browser/Codespaces session. MAIM does not receive a GitHub token
or execute/inspect remote terminal commands. Codespaces usage may incur GitHub
charges; review commands and confirm APK installation in Android yourself.

Hindi, English, Hinglish, and automatic language modes are available in
Security settings. Hindi is the default for new installs. The optional
**Playful Flirting** setting adds a light, respectful tone to casual chats and
stays off by default; serious topics remain focused.

When **Continuous Conversation** or the wake phrase is enabled, MAIM keeps a
microphone foreground service running with an ongoing Android notification.
Turn off both listening options in Security settings to stop background
listening. Speech recognition is provided by Android; whether recognition audio
is processed online depends on the selected speech service and device settings.

The optional ElevenLabs voice uses the configured voice ID online and sends
spoken response text to the provider. The voice ID itself cannot work offline;
Android's downloaded on-device Hindi voice is used when the network/service is
unavailable. Configure the `ELEVENLABS_API_KEY` Firebase Functions secret
before deploying `speakWithElevenLabs`:

```sh
firebase functions:secrets:set ELEVENLABS_API_KEY
firebase deploy --only functions:speakWithElevenLabs
```

## Owner phone access

The app requires SMS verification the first time on a device, after signing
out, or after app data is cleared/reinstalled. Firebase keeps the verified
session for later launches, while the local PIN/biometric gate protects access.
Enable **Biometric Unlock** in Security to use a fingerprint or other biometric
already enrolled in Android settings; the PIN remains available as a fallback.
The app also checks owner authorization through the `verifyOwnerPhone` Firebase
Function. Enable **Phone** in Firebase Authentication, then store the owner's
E.164 phone number as a Functions secret instead of putting it in the APK or
repository:

```sh
firebase functions:secrets:set OWNER_PHONE_NUMBER
firebase deploy --only functions:verifyOwnerPhone
```

For Phone Auth and reliable app updates, create a stable Android signing
keystore and add its SHA-1 and SHA-256 fingerprints to the Firebase Android app.
Keep the keystore private; configure these GitHub Actions secrets for releases:
`DEBUG_KEYSTORE_BASE64`, `DEBUG_KEYSTORE_PASSWORD`, `DEBUG_KEY_ALIAS`, and
`DEBUG_KEY_PASSWORD`. The same keystore must be used for every release.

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

Also set the `ANTHROPIC_API_KEY` Firebase Functions secret and deploy the
Functions backend. The workflow validates its Firebase config and fails rather
than publishing an APK if required configuration is missing.
