# Changelog

All notable updates to **Aerovant AI** are documented in this file.

## [1.1.0] - 2026-12-16
### Added
- **Student AI Suite (100 Tools)**:
  - Added 100 modular Student AI tools across 10 categories (AI Learning, Mathematics, Science, Exam Preparation, Notes & Documents, Language Learning, Coding Education, Research & Projects, Career & Skills, Student Productivity).
  - Added study dashboard, Pomodoro focus timer + ambient sound synthesizer, topic/goal tracking, history sync, and PDF/Markdown export.
- **Security AI Suite (100 Tools)**:
  - Added 100 strictly defensive Security AI tools across 10 categories (Password Security, Phishing Protection, Device Security, Network Security, Privacy Protection, File Security, Account Protection, Website Security, AI Security Assistant, Cyber Safety & Recovery).
  - Added on-device offline cryptographic hashing (`SHA-256`, `SHA-512`, `SHA-1`, `MD5`), SAF file checksum verification, Shannon-entropy password checker (raw passwords are never transmitted or stored), `SecureRandom` password/passphrase generator, URL phishing heuristic scanner, HTTP security header inspector, Android permission risk auditor, PII/secret redactor, and Device Security Readiness checklist.
  - Added admin-panel toggle support for Security AI tools (`disabledSecurityToolIds`).
- **College Student Rights & Safety AI (20 Tools)**:
  - Added 20 India-focused student rights and safety tools including Student Rights AI, Teacher Misconduct Checker, Teacher Physical Assault Help, Police Complaint Writer, FIR Guidance Assistant, College Complaint Maker, UGC Complaint Guide, Anti-Ragging Assistant, Student Harassment Help, Fee Dispute Assistant, Scholarship Rights Guide, Exam Rights Assistant, Suspension Appeal Writer, Discrimination Complaint, Student Legal Rights Checker, Evidence Checklist Maker, Emergency Police Guide, Women Student Safety, Hostel Complaint Assistant, and Free Legal Aid Guide.
  - Added Minor (`<18`) vs Adult (`18+`) safety distinction, immediate medical/MLC care steps, evidence preservation checklist, dialable Indian helplines (`112`, `1800-180-5522`, `181`, `1098`, `1930`, `15100`), verified official portals (`ugc.gov.in`, `samadhaan.ugc.ac.in`, `indiacode.nic.in`, `nalsa.gov.in`, `antiragging.in`, `education.gov.in`, `digitalpolice.gov.in`), and editable 7-authority complaint templates with confidential PDF/Markdown/Share export.
- **Professional Video Editor Module (`com.example.videoeditor`)**:
  - Added dedicated Video Editor home screen (New Project, Photo Picker Video/Photo import, SAF Audio import, built-in Templates, Search, Recent/Drafts, Autosave Project Recovery, Export History, and Home-only banner ad).
  - Added 4-mode dark Video Editor Studio:
    - Multi-track Timeline Editor (`Video`, `Photo`, `Overlay`, `Text`, `Sticker`, `Effect`, `Audio`, `Voiceover`, `Music`, `Subtitle`) with split, merge, trim, duplicate, delete, reorder, speed, freeze frame, reverse, rotate, snap, zoom, frame stepping, and Undo/Redo.
    - Effects & VFX Studio with 20+ renderable 2D Canvas VFX & film presets, real-time `ColorMatrix` color grading (Shadows, Midtones, Highlights, Contrast, Saturation, Temperature, Vignette), Chroma Key tolerance, and transitions.
    - YouTube Creator & Audio Studio with animated waveform, SRT subtitle import/export, ducking/fade controls, and AI Creator assistant (hooks, scripts, SEO titles/tags).
    - Real `MediaCodec` + `MediaMuxer` hardware H.264/AVC MP4 exporter saving to `Movies/AerovantEditor` via `MediaStore`, enforcing watermark on Free plan and allowing watermark-free export on Pro/Owner plans.
- **CI/CD & Documentation**:
  - Added `.github/workflows/android-build.yml` for automated test, lint, APK validation, and GitHub Release publishing.
  - Added unit test suites covering Security 100 tools, College Rights 20 tools, Video Editor timeline/SRT/export logic, and entitlement checks.

### Preserved
- Preserved Aerovant AI name, logo, existing colors, branding, existing home screen, existing navigation, Owner Master access, Pro plans & prices, and payment instructions.
