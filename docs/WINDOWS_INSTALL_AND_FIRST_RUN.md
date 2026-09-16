# Windows installation and first VoiceShield run

This guide assumes no previous Android Studio experience. Android Studio is the official program used to open, build, install, and debug Android applications. Visual Studio Code alone cannot build this Android project.

## 1. Install Android Studio on drive E

Official download: <https://developer.android.com/studio>

As of 24 August 2026, the recommended stable Windows release is Android Studio Quail 3 | 2026.1.3 Patch 1.

1. On the official page, choose the **Windows 64-bit `.exe` installer**.
2. Accept the license and download it.
3. Double-click the downloaded installer.
4. Keep **Android Studio** and **Android Virtual Device** selected. You can omit the emulator image later because the real S23 FE is the primary test device.
5. If the installer asks for an installation location, use:

   ```text
   E:\Android\Android Studio
   ```

6. Start Android Studio. In the Setup Wizard choose **Custom** when offered and set the Android SDK location to:

   ```text
   E:\Android\Sdk
   ```

7. Finish the wizard and allow the required downloads.

If the EXE does not allow the preferred program location, the IDE itself may remain in its default location, but make sure the large Android SDK is placed on E. Do not install a large emulator image yet.

## 2. Install the components VoiceShield needs

From the Android Studio Welcome screen select **More Actions → SDK Manager**. If a project is already open, use **Tools → SDK Manager**.

Install:

- **SDK Platforms → Android API 37**
- **SDK Tools → Android SDK Build-Tools 36.0.0 or newer**
- **Android SDK Platform-Tools**
- **Android SDK Command-line Tools (latest)**

Click **Apply**, accept the licenses, and wait until installation finishes. VoiceShield compiles with API 37 but targets Android 16/API 36, which matches the S23 FE.

## 3. Extract and open VoiceShield

1. Extract the downloaded VoiceShield ZIP to:

   ```text
   E:\Projects\VoiceShield
   ```

2. Open that location in File Explorer. The correct project folder is the one that directly contains:

   ```text
   settings.gradle.kts
   build.gradle.kts
   gradlew.bat
   app
   ```

3. Start Android Studio and click **Open**.
4. Select that exact project folder—not the ZIP file and not only the `app` folder.
5. If Android Studio asks whether to trust the project, choose **Trust Project**.
6. Wait for **Gradle Sync** to finish. The first sync downloads dependencies and may take several minutes.

If a red error appears, take one screenshot showing the complete error in the Build panel and send it before changing project files.

## 4. Prepare the Samsung S23 FE

1. Open **Settings → About phone → Software information**.
2. Tap **Build number** seven times.
3. Enter the phone PIN if requested.
4. Return to Settings and open **Developer options**.
5. Enable **USB debugging**.
6. Connect the phone to the laptop with a data-capable USB cable.
7. On the phone, approve **Allow USB debugging** and select **Always allow from this computer** if it is your trusted laptop.

## 5. Install the test app

1. Look at the device menu near the top of Android Studio.
2. Select the Samsung S23 FE.
3. Select the `app` run configuration.
4. Press the green **Run ▶** button.
5. Wait for VoiceShield to open on the phone.

The name under the phone icon will be **VoiceShield**. The hidden application ID is `com.voiceshield.mobile`; it is not displayed as the app name.

## 6. First simple file test

Before testing a phone call:

1. Put any short M4A, MP3, or WAV test recording on the phone.
2. Open VoiceShield.
3. Tap **Import recording**.
4. Choose the audio file.
5. Open the imported call and tap **Play complete recording**.
6. Close and reopen VoiceShield to confirm the recording remains listed.

## 7. Samsung cellular-call test

Use only a call where everyone agrees to recording.

1. Make or receive a 30–60 second test call.
2. During the call, use Samsung Phone's **Record** button.
3. End the call.
4. Open **Samsung Phone → More (⋮) → Settings → Record calls → Recorded calls**.
5. Play the file once to confirm both voices are audible.
6. Touch and hold the recording, tap **Share**, and choose **VoiceShield**.
7. VoiceShield should open and store the recording with the route **Shared from another app**.

If VoiceShield is not shown in the share menu, open the recording through Samsung Voice Recorder/My Files, share it from there, or use **Import recording** inside VoiceShield.

## 8. What to send back after the test

Send:

1. A screenshot of the Android Studio project after Gradle Sync.
2. A screenshot of VoiceShield open on the S23 FE.
3. Whether the simple file import passed.
4. Whether the Samsung call recording contained both voices.
5. Whether **Share → VoiceShield** appeared.
6. Any complete error screenshot.
