# CHATC — Firebase Setup Guide (Hinglish + English)

CHATC bina Firebase ke bhi **MOCK mode** me chalti hai (demo data, local Room, koi network nahi).
Jab aap `app/google-services.json` daalte ho aur rebuild karte ho, app automatically **FIREBASE mode** me switch ho jaati hai.
Koi secret ya key is repo me hardcoded nahi hai — sab kuch aapke Firebase project se aata hai.

---

## 1) Firebase project + Android app banayein

1. https://console.firebase.google.com par naya project banayein (e.g. `chatc-prod`).
2. Project Settings → **Add app → Android**.
3. Do Android apps register karein:
   - Release: package name **`com.chatc.app`**
   - Debug: package name **`com.chatc.app.debug`** (debug build me `.debug` suffix hai)
4. Har app ke liye **SHA-1** aur **SHA-256** add karein (Phone Auth, Google sign-in later, Play Integrity ke liye zaroori):
   ```bash
   # debug keystore
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
   # release keystore (apna path/alias use karein)
   keytool -list -v -keystore /path/to/release.jks -alias yourAlias
   ```
5. Firebase console se **`google-services.json`** download karein aur yahan rakhein:
   ```
   CHATC/app/google-services.json
   ```
   `app/build.gradle.kts` me check hai: agar file present hai to `com.google.gms.google-services` aur `com.google.firebase.crashlytics` plugins automatically apply hote hain. File na ho to MOCK mode rehta hai.
   > `google-services.json` ko public repo/ZIP me commit na karein (already `.gitignore` me exclude hai).

## 2) Authentication enable karein

Firebase Console → **Build → Authentication → Sign-in method**:

- **Email/Password** → Enable
- **Phone** → Enable (test numbers add kar sakte hain; SMS region policy India ke liye check karein)

App me implemented:
- Email sign-in / sign-up / password reset (`FirebaseAuthRepository`)
- Phone OTP (`PhoneAuthProvider` + `PhoneAuthOptions`; OTP screen already wired)
- Email verification link resend + "Verify" action
- Account deletion (re-auth required by Firebase if login is old)

## 3) Firestore enable + Rules/Indexes deploy karein

1. **Build → Firestore Database → Create database** (production mode recommended).
2. Rules deploy karein:
   ```bash
   # Option A: Firebase CLI
   npm i -g firebase-tools
   firebase login
   firebase init firestore   # project select karein, existing firebase/firestore.rules use karein
   firebase deploy --only firestore:rules,firestore:indexes
   ```
   Ya manually Console → Firestore → Rules me `firebase/firestore.rules` ka content paste karein.
3. `firebase/firestore.indexes.json` me filhaal koi custom composite index nahi chahiye (saari queries single-field ya array-contains hain, jo Firestore auto-index karta hai). Agar console kisi query ke liye index maange to us link par click karke create kar lein aur file me bhi add kar dein.

### Firestore data model (jo app use karti hai)

```
users/{uid}
  id, fullName, username, email?, phone?, photoUrl?, about,
  lastSeen, isOnline, emailVerified, phoneVerified, createdAt,
  privacyJson (JSON string of PrivacySettings), fcmTokens: [..]
  users/{uid}/contacts/{targetUid}
    userId, name, username, photoUrl?, phone?, addedAt
  users/{uid}/blocks/{targetUid}
    blockedAt

usernames/{username} = { uid, createdAt }        # unique username registry

chats/{chatId}
  id, type ("DIRECT" | "GROUP"), directKey? (sorted "uidA__uidB" for direct),
  title?, photoUrl?, participantIds: [...], adminIds: [...],
  createdBy?, description?, announcement?, inviteCode?,
  lastMessageId?, lastMessagePreview?, lastMessageAt,
  lastMessageSenderId?, lastMessageType?, createdAt
  chats/{chatId}/messages/{messageId}
    id, chatId, senderId, type (TEXT|IMAGE|VIDEO|VOICE|AUDIO|DOCUMENT|LOCATION|CONTACT),
    text, mediaUrl?, fileName?, fileSize?, durationMs?, mimeType?,
    replyToId?, replyPreview?, forwardedFrom?, isEdited, isDeletedForEveryone,
    reactionsJson, timestamp, editedAt?, status (SENT|DELIVERED|READ),
    readByJson, latitude?, longitude?, contactName?, contactPhone?
  chats/{chatId}/typing/{uid} = { isTyping, updatedAt }

communities/{communityId}
  id, name, description, photoUrl?, adminIds: [...], memberIds: [...],
  groupIds: [...], announcementGroupId?, inviteCode?, createdAt

updates/{updateId}
  id, authorId, authorName, authorPhoto?, type (TEXT|IMAGE|VIDEO),
  text, mediaUrl?, backgroundColor?, createdAt, expiresAt,
  viewerIds: [...], reactionsJson

calls/{callId}
  id, callerId, calleeId, type (AUDIO|VIDEO), status (RINGING|ACCEPTED|DECLINED|ENDED|MISSED),
  offer?, answer?, createdAt
  calls/{callId}/candidates/{candidateId}
    from, type ("ICE_CANDIDATE"), payload, createdAt

reports/{reportId}
  type ("user"|"group"|"message"), targetId, reason, reporterId, createdAt, status ("OPEN")
```

