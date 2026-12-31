# CHATC — Connect. Chat. Communicate.

Android messaging app (Kotlin, Jetpack Compose Material 3, MVVM + Clean Architecture, Hilt, Navigation Compose, Room, DataStore, WorkManager, Coil, Paging 3, Firebase).

## Features (implemented)

- **5 tabs**: Chats, Calls, Communities, Updates, Profile
- **Auth**: Email/password sign-in & sign-up, Phone OTP login, password reset, email verification, account deletion (Firebase Auth).
- **Messaging**: text, image, video, voice/audio, document, location, contact, replies, edit, delete-for-me / delete-for-everyone (60 min), reactions, pin/star (local), forward, typing indicator, read receipts, offline outbox with PENDING → UPLOADING → SENT / FAILED + retry.
- **Groups**: create, info, description/photo, announcement, add/remove participants, promote/demote admins, leave/delete, invite codes.
- **Calls**: call log, signaling via Firestore (`calls/{callId}` + ICE candidates). **WebRTC media is not bundled yet** — the call screen says so honestly.
- **Communities**: create, add/remove groups, announcement group, members/admins, invite codes.
- **Updates / Stories**: text / photo / video updates with 24h expiry, viewers, reactions, reply via DM.
- **Contacts**: contacts, blocked users, user search, username lookup, QR code sharing.
- **Privacy & Security**: privacy visibility settings, read receipts, app lock (BiometricPrompt), active sessions screen (honest: local device only in this build), analytics opt-in.
- **Search**: universal search (chats, messages, contacts, groups, communities).
- **Settings**: appearance (theme/wallpaper/bubble style), notifications, storage & cache, about/legal, blocked users.
- **Notifications**: FCM data-payload handler + notification channels, runtime POST_NOTIFICATIONS.
- **Offline-first**: Room is the local source of truth; WorkManager flushes pending messages.
- **Themes**: dark + light with brand palette (`#5145D9`, `#8B5CF6`, `#0B1020`, `#171E30`, `#F8FAFC`, `#94A3B8`).

## Backend configuration

Firebase Auth, Firestore, Storage, FCM, App Check, and Crashlytics are enabled via `app/google-services.json` and `app/build.gradle.kts`.

## Build & run

```bash
# Requirements: JDK 17+ (built/tested with JDK 21), Android SDK (compileSdk 35)
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Enable Firebase (you connect Firebase yourself)

See **[FIREBASE_SETUP.md](FIREBASE_SETUP.md)**. In short:

1. Create a Firebase project and an Android app for `com.chatc.app` (plus debug `com.chatc.app.debug`).
2. Download `google-services.json` and place it at `app/google-services.json`.
3. Enable **Email/Password** and **Phone** sign-in providers.
4. Deploy `firebase/firestore.rules`, `firebase/storage.rules` and `firebase/firestore.indexes.json`.
5. Enable Cloud Storage, Cloud Messaging, App Check (Play Integrity) and Crashlytics.
6. Rebuild — the app automatically switches to FIREBASE mode.

No keys/secrets are committed. Firebase config lives only in your local `app/google-services.json` (excluded from git/ZIP).

## Project layout

```
app/src/main/java/com/chatc/app/
  core/            # common, database (Room), datastore, security, navigation, notifications, network, work
  domain/          # models + repository interfaces (Clean Architecture)
  data/
    mapper/        # JSON codec + entity <-> domain mappers
    remote/api/    # REST API repository implementations
    remote/firebase/ # FIREBASE implementations (Auth, Firestore, Storage)
    repository/    # DefaultSearchRepository
  di/              # Hilt modules (AppModule, RepositoryModule)
  feature/         # Compose screens + ViewModels (authentication, chats, messages, groups, calls, communities, updates, contacts, profile, settings, privacy, search, main)
firebase/          # Firestore rules, Storage rules, indexes
docs/              # architecture, encryption, privacy policy, Play Store checklist, backend API
```

## Verified in this workspace

- `gradle :app:compileDebugKotlin --offline` — passes
- `gradle :app:testDebugUnitTest` — passes
- `gradle :app:assembleDebug --offline` — passes
- `gradle :app:compileDebugAndroidTestKotlin` — passes (smoke test included; run on device/emulator with `connectedDebugAndroidTest`)

## Honest limitations (not faked)

- **WebRTC media is not bundled**: Firestore signaling (call documents, offer/answer fields, ICE candidate subcollection) works, but there is no peer connection/audio/video capture in this build. The call screen tells the user clearly.
- **E2EE is not implemented/active**: transport is TLS via Firebase; do not claim end-to-end encryption. See `docs/ENCRYPTION.md`.
- **Per-user chat prefs** (pinned, archived, muted, unread counts, message pin/star) are local to the device in this build.
- **Active sessions** screen only shows the current device; server-side session tracking is not implemented.
- **Cloud Functions / FCM push sending**: push notifications require a server/Cloud Function that sends data-only FCM messages on new Firestore docs; the client receiver + payload contract are implemented and documented.
- **Search** runs against local Room mirror + user lookup, not a dedicated search service.
