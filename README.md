# Aerovant AI

**Aerovant AI** is a Kotlin & Jetpack Compose Android AI Super App powered by Material 3, Firebase Auth, Cloud Firestore, Firebase AI Logic, and a Firebase Cloud Functions backend tool execution engine.

## Features
- **AI Chat & Studio Tools**: Productivity, developer, business, student, and creative AI tools with server-verified credit & pass validation.
- **Backend Tool Execution Engine (`backend/toolEngine.js`)**: Verifies authentication, checks tool availability and maintenance state, enforces credit balances with atomic transactions and auto-refunds on upstream failures, and routes requests securely across configured AI providers without exposing API keys.
- **Theme Studio & App Icon Studio**: Curated themes, custom theme editor, and Android launcher icon variants with server-verified entitlements.
- **Admin & Owner Controls**: Role-based access control, account approval workflow, payment verification, and audit logging.

---

## Download from GitHub
1. Open the **Releases** tab of this repository (or **Actions -> Publish Aerovant AI Android & Backend Release**).
2. Download `Aerovant-AI-debug.apk` (or `Aerovant-AI-release.apk` if release signing secrets are configured).
3. Install on an Android device (Android 7.0 / API 24+).

To trigger a new GitHub Release manually:
- Go to **Actions -> Publish Aerovant AI Android & Backend Release -> Run workflow**, or push a git tag such as `v1.0.0`.

---

## Local Setup & Build

### 1. Android App
1. Copy `.env.example` to `.env` (optional media provider keys; do **not** commit `.env`).
2. Ensure `debug.keystore` exists (you can decode `debug.keystore.base64` with `base64 -d debug.keystore.base64 > debug.keystore`).
3. Run unit tests and build the APK:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ```

### 2. Firebase Cloud Functions Backend
1. Configure server-only secrets in Firebase Cloud Functions (see `backend/.env.example`):
   - `GEMINI_API_KEY`, `OPENROUTER_API_KEY`, `GROQ_API_KEY`, etc.
   - `OWNER_EMAIL_ALLOWLIST` / `OWNER_UID_ALLOWLIST`
   - `ADMIN_PANEL_PASSCODE_HASH`
2. Run backend tests:
   ```bash
   node --test backend/toolEngine.test.js
   ```
3. Deploy rules and functions:
   ```bash
   firebase deploy --only firestore:rules,functions
   ```

---

## Release Signing on GitHub Actions (Optional)
To publish signed release APKs/AABs automatically via `.github/workflows/github-publish-release.yml`, add these **Repository Secrets** in GitHub Settings:
- `RELEASE_KEYSTORE_BASE64`: Base64-encoded `.jks` upload keystore
- `STORE_PASSWORD`: Keystore password
- `KEY_PASSWORD`: Key password
