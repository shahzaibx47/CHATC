# CHATC — Architecture

## Layers

- **Presentation (`feature/`)**: Jetpack Compose (Material 3) screens + `ViewModel`s using StateFlow, `collectAsStateWithLifecycle`. One package per feature (authentication, chats, messages, groups, calls, communities, updates, contacts, profile, settings, privacy, search, main). Navigation is centralized in `core/navigation/ChatcNavHost.kt` + `Routes.kt`.
- **Domain (`domain/`)**: pure Kotlin models (`User`, `Chat`, `Message`, `CallSession`, `Community`, `Update`, `Contact`, `PrivacySettings`, ...) and repository interfaces. No Android/Firebase imports.
- **Data (`data/`)**:
  - `data/mapper/Mappers.kt` — `JsonCodec` (lists/reactions/privacy stored as JSON columns) and entity ↔ domain mappers.
  - `data/remote/api/` — REST API repository implementations.
  - `data/remote/firebase/` — Firebase implementations:
    - `FirebaseAuthRepository` (Firebase Auth email/password + phone OTP + Firestore profile + `usernames` registry)
    - `FirebaseUserRepository` (users mirror, profile, privacy, presence, FCM tokens)
    - `FirebaseChatRepository` (chats mirror, group admin ops, read receipts, typing writes, invite codes)
    - `FirebaseMessageRepository` (Room-first outbox, Storage uploads, Firestore messages, edits/reactions/deletes/forward, source of paged UI)
    - `FirebaseCallRepository` (Firestore signaling docs + ICE candidates; no WebRTC media)
    - `FirebaseCommunityRepository`, `FirebaseUpdateRepository`, `FirebaseContactRepository`, `FirebaseModerationRepository`
    - `FirebaseStorageRepository` (Firebase Storage upload/delete + local persist copy)
    - `FirebaseInitializer` (eagerly resolves repositories so snapshot listeners start)
  - `data/repository/DefaultSearchRepository` (universal search over Room + user lookup).
- **Core (`core/`)**:
  - `database/` Room entities + DAOs (`users`, `chats`, `messages`, `call_logs`, `communities`, `updates`, `contacts`, `blocked_users`). Room is the local source of truth for every screen.
  - `datastore/` Settings + session persistence (DataStore Preferences).
  - `security/` app lock (in-memory gate + BiometricPrompt).
  - `notifications/` FCM service, notification channels, `NavigationBus`.
  - `common/` `FirebaseBootstrap`, connectivity monitor, validators, date utils, constants.
  - `network/` Retrofit `ChatcApi` + `BackendApi` abstraction (`RetrofitBackendApi`).
  - `work/` `MessageSyncWorker` + `SyncManager` (WorkManager flushes pending outbox).
- **DI (`di/`)**: Hilt `AppModule` (Room, WorkManager deps, networking, connectivity) and `RepositoryModule` (wires repository interfaces to their concrete implementations).
- **Data flow / offline-first**:
  1. UI writes to repositories → repositories write to Room immediately.
  2. For sends, a local `PENDING` message is queued; a per-chat coroutine mutex processes the queue (`PENDING → UPLOADING (Storage) → SENT` or `FAILED` with retry). WorkManager retries pending messages.
  3. Firestore snapshot listeners mirror remote docs into Room, preserving local-only fields (pinned/starred, local URIs, pending state).
  4. Paging 3 reads directly from Room (`messages` ordered by timestamp).

## Backend initialization

`FirebaseBootstrap.initialize()` initializes Firebase using `app/google-services.json`. The Firebase Gradle plugins are applied in `app/build.gradle.kts` when `app/google-services.json` exists.

## Theming

`core/theme` provides dark and light Material 3 color schemes with brand colors (#5145D9 primary, #8B5CF6 secondary, #0B1020 background, #171E30 surface, #F8FAFC on-background, #94A3B8 secondary text), plus user-selectable theme mode, chat wallpaper and bubble style persisted in DataStore (`ChatcTheme(themeMode, bubbleStyle)`).
