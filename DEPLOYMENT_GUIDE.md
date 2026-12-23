# Ludo Crown — Deployment & Installation Guide

## 1. Project Deliverables
- **Android App (Kotlin + Jetpack Compose + Material 3)**: `/app/`
- **Firebase Database & Security Rules**: `/firebase-blueprint.json`, `/firestore.rules`, `/firestore.test.js`, `/firebase.json`
- **Node.js + Socket.IO Reference Backend**: `/backend/server.js`, `/backend/package.json`
- **Mobile-Friendly React Web Admin Dashboard**: `/admin-web/index.html`

## 2. Live Firebase Configuration
- **Project ID**: `gen-lang-client-0448536506`
- **Firestore Database ID**: `ai-studio-android-ludoking-15268607-8457-4e3d-a2ec-57c7c8d4dc8a`
- **Application ID**: `com.aistudio.ludocrown.krxmpz`
- **Verified Admin Account**: `SHAHIDIMC786@gmail.com` (also expandable via `/admins/{uid}` documents)

## 3. Running & Installing the Android APK
1. Open the AI Studio **Settings / Export** menu to build & download the signed APK/AAB (or run `./gradlew :app:assembleDebug` locally).
2. Transfer `app-debug.apk` to any Android 10+ (API 29+) phone (minSdk supported is API 24 / Android 7.0+).
3. Allow *Install unknown apps* when prompted and install **Ludo Crown**.
4. Offline modes (**vs AI**, **Pass & Play 2/3/4P**, **2v2 Teams**) launch immediately with no internet or login required.
5. Tap **Sign in with Google** to unlock **Online Multiplayer**, **Private Room Codes**, **Public Matchmaking**, **Cloud Leaderboard**, **Match History**, and the **Remote Admin Console** (for admin accounts).

## 4. Deploying the Standalone Web Admin Dashboard
1. Open `/admin-web/index.html` and replace `REPLACE_WITH_WEB_API_KEY` with your Firebase Web App API key from **Firebase Console → Project Settings → General**.
2. Host `/admin-web/` on Firebase Hosting, Vercel, or Netlify.
3. Ensure your domain is listed in **Firebase Console → Authentication → Settings → Authorized domains**.
4. Sign in with `SHAHIDIMC786@gmail.com`. Every action is permanently recorded in `adminAuditLogs`.

## 5. Deploying the Optional Node.js + Socket.IO Server
```bash
cd backend
npm install
export ADMIN_API_TOKEN="your-strong-random-secret"
npm start
```
Deploy to Cloud Run, Render, or Railway with TLS enabled. For full PostgreSQL persistence, store room snapshots and audit entries in PostgreSQL inside the Socket.IO transaction handlers.

## 6. Transparency & Fair Play Guarantee
- **Public Matchmaking** rooms strictly prohibit custom dice controls at the Firestore Security Rules layer (`visibility == 'PRIVATE'` enforced server-side).
- **Private Custom Matches** display a persistent **`CUSTOM DICE MODE ACTIVE`** banner to every player whenever enabled by an administrator.
- Every admin toggle and queued dice value is recorded in the immutable `adminAuditLogs` collection.
