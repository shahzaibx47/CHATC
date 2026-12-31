# CHATC Backend API (Optional Custom Backend)

The app works with Firebase (Auth, Firestore, Storage, FCM) only. A custom trusted backend is optional (calls/WebRTC TURN, admin/moderation, push fan-out, search). The client has a Retrofit interface `ChatcApi` (`core/network/`) exposed as `BackendApi`:

- `BackendMode.MOCK` → `MockBackendApi` (local stub)
- `BackendMode.FIREBASE` → `RetrofitBackendApi` pointing at `BuildConfig.CHATC_API_BASE_URL`

Replace the placeholder base URL in `app/build.gradle.kts`:

```kotlin
buildConfigField("String", "CHATC_API_BASE_URL", "\"https://api.chatc.example.com/\"")
```

Never ship privileged credentials in the app. Authenticate API calls with the Firebase ID token (`FirebaseAuth.getInstance().currentUser?.getIdToken(...)`) as `Authorization: Bearer <token>` in an OkHttp interceptor when you add endpoints.

## Suggested endpoints for future backend work

- `POST /reports` — moderation queue (currently client writes `reports` collection directly)
- `POST /calls/turn-credentials` — short-lived TURN credentials for WebRTC
- `POST /notifications/send` — FCM fan-out (or use a Firestore-triggered Cloud Function)
- `GET /admin/users`, moderation actions — admin-only interface (not in app)

## FCM data payload contract (client receiver implemented)

Data-only FCM message (`data` map):

| type | fields |
|------|--------|
| `message` | `chatId`, `title`, `body`, `isGroup` ("true"/"false") |
| `call` | `callId`, `callerName`, `callType` ("AUDIO" or "VIDEO") |
| `missed_call` | `callId`, `callerName` |
| `update` | `title`, `body` |

Tokens are stored at `users/{uid}.fcmTokens` (array). Client notification behavior respects notification settings (preview off → generic body; lock-screen privacy; sound/vibration toggles; group notifications toggle).
