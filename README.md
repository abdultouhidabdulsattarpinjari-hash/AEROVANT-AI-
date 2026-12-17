# Aerovant AI

**Aerovant AI** is a Kotlin & Jetpack Compose Android AI Super App powered by Material 3, Firebase Auth, Cloud Firestore, Firebase AI Logic, and a Firebase Cloud Functions backend tool execution engine.

## Features
- **Core AI Chat & 216+ Modular Studio Tools**: Productivity, developer, business, visual/video studios, and creative AI workflows with server-verified credit & pass validation.
- **Student AI Suite (100 Tools)**: Dedicated 10-category educational suite covering AI Learning, Mathematics, Science, Exam Preparation, Notes & Documents, Language Learning, Coding Education, Research & Projects, Career & Skills, and Student Productivity—complete with Pomodoro focus timer, ambient audio, progress dashboard, and PDF/Markdown export.
- **Security AI Suite (100 Defensive Tools)**: Privacy-first cyber safety toolkit spanning Password Security, Phishing Protection, Device Security, Network Security, Privacy Protection, File Security, Account Protection, Website Security, AI Security Assistant, and Cyber Safety & Recovery. Includes offline `SHA-256`/`SHA-512` file & text hashing, Shannon-entropy password analysis (never echoes or stores raw passwords), URL phishing risk inspection, PII/secret redaction, and Device Readiness scoring.
- **College Student Rights & Safety AI (20 Tools)**: India-focused educational legal information & drafting assistant featuring Teacher Physical Assault support with Minor (`<18`) vs Adult (`18+`) safety paths, evidence preservation checklist, dialable verified helplines (`112`, `1800-180-5522`, `181`, `1098`, `1930`, `15100`), verified official portals (`ugc.gov.in`, `samadhaan.ugc.ac.in`, `indiacode.nic.in`, `nalsa.gov.in`, `antiragging.in`, `education.gov.in`, `digitalpolice.gov.in`), and editable complaint drafts for Principal, College Management, University, SGRC, UGC, Police, and Anti-Ragging Authorities.
- **Professional Video Editor Module**: Separate dark studio (`com.example.videoeditor`) featuring Android Photo Picker & SAF media import, multi-track timeline (split, merge, trim, duplicate, reorder, speed, reverse, freeze frame, rotate, undo/redo), 2D Canvas VFX & `ColorMatrix` color grading, SRT subtitle import/export, AI YouTube Creator tools, and hardware H.264/AVC MP4 export to `Movies/AerovantEditor`.
- **Theme Studio, App Icon Studio & Owner/Admin Controls**: Server-verified entitlements, account approval workflow, payment verification, and audit logging.

---

## Download from GitHub
1. Open the **Releases** tab of this repository (or **Actions -> Android Build, Test & GitHub Release**).
2. Download `Aerovant-AI-debug.apk` (or `Aerovant-AI-release.apk` when release signing secrets are configured).
3. Install on an Android device running Android 7.0 (API 24) or higher.

To trigger a new GitHub Release:
- Go to **Actions -> Android Build, Test & GitHub Release -> Run workflow**, or push a git tag such as `v1.1.0`.

---

## Local Setup & Verification

### 1. Android App
1. Copy `.env.example` to `.env` if needed (do **not** commit `.env`).
2. Ensure `debug.keystore` exists (`base64 -d debug.keystore.base64 > debug.keystore` if missing).
3. Run tests, lint, and APK build:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:lintDebug
   ./gradlew :app:assembleDebug
   ```
4. Validate generated Debug APK:
   ```bash
   unzip -t app/build/outputs/apk/debug/app-debug.apk
   ```

### 2. Firebase Cloud Functions Backend
1. Configure server-only secrets in Firebase Cloud Functions (see `backend/.env.example`).
2. Run backend tests:
   ```bash
   node --test backend/toolEngine.test.js
   ```
3. Deploy rules and functions:
   ```bash
   firebase deploy --only firestore:rules,functions
   ```

---

## GitHub Actions Secrets (Optional Signed Release)
Both `.github/workflows/android-build.yml` and `.github/workflows/github-publish-release.yml` automatically build & validate the Debug APK without any extra secrets. To also sign Release APKs/AABs in CI, add these **Repository Secrets** in GitHub Settings:
- `ANDROID_KEYSTORE_BASE64` (or `RELEASE_KEYSTORE_BASE64`): Base64-encoded `.jks` upload keystore (with key alias `upload`)
- `ANDROID_KEYSTORE_PASSWORD` (or `STORE_PASSWORD`): Keystore password
- `ANDROID_KEY_PASSWORD` (or `KEY_PASSWORD`): Key password

Never commit `.env`, `.jks` keystores, service account JSON keys, or plaintext passwords to the repository.
