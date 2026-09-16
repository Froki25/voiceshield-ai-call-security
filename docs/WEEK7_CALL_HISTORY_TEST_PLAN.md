# Week 7 - People and call history test

This update keeps the same `com.voiceshield.mobile` application ID and updates the
existing app. Do not uninstall VoiceShield before testing, because uninstalling removes
its private recordings.

## Install the update

1. Open this VoiceShield project in Android Studio.
2. Enable USB debugging on the Samsung S23 FE.
3. Connect the phone and press **Run** for the `app` configuration.
4. Android should update the existing VoiceShield installation and keep its stored call.

## Check the existing call

1. Open **Calls**.
2. Confirm the old recording appears under a person name.
3. If the Samsung file was named `Call Lubna_260824_190051.m4a`, confirm the profile is
   **Lubna** and the call date is 24 August 2026.
4. Open Lubna, open the call, and confirm **Play complete recording** still works.

## Check repeated-call grouping

1. Record or prepare a second consensual test call with the same person.
2. Share the recording to VoiceShield.
3. Return to **Calls**.
4. Confirm both recordings appear inside the same person profile, newest first.

## Check name correction

1. Open a call.
2. Tap the edit icon beside the person name.
3. Enter the correct name and press **Save**.
4. Return to **Calls** and confirm the corrected grouping is shown.

## Pass conditions

- Existing recordings remain available after the update.
- Samsung filenames produce the correct person and original call time.
- Repeated calls from the same person are grouped together.
- Unknown calls are not incorrectly grouped together.
- A person name can be corrected manually.
- Complete playback still works.
- No contacts, call-log, microphone, accessibility, or broad-storage permission is added.
