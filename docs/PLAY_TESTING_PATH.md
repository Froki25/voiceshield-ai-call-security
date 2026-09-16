# Google Play-style testing path

VoiceShield should use one codebase but two delivery checks. A USB-installed debug APK proves the feature works on the S23 FE. A signed AAB in Play Internal testing proves Google Play can deliver the release build to approved testers.

## Before the first Play upload

1. Confirm the final application ID. Current candidate: `com.voiceshield.mobile`; the visible app name is **VoiceShield**.
2. Create the Play Console app under the account that will own VoiceShield.
3. In Android Studio, use **Build → Generate Signed App Bundle or APK → Android App Bundle**.
4. Create an upload key that Ibrahim controls. Do not put the `.jks`, its passwords, or `keystore.properties` in this repository or chat.
5. Keep Google Play App Signing enabled unless the university has a different documented requirement.

## Test sequence

| Stage | Artifact | Purpose | Result required |
|---|---|---|---|
| Local development | Debug APK | Fast feature and USB testing | Imports, share handling, playback, persistence work on S23 FE |
| Release check | Release AAB | Verify shrinking/release configuration | `bundleRelease` completes with the upload key |
| Play Internal testing | Signed AAB | Verify Play delivery and updates | Tester installs from Play link and completes the S23 plan |
| Later closed/production path | Signed AAB | Policy and broader readiness | Privacy, declarations, data safety, stability, and account testing rules pass |

## Internal testing steps

1. In Play Console, open **Testing → Internal testing**.
2. Create a release and upload the signed `app-release.aab`.
3. Add the university tester email list or Google Group.
4. Review release notes and roll out to Internal testing.
5. Open the opt-in/test link on the S23 FE using an approved Google account.
6. Install VoiceShield from Google Play and repeat `S23_FE_WEEK4_TEST_PLAN.md`.
7. Increase `versionCode` for every later AAB upload.

Internal testing supports rapid delivery to a limited tester group, but it is not proof that production review will approve the app. Treat the direct-call-audio limitation, consent flow, privacy notice, permissions, and Data safety answers as production work items.

Official references:

- Internal testing: <https://support.google.com/googleplay/android-developer/answer/9845334>
- Internal app sharing: <https://support.google.com/googleplay/android-developer/answer/9844679>
- Personal-account testing requirements: <https://support.google.com/googleplay/android-developer/answer/14151465>