**Local-only in this build** (documented, not synced): chat pinned/archived/muted/unread counts, message pin/star, message "delete for me", typing cleanup, active sessions. Search uses the local Room mirror.

## 4) Cloud Storage enable karein

1. **Build → Storage → Get started** (bucket create karein).
2. `firebase/storage.rules` ka content Console → Storage → Rules me paste karein ya `firebase deploy --only storage` chalayein.
3. Upload paths jo app use karti hai:
   - `avatars/{uid}.jpg`
   - `group_avatars/{chatId}.jpg`
   - `community_photos/{communityId}.jpg`
   - `chat_media/{chatId}/{messageId}/{fileName}`
   - `updates/{updateId}/{photo|video}`

## 5) Cloud Messaging (FCM)

- Client side ready hai: `ChatcMessagingService` data-only pushes handle karti hai + notification channels (`chatc_messages`, `chatc_calls`, `chatc_updates`).
- FCM token login ke baad `users/{uid}.fcmTokens` (arrayUnion) me save hota hai.
- **Push bhejne ke liye server/Cloud Function chahiye** (is repo me Cloud Functions nahi hain). App expected data payload contract:
  - `type=message`: `chatId`, `title`, `body`, `isGroup` ("true"/"false")
  - `type=call`: `callId`, `callerName`, `callType` ("AUDIO"/"VIDEO")
  - `type=missed_call`: `callId`, `callerName`
  - `type=update`: `title`, `body`
- Notification privacy settings (preview off / lock-screen privacy) client par apply hoti hain.

## 6) App Check (Play Integrity) + Crashlytics

- `FirebaseBootstrap` Play Integrity App Check provider install karta hai jab Firebase configured ho. Debug builds ke liye Firebase Console → App Check → **Debug token** add karein (logcat me milta hai) warna Firestore/Storage requests reject ho sakti hain.
- Crashlytics plugin sirf `google-services.json` present hone par apply hota hai. Release build ke liye Firebase Console me Crashlytics enable karein.
- Analytics default **OFF** hai (`BuildConfig.ANALYTICS_ENABLED = false`). Privacy settings me user opt-in kar sakta hai; default collection off rehti hai.

## 7) Custom backend / API base URL (optional)

`app/build.gradle.kts` me:
```kotlin
buildConfigField("String", "CHATC_API_BASE_URL", "\"https://api.chatc.example.com/\"")
```
Isko apne trusted backend URL se replace karein (Retrofit `ChatcApi` / `BackendApi`). Abhi chat/calls/communities updates sab Firestore + Storage par chalte hain; custom API optional hai. Details: `docs/backend-api.md`.

## 8) Rebuild karein

```bash
./gradlew :app:assembleDebug
```
Build ke baad app FIREBASE mode me hai (`BackendMode.FIREBASE`), login screen Firebase Auth use karegi.
Wapas MOCK mode chahiye to `app/google-services.json` hata kar rebuild karein.

---

## Troubleshooting

- **App still in demo mode / MOCK data dikh raha hai**: `google-services.json` ka path `app/google-services.json` verify karein, clean build karein (`./gradlew clean :app:assembleDebug`). Debug build ke liye file me **`com.chatc.app.debug`** wala client bhi hona chahiye (dono package add karein).
- **PERMISSION_DENIED**: Rules deploy hue hain? App Check debug token add hai? User authenticated hai?
- **Phone OTP fails**: SHA-1/SHA-256 add hain? Billing/Blaze plan? Test number add kiya?
- **Storage 403 / CORS**: Storage rules bucket par deploy hue hain? `firebase deploy --only storage`.
- **Calls**: WebRTC media is build me nahi hai; call signaling docs create hote hain, lekin audio/video stream nahi hota. Call screen honest notice dikhati hai.
