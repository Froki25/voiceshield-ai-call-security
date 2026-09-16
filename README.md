# VoiceShield — Semester 2 Android prototype

VoiceShield is moving from an 8-second microphone demonstration to a full-call, evidence-based scam analysis application. This repository now contains the Week 7 Android build for the university demonstration and the future Google Play codebase.

## Current Week 7 capabilities

- Android 16 (API 36) Jetpack Compose application.
- Imports M4A, MP3, WAV, OGG, AMR, AAC, 3GP, and Opus recordings through Android's file picker.
- Appears in the Android share sheet for `audio/*`, so a supported Samsung call recording can be shared directly to VoiceShield.
- Copies selected audio into app-private storage and stores a persistent call record.
- Plays the complete private copy from the call-detail screen for capture verification.
- Reads the person name and original call time from common Samsung recording filenames.
- Groups repeated recordings into a private call history for each person.
- Allows the user to correct a person name without contacts permission.
- Migrates the Week 4 stored record automatically; the existing audio is not deleted.
- Excludes recordings and call records from Android cloud backup/device transfer.
- Includes an optional `CallScreeningService` metadata spike that immediately allows every call.
- Preserves the Semester 1 Faster-Whisper + Ollama/Gemma Python demonstration under `analysis-engine/legacy_prototype`.
- Defines the new timestamped analysis contract under `analysis-engine/contracts`.

## Honest platform boundary

A normal third-party Android application cannot reliably capture both sides of an ordinary cellular call. Android documents that capturing the voice-call stream requires a privileged, pre-installed application with `CAPTURE_AUDIO_OUTPUT`. `CallScreeningService` can screen call metadata, but it does not provide conversation audio.

This build therefore uses a replaceable `CaptureAdapter`:

1. Samsung/OEM-supported recording shared by the user — preferred real-device route.
2. Android file import — reliable fallback and automated test route.
3. Controlled VoIP — later demonstration route if OEM recording is unavailable.
4. Direct SIM-call capture — deliberately not claimed or implemented.

Official references:

- Android audio-input sharing: <https://developer.android.com/media/platform/sharing-audio-input>
- Android `CallScreeningService`: <https://developer.android.com/reference/android/telecom/CallScreeningService>
- Samsung call recording: <https://www.samsung.com/us/support/answer/ANS10004613/>

## Project layout

```text
VoiceShield/
├── app/                              Android application
│   └── src/main/java/.../
│       ├── capture/                  Replaceable audio-source boundary
│       ├── data/                     Private recording index and risk model
│       ├── screening/                Metadata-only Android role experiment
│       └── ui/                       Compose screens
├── analysis-engine/
│   ├── legacy_prototype/             Semester 1 code, preserved for reference
│   └── contracts/                    Full-call analysis JSON contract
└── docs/                             Architecture and S23 FE test plan
```

## Open and run on the Samsung S23 FE

If Android Studio is new to you, start with the exact beginner walkthrough in `docs/WINDOWS_INSTALL_AND_FIRST_RUN.md`.

The laptop shown in the project material is suitable: Intel i9-11900H, RTX 3060 Laptop GPU, 16 GB RAM, and Windows 11. Put Android Studio, the project, models, and recordings on drive E where possible; drive C is approximately 92% full. Clean some space and use adequate cooling before long Whisper tests.

1. Install the current stable Android Studio.
2. In **Tools → SDK Manager**, install **Android SDK Platform 37** and **Build-Tools 36.0.0 or newer**. The app compiles with the current toolkit but deliberately targets Android 16 (API 36) for the S23 FE test.
3. Open this `VoiceShield` folder and allow Gradle sync to finish. The project uses JDK 17, AGP 9.3.0, Gradle 9.5.0, and Compose BOM 2026.08.00.
4. On the S23 FE, enable **Developer options → USB debugging** and accept the computer fingerprint.
5. Select the phone as the run target and run the `app` debug configuration.
6. In VoiceShield, tap **Import recording** and choose an audio file.

For the first cellular-call test, follow `docs/S23_FE_WEEK4_TEST_PLAN.md` and use only a call where every participant agrees to recording.

## Build like a future Play app

Use the same source code for device and Play testing:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
.\gradlew.bat bundleRelease
```

- `assembleDebug` produces a quickly installable university-test APK.
- For Google Play, create and protect your own upload key in Android Studio, then generate a signed release AAB.
- Upload the AAB to **Play Console → Testing → Internal testing** before any public release.
- Internal testing verifies Play delivery and installation but does not guarantee production policy approval.

The current permanent application ID candidate is `com.voiceshield.mobile`. The visible phone/Play name remains simply **VoiceShield**. Confirm the ID before the first Play upload because changing it afterward creates a different app.

Follow `docs/PLAY_TESTING_PATH.md` for the exact debug APK → signed AAB → Play Internal testing sequence.

## Security and Play choices

The Week 7 manifest does **not** request:

- `RECORD_AUDIO`
- `READ_CALL_LOG`
- `READ_CONTACTS`
- broad storage access
- Accessibility Service access
- root or privileged call-audio permissions

The app receives a recording only after an explicit file selection or share action. It copies the file immediately, so it does not depend on permanent access to another application's storage.

## Semester 1 analysis baseline

The old code remains useful for confirming the pipeline: microphone → Faster-Whisper → Gemma/Ollama → JSON. It must not yet drive user-facing decisions because it:

- records a fixed short microphone clip rather than a complete call;
- discards Whisper segment timestamps;
- marks any occurrence of words such as “OTP” or “password” as SCAM, including safety advice;
- uses fragile JSON and string fallbacks;
- treats the model output as an automatic `BLOCK` decision;
- forces Whisper to CPU despite the available RTX 3060.

The next analysis version will work on chunks, keep timestamps, distinguish a request from a warning, aggregate evidence across calls, and produce advisory Low/Medium/High risk rather than an automatic accusation.

## Week 7 acceptance checklist

- [ ] Project opens and syncs in Android Studio.
- [ ] Debug app installs on the S23 FE (Android 16 / One UI 8.5).
- [ ] M4A/MP3/WAV recording imports successfully.
- [ ] Sharing an audio file to VoiceShield imports it.
- [ ] Imported recording remains listed after relaunch.
- [ ] Duration, size, import time, and capture route are visible.
- [ ] App requests none of the restricted permissions listed above.
- [ ] Samsung **Record calls** availability is documented for this device/region.
- [ ] Optional call-screening role is tested and clearly shown to provide metadata only.
- [ ] The existing Week 4 recording remains available after installing the update.
- [ ] A Samsung filename such as `Call Lubna_260824_190051.m4a` creates a Lubna profile.
- [ ] Two calls with the same person appear in one history, newest first.
- [ ] A wrong or unknown person name can be corrected manually.
