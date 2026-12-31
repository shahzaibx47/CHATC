# CHATC — Encryption & Security Notes

## Current state (honest)

- **E2EE is NOT implemented and NOT active.** Messages, media URLs, profiles and updates are stored in your Firebase project (Firestore/Storage) and protected by Firebase Authentication + Security Rules + HTTPS transport (TLS). Do not advertise CHATC as end-to-end encrypted.
- **App lock**: optional BiometricPrompt gate backed by `AppLockManager` (in-memory, reset on cold start) and `SettingsRepository.appLockEnabled`.
- **Secrets**: no API keys or service credentials are hardcoded. Firebase config comes only from the developer-supplied `app/google-services.json` (not in the ZIP/repo). Custom backend base URL is a BuildConfig field with a placeholder.
- **Analytics**: off by default (`BuildConfig.ANALYTICS_ENABLED = false`); user opt-in via Privacy & Security screen.
- **Reports/moderation**: reports are write-only for clients (`reports` collection); reading requires Admin SDK/console.
- **Firebase App Check**: Play Integrity provider installed in Firebase mode (configure debug tokens for debug builds).

## Firestore / Storage rules

See `firebase/firestore.rules` and `firebase/storage.rules`:
- Users can read profiles of signed-in users; write only their own profile and own contacts/blocks subcollections.
- Chat documents/messages subcollections are readable/writable only by participants.
- Username registry documents are owned by their uid.
- Communities are readable by signed-in users; updates by admins.
- Calls/candidates only between caller and callee.
- Storage uploads are size-limited; avatars restricted to the owner's uid filename.

### Known rule trade-offs to tighten before production

- `updates/{id}` updates are allowed to any signed-in user so viewers/reactions work; restrict to specific fields (viewerIds/reactionsJson) or use a callable Cloud Function.
- Group/community avatar and chat media writes are restricted by size/path but not per-chat membership (Storage rules cannot easily read Firestore in all setups); move uploads behind a callable function or add membership checks where your rules version supports cross-service `firestore.get`.
- `users/{uid}` docs are readable by all signed-in users (needed for discovery/chat). Do not store private data in the user document; privacy filtering happens client-side (`User.visibleTo`). For stricter privacy, move sensitive fields to a protected subcollection.

## Roadmap (not done)

- End-to-end encryption (e.g., Signal Protocol / MLS) with key verification and multi-device key management.
- Server-side session/device tracking and remote logout.
- Cloud Functions for push notifications, moderation admin tooling, rate limiting.
