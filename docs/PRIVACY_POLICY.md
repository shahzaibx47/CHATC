# CHATC Privacy Policy (Template)

_Last updated: 2026-12-17_

CHATC ("we", "our") provides messaging, calling, communities and status updates. This policy explains what data the app processes.

## Data we collect
- **Account data**: name, username, email address, phone number, profile photo, about text, password (handled by Firebase Authentication; we never see plaintext passwords).
- **Content**: messages (text, media files, voice notes, location/contact cards you send), group and community details, updates/stories, and call signaling metadata.
- **Contacts & blocks**: contacts you add inside the app and users you block.
- **Device data**: FCM push token, online/last-seen presence, basic diagnostics (Crashlytics if enabled in your Firebase project).
- **Analytics**: optional and **off by default**; only enabled if you opt in and the build enables it.

## How we use data
- To deliver messages, calls signaling, updates and community features.
- To show your profile, presence and read receipts according to your privacy settings.
- To prevent abuse and handle reports (reports are reviewed by moderators).

## Storage and sharing
- Data is stored in the Firebase project configured by the app distributor (Google Cloud Firestore / Cloud Storage) and locally on your device.
- We do not sell personal data. Data is shared with service providers (Google Firebase) solely to operate the app.
- Messages are transmitted over HTTPS/TLS. **End-to-end encryption is not enabled in this version**, so Firebase (the service provider) can technically access stored data.

## Your choices
- Privacy settings: last seen, online status, profile photo, about, read receipts, group invites and update visibility.
- Block users, delete chats/messages, delete your account (removes your profile and username; local data is cleared on sign-out/uninstall).
- Push notifications and analytics can be disabled in settings.

## Data retention
- Updates/stories expire after 24 hours.
- Account data is kept until you delete your account. Backups/logs may be retained by Firebase per Google's policies.

## Children
CHATC is not directed at children under the age required in your jurisdiction.

## Contact
Replace this section with your support email and legal entity details before publishing to Google Play.
