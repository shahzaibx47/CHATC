# CHATC — Play Store Readiness Checklist

## Before you publish
- [ ] Replace placeholder support email / legal entity in `docs/PRIVACY_POLICY.md` and host it at a public URL (required in Play Console).
- [ ] Provide a real **Firebase project** and place your own `app/google-services.json` (do not reuse any other project).
- [ ] Configure **release signing** (`signingConfigs` + keystore outside repo); add release SHA-1/SHA-256 to Firebase.
- [ ] Update `CHATC_API_BASE_URL` if you have a trusted backend.
- [ ] Deploy Firestore + Storage rules and indexes (`firebase deploy --only firestore:rules,firestore:indexes,storage`).
- [ ] Enable App Check (Play Integrity) in Firebase and add debug tokens for internal testing.
- [ ] Enable Crashlytics and verify a test crash appears.
- [ ] Verify Phone Auth works in your target countries; configure test numbers/billing.
- [ ] Configure FCM push sending (Cloud Function/backend) and test message/call/update notifications.
- [ ] Review privacy policy disclosures: Messaging app, contacts access (if you add contact import), media/storage, notifications.
- [ ] Complete **Data safety** form: declare email, phone, name, messages, photos/videos, app diagnostics; encryption in transit = yes; E2EE = **no**; account deletion available in-app.
- [ ] Complete **Content rating** questionnaire (social/communication + user-generated content; moderation reporting exists in app/backend rules).
- [ ] Target API level: `targetSdk 35` (current requirement).
- [ ] Add adaptive launcher icons + feature graphic + screenshots (phone/tablet).
- [ ] Test on Android 8.0 (minSdk 26) and Android 15 devices, including permission flows (POST_NOTIFICATIONS, media picker, camera/mic if you add calls media).
- [ ] Verify account deletion works end-to-end and delete Firebase user/profile/username docs.
- [ ] Run `./gradlew :app:assembleRelease` (R8 enabled) and test release build; ensure ProGuard rules keep required classes.
- [ ] Check `./gradlew :app:testDebugUnitTest` and run `connectedDebugAndroidTest` on a device/emulator.

## Known gaps to disclose or complete
- WebRTC media for audio/video calls is **not bundled**; the UI says calling media is unavailable. Do not advertise working calls until WebRTC is implemented.
- E2EE is not implemented; do not claim it in the listing.
- Active sessions screen shows only current device (no server tracking).
- Per-user chat flags (pin/archive/mute) and message pin/star are local-only.
- Typing indicator cleanup and presence are best-effort.

## Permissions used (see AndroidManifest)
- `INTERNET`, `ACCESS_NETWORK_STATE` — sync/connectivity
- `POST_NOTIFICATIONS` (runtime, Android 13+) — notifications
- `USE_BIOMETRIC` — app lock
- `CAMERA` / `RECORD_AUDIO` only if you enable media capture features (currently call media not bundled; verify manifest before release)
- `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` handled via Android Photo Picker (no broad storage permission needed)
