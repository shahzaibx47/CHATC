# CHATC — Release Notes v1.0.0

## What's new in 1.0.0
- Complete 5-tab Compose UI: Chats, Calls, Communities, Updates, Profile.
- Email/password auth, phone OTP, password reset, email verification, account deletion.
- Messaging with media, replies, edits, delete for me/everyone, reactions, pin/star, forward, typing, read receipts and offline outbox + WorkManager sync.
- Groups with admin roles, announcements, invite codes, and community integration.
- Communities and 24-hour Updates/Stories with viewers and reactions.
- Contacts, blocked users, discovery search, QR profile sharing.
- Privacy & security settings, app lock (BiometricPrompt), appearance settings, storage tools.
- Notifications via FCM data payloads + notification channels.
- Dual backend mode: MOCK demo (no Firebase needed) and FIREBASE (auto-enabled by adding `app/google-services.json`).

## Known limitations
- WebRTC audio/video media is not yet bundled; call signaling works but media is not streamed.
- End-to-end encryption is not active.
- Pinned/archived/muted chats, unread counts, and message pin/star are local-only.
- Active sessions screen shows only the current device.
- Push notification sending requires your own Cloud Function/backend.
