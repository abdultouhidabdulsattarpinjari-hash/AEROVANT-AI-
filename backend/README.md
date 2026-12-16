# AEROVANT AI TOOLS — ARCHITECTURE, SECURITY & 2027 LAUNCH ROADMAP

## 1. Overview
AEROVANT AI Tools is an Android AI Super App built with Kotlin, Jetpack Compose, Material 3, Firebase Auth, Cloud Firestore Enterprise (`ai-studio-android-aerovant-0c71df59-07ec-4596-8a6e-d203e47787d6`), Firebase AI Logic, and Firebase Cloud Functions (Node.js 20):
- **108+ Premium Themes & Ultra Custom Theme Studio**: 10 Flagship themes, Funny Pro, Fashion Pro, Cricket Pro, Football Pro, and 11 curated collections.
- **50-Icon App Icon Store**: Original copyright-safe adaptive icons (₹9, ₹19, ₹29, ₹39, ₹49, and ₹50 for Icons 6–50) plus Custom Icon Design (₹100) and Custom Import Service (₹1,000).
- **120 Coming Soon Tools & 2027 Launch Schedule**: Planned public Google Play Store launch target: **2 December 2027** (subject to Google Play review and approval). All unbuilt tools remain marked `COMING SOON • 2027`.
- **Real Manual UPI Payment Verification**: Zero automatic unlocks; every UPI purchase submits as `PENDING` with UTR validation and activates only after Admin/Owner atomic verification (`used_utrs/{utr}`).
- **Guest Login & Account Deletion**: Temporary local Guest Mode (never uses `signInAnonymously()`), plus full `Profile -> Settings -> Account Management -> Delete Account` flow preserving legally required anonymized financial records.

## 2. Private Server-Side Owner Master Access
- **ZERO Hardcoded Owner Emails**: Never place the owner's Gmail in source code, APK, UI, `firestore.rules`, logs, or API responses.
- Configure the private allowlist strictly via Firebase Cloud Functions Secrets / Environment Variables:
  - `OWNER_EMAIL_ALLOWLIST` (comma-separated exact owner Gmail address)
  - `OWNER_UID_ALLOWLIST` (optional verified Firebase UID)
- `syncOwnerMasterEntitlement` verifies Google Sign-In (`firebase.sign_in_provider === "google.com"`) and `email_verified === true`, binds the UID in `owners/{uid}`, and mints custom claims `{ owner: true, role: "owner", approved: true }`.

## 3. Running Verification Tests
```bash
# Backend Cloud Functions unit tests
node --test backend/toolEngine.test.js

# Android JVM unit tests & Debug APK build
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```
