# Samsung S23 FE — Week 4 test plan

Target: Samsung Galaxy S23 FE, Android 16, One UI 8.5.

Use only your own recordings or calls where all participants explicitly agree to recording. Call-recording law and feature availability depend on country, region, carrier, and call type.

## A. Device preparation

1. Charge the phone above 40%.
2. Open **Settings → About phone → Software information** and capture a screenshot showing Android 16 and One UI 8.5.
3. Open **Samsung Phone → menu (⋮) → Settings**.
4. Record whether **Record calls** or **Auto record calls** appears. Take a screenshot without showing a real phone number.
5. Enable **Developer options → USB debugging** for installation from Android Studio.

## B. Basic import test — must pass

1. Install the VoiceShield debug build.
2. Prepare three short consenting test files: M4A, MP3, and WAV if available.
3. Tap **Import recording** and select each file.
4. Confirm each appears in **Calls** after the app is closed and reopened.
5. Open each record, play the complete private copy, and verify name, duration, size, time, and capture route.
6. Confirm Android Settings shows no microphone, contacts, call-log, or broad file permission for VoiceShield.

Expected: all supported audio is copied into VoiceShield and remains listed after relaunch.

## C. Samsung share test — preferred cellular route

If **Record calls** is available:

1. Call a second test phone; both participants must agree to the recording.
2. Record a 30–60 second call containing normal conversation only.
3. End the call and play the recording in Samsung Phone to confirm both sides are audible.
4. Use Samsung's share option and choose **VoiceShield**.
5. Verify VoiceShield labels the capture route **Shared from another app**.

If VoiceShield does not appear in Samsung Phone's share sheet, save/share the recording to My Files and then import it with VoiceShield. Document the exact screens; this is a device/region result, not an app failure.

## D. Long-file storage test

1. Import a consenting 20–30 minute audio file.
2. Time the import and note file size.
3. Reopen VoiceShield and confirm the entry remains available.
4. Check that the phone remains responsive and storage usage is reasonable.

Expected: import succeeds up to the current 500 MB safety limit. Analysis is not expected in Week 4.

## E. Call-screening metadata spike — optional

1. Open **Settings** in VoiceShield.
2. Tap **Enable test role** and approve the Android call-screening role.
3. Receive a consenting test call.
4. Confirm the call is not blocked or silenced.
5. Return to VoiceShield Settings and confirm a last-event timestamp/direction appears.

Expected: metadata event appears; no conversation audio appears. Restore the previous call-screening app after the test if desired.

## Evidence to collect for the weekly report

- Android/One UI version screenshot.
- Samsung Phone recording-setting screenshot.
- VoiceShield home screen and imported call detail.
- Permissions screen showing restricted permissions are absent.
- Test table: format, duration, size, import result, both sides audible, notes.
- Any error message and exact reproduction steps.
