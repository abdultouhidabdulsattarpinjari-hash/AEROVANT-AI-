package com.example.data

import com.example.model.InputType
import com.example.model.SecurityCategory
import com.example.model.SecurityExecutionMode
import com.example.model.SecurityToolDefinition
import com.example.model.ToolInputField

internal val SECURITY_TOOLS_PART_2: List<SecurityToolDefinition> = listOf(
    // =========================================================================
    // 6. FILE SECURITY (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_hash_generator",
        name = "SHA-256 / SHA-512 Hash Generator (Offline)",
        category = SecurityCategory.FILE_SECURITY,
        description = "Compute cryptographic SHA-256, SHA-512, SHA-1, and MD5 digests locally on-device.",
        defaultCreditCost = 0,
        executionMode = SecurityExecutionMode.LOCAL_DETERMINISTIC,
        supportsFileHashCheck = true,
        inputs = listOf(
            ToolInputField("payload", "Text or File Digest Input", "Paste text (or load file SHA-256 checksum from file picker)", InputType.MULTILINE)
        ),
        systemPrompt = "Compute hash digest.",
        userPromptTemplate = "Hash {{payload}}."
    ),
    SecurityToolDefinition(
        id = "sec_checksum_verifier",
        name = "Download Checksum Verifier (Offline)",
        category = SecurityCategory.FILE_SECURITY,
        description = "Compare a downloaded file's SHA-256 hash against the publisher's official checksum.",
        defaultCreditCost = 0,
        executionMode = SecurityExecutionMode.LOCAL_DETERMINISTIC,
        supportsFileHashCheck = true,
        inputs = listOf(
            ToolInputField("computed_hash", "Your Computed Hash", "Paste computed SHA-256 hex (or compute via file picker)", InputType.TEXT),
            ToolInputField("expected_hash", "Official Published Checksum", "Paste expected SHA-256 hex from developer site", InputType.TEXT)
        ),
        systemPrompt = "Verify checksum.",
        userPromptTemplate = "Compare {{computed_hash}} with {{expected_hash}}."
    ),
    SecurityToolDefinition(
        id = "sec_double_extension_detector",
        name = "File Type & Double-Extension Risk Checker",
        category = SecurityCategory.FILE_SECURITY,
        description = "Spot disguised file names (e.g., invoice.pdf.exe, notes.apk) and risky archive payloads before opening.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("filename", "Received Filename & Source", "e.g., Assignment_Marks.pdf.lnk from unknown email", InputType.TEXT)
        ),
        systemPrompt = "Evaluate filename extension spoofing, Unicode RTLO tricks, and macro-enabled office extensions defenses.",
        userPromptTemplate = "Analyze safety risks of this filename & source: {{filename}}"
    ),
    SecurityToolDefinition(
        id = "sec_office_macro_pdf_safety",
        name = "Document Macro & PDF Link Safety Guide",
        category = SecurityCategory.FILE_SECURITY,
        description = "Safe viewing rules for untrusted DOCM, XLSM, and link-heavy PDFs sent via email.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("doc_type", "Document Context", "e.g., Excel sheet asking to 'Enable Content/Macros'", InputType.TEXT)
        ),
        systemPrompt = "Explain Protected View, blocking VBA macros from internet sources, and verifying PDF links safely.",
        userPromptTemplate = "Provide document safety guidance for: {{doc_type}}"
    ),
    SecurityToolDefinition(
        id = "sec_backup_321_planner",
        name = "3-2-1 Ransomware-Resistant Backup Plan",
        category = SecurityCategory.FILE_SECURITY,
        description = "Protect thesis, code, and family photos with offline + cloud immutable backups.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("data_desc", "Important Files to Protect", "e.g., Thesis PDFs, Kotlin repo, family photos (80 GB)", InputType.TEXT)
        ),
        systemPrompt = "Design a practical 3-2-1 backup plan with version history and offline/air-gapped copy verification.",
        userPromptTemplate = "Build a 3-2-1 ransomware-resistant backup plan for: {{data_desc}}"
    ),
    SecurityToolDefinition(
        id = "sec_encrypted_archive_guide",
        name = "Sensitive Document Encryption Guide",
        category = SecurityCategory.FILE_SECURITY,
        description = "Learn how to share KYC/Aadhaar/ID copies safely with AES-256 encryption, masking, and watermarks.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("doc_purpose", "Document Sharing Purpose", "e.g., Sending masked ID copy for hostel admission", InputType.TEXT)
        ),
        systemPrompt = "Explain safe document sharing: masking sensitive digits where allowed, adding purpose watermarks, and AES encryption.",
        userPromptTemplate = "Provide a safe document preparation & sharing checklist for: {{doc_purpose}}"
    ),
    SecurityToolDefinition(
        id = "sec_cloud_drive_sharing_audit",
        name = "Google Drive / Cloud Permission Audit",
        category = SecurityCategory.FILE_SECURITY,
        description = "Find and fix accidental 'Anyone with the link' exposures on sensitive folders.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("cloud", "Cloud Storage Provider", "e.g., Google Drive + GitHub student repos", InputType.TEXT)
        ),
        systemPrompt = "Guide an access-control audit for cloud folders (restricted sharing, expiry dates, disabling downloads).",
        userPromptTemplate = "Create a cloud storage permission cleanup checklist for: {{cloud}}"
    ),
    SecurityToolDefinition(
        id = "sec_usb_flash_drive_hygiene",
        name = "College Lab USB Drive Safety Guide",
        category = SecurityCategory.FILE_SECURITY,
        description = "Prevent autorun/shortcut malware when transferring presentations on shared lab computers.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("context", "Shared Computer Scenario", "e.g., Printing presentation at campus print shop", InputType.TEXT)
        ),
        systemPrompt = "Recommend safer alternatives (cloud read-only link / PDF export) and USB hygiene.",
        userPromptTemplate = "Provide shared computer & USB safety tips for: {{context}}"
    ),
    SecurityToolDefinition(
        id = "sec_secure_file_disposal_guide",
        name = "Old Phone & Laptop Wipe Checklist",
        category = SecurityCategory.FILE_SECURITY,
        description = "Checklist before selling, exchanging, or recycling an old phone or hard drive.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("device", "Device Being Sold or Traded", "e.g., Old Android phone with banking apps", InputType.TEXT)
        ),
        systemPrompt = "Give step-by-step account sign-out, encryption check, SIM/SD removal, and factory reset steps.",
        userPromptTemplate = "Create a pre-sale wipe checklist for: {{device}}"
    ),
    SecurityToolDefinition(
        id = "sec_software_supply_chain_check",
        name = "Open-Source Package & Dependency Safety",
        category = SecurityCategory.FILE_SECURITY,
        description = "Check npm, PyPI, or Gradle packages for typosquatting and unverified forks before adding them.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("package_info", "Ecosystem & Package Name", "e.g., npm or pip package from an online tutorial", InputType.TEXT)
        ),
        systemPrompt = "Teach defensive supply-chain verification: exact spelling, maintainer history, lockfiles, and GitHub stars vs real provenance.",
        userPromptTemplate = "Provide verification steps before installing: {{package_info}}"
    ),

    // =========================================================================
    // 7. ACCOUNT PROTECTION (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_2fa_upgrade_roadmap",
        name = "2FA & Authenticator App Upgrade Plan",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "Upgrade critical accounts from SMS OTP to TOTP authenticator apps or hardware security keys.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("accounts", "Accounts to Harden", "e.g., Google, GitHub, Instagram, banking, DigiLocker", InputType.TEXT)
        ),
        systemPrompt = "Prioritize strong 2FA setup and secure storage of offline recovery backup codes.",
        userPromptTemplate = "Create a 2FA hardening roadmap for: {{accounts}}"
    ),
    SecurityToolDefinition(
        id = "sec_oauth_connected_apps_audit",
        name = "Connected 'Sign in with Google' App Audit",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "Review and revoke forgotten third-party apps with access to Gmail, Drive, or social profiles.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("provider", "Identity Provider", type = InputType.SELECT, options = listOf("Google Account", "GitHub / Dev Accounts", "Meta / Instagram / Facebook"), defaultValue = "Google Account")
        ),
        systemPrompt = "Guide users to review and revoke stale OAuth permissions safely.",
        userPromptTemplate = "Provide a third-party OAuth permission audit checklist for {{provider}}."
    ),
    SecurityToolDefinition(
        id = "sec_sim_swap_defense_plan",
        name = "SIM Swap & Telecom Takeover Defense",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "Recognize sudden 'No Service' warnings and protect mobile numbers tied to banking and UPI.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("concern", "Concern or Carrier Setup", "e.g., Phone number is used for bank OTPs & primary Gmail", InputType.TEXT)
        ),
        systemPrompt = "Explain SIM swap warning signs, carrier port-out locks, SIM PINs, and moving critical 2FA off SMS.",
        userPromptTemplate = "Create a SIM-swap protection plan for: {{concern}}"
    ),
    SecurityToolDefinition(
        id = "sec_active_session_review",
        name = "Unknown Login & Session Review Guide",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "How to inspect login timestamps, revoke unknown devices, and check forwarding filters after an alert.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("platform", "Platform Showing Suspicious Alert", "e.g., Unknown browser login on Google / Instagram", InputType.TEXT)
        ),
        systemPrompt = "Provide defensive steps: check active devices, sign out all sessions, inspect email forwarding rules, rotate password & 2FA.",
        userPromptTemplate = "Give immediate session-review and lockdown steps for: {{platform}}"
    ),
    SecurityToolDefinition(
        id = "sec_google_apple_recovery_audit",
        name = "Account Recovery Email & Phone Audit",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "Verify recovery channels aren't pointing to an old phone number or unverified secondary inbox.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("setup", "Current Recovery Setup", "e.g., Old college email still set as backup on primary Gmail", InputType.TEXT)
        ),
        systemPrompt = "Audit account recovery chains cleanly to prevent permanent lockouts or weak-link takeovers.",
        userPromptTemplate = "Review and strengthen this account recovery setup: {{setup}}"
    ),
    SecurityToolDefinition(
        id = "sec_email_forwarding_rule_check",
        name = "Hidden Email Forwarding & Rule Check",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "Detect attacker-created auto-forwarding or 'skip inbox' rules in Gmail/Outlook.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("mail_app", "Email Provider", type = InputType.SELECT, options = listOf("Gmail", "Outlook / Microsoft 365", "College Webmail"), defaultValue = "Gmail")
        ),
        systemPrompt = "Explain exactly where to inspect Filters, Forwarding, POP/IMAP, and Delegate access in {{mail_app}}.",
        userPromptTemplate = "Guide checking hidden mail rules and forwarding on {{mail_app}}."
    ),
    SecurityToolDefinition(
        id = "sec_gaming_creator_account_shield",
        name = "YouTube, Discord & Gaming Account Shield",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "Protect creator channels and gaming IDs from sponsor-PDF malware and session-token phishing.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("channel_type", "Creator / Gaming Setup", "e.g., YouTube channel + Discord server admin", InputType.TEXT)
        ),
        systemPrompt = "Protect creators against fake sponsorship archive scams, Discord QR scams, and hardware key defense.",
        userPromptTemplate = "Create a high-value account protection plan for: {{channel_type}}"
    ),
    SecurityToolDefinition(
        id = "sec_bank_upi_app_security_audit",
        name = "Banking & Digital Wallet App Hardening",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "Checklist for app locks, transaction limits, SMS/email instant alerts, and screen-sharing scams.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("usage", "Banking & UPI Usage", "e.g., Daily UPI payments + netbanking on Android", InputType.TEXT)
        ),
        systemPrompt = "Provide practical banking app safety: transaction caps, disabling remote-desktop apps (AnyDesk/TeamViewer) requested by strangers, separate UPI PINs.",
        userPromptTemplate = "Create a banking & wallet hardening checklist for: {{usage}}"
    ),
    SecurityToolDefinition(
        id = "sec_github_developer_account_lock",
        name = "GitHub & Cloud Console Lockdown",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "Secure student cloud billing, Firebase projects, and GitHub tokens against surprise bills.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("platforms", "Developer Platforms", "e.g., GitHub, Google Cloud, Firebase Console", InputType.TEXT)
        ),
        systemPrompt = "Recommend 2FA, fine-grained PAT tokens with expiry, and billing budget alerts.",
        userPromptTemplate = "Build a developer console lockdown checklist for: {{platforms}}"
    ),
    SecurityToolDefinition(
        id = "sec_credential_stuffing_explainer",
        name = "Credential Stuffing & Brute-Force Defense",
        category = SecurityCategory.ACCOUNT_PROTECTION,
        description = "Understand how leaked password lists are abused and how alerts/MFA stop automated logins.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("alert", "Alert Received", "e.g., Repeated 'Forgot Password' or failed sign-in emails", InputType.TEXT)
        ),
        systemPrompt = "Explain why repeated reset/login alerts occur and calm verified defense actions.",
        userPromptTemplate = "Explain this login alert and defensive response: {{alert}}"
    ),

    // =========================================================================
    // 8. WEBSITE SECURITY (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_http_header_auditor",
        name = "HTTP Security Header & Cookie Auditor (Offline)",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Check pasted HTTP response headers for HSTS, CSP, X-Frame-Options, nosniff, and cookie flags.",
        defaultCreditCost = 0,
        executionMode = SecurityExecutionMode.LOCAL_DETERMINISTIC,
        inputs = listOf(
            ToolInputField("headers", "Pasted Response Headers (Own Website)", "Paste HTTP response headers from curl -I or DevTools", InputType.MULTILINE)
        ),
        systemPrompt = "Audit HTTP headers defensively.",
        userPromptTemplate = "Audit headers {{headers}}."
    ),
    SecurityToolDefinition(
        id = "sec_csp_policy_generator",
        name = "Content-Security-Policy (CSP) Builder",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Draft a strict Content-Security-Policy header tailored to your website's scripts, fonts, and APIs.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("site_needs", "Website Asset & API Origins", "e.g., Self-hosted JS, Google Fonts, Firebase Auth, no inline eval", InputType.MULTILINE)
        ),
        systemPrompt = "Generate an accurate defensive CSP header with Report-Only rollout advice.",
        userPromptTemplate = "Design a strict Content-Security-Policy for:\n{{site_needs}}"
    ),
    SecurityToolDefinition(
        id = "sec_cors_configuration_reviewer",
        name = "CORS Misconfiguration Reviewer",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Review your backend CORS config to prevent unsafe wildcard + credential leaks.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("cors_snippet", "CORS Config Snippet (Authorized App)", "Paste your Express/Spring/Cloud Function CORS config", InputType.MULTILINE)
        ),
        systemPrompt = "Audit CORS rules strictly defensively; flag wildcard origin reflection with credentials.",
        userPromptTemplate = "Review this CORS configuration for security risks:\n{{cors_snippet}}"
    ),
    SecurityToolDefinition(
        id = "sec_tls_https_posture_advisor",
        name = "HTTPS, HSTS & TLS Best-Practice Guide",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Configure TLS 1.2/1.3, certificate renewal automation, and HSTS safely for your web projects.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("hosting", "Web Hosting / Reverse Proxy", "e.g., Nginx + Let's Encrypt, Cloudflare Pages, Firebase Hosting", InputType.TEXT)
        ),
        systemPrompt = "Provide accurate TLS 1.2/1.3 and HTTPS redirect configuration advice.",
        userPromptTemplate = "Provide TLS and HSTS setup guidance for: {{hosting}}"
    ),
    SecurityToolDefinition(
        id = "sec_rate_limiting_design_helper",
        name = "API Rate-Limiting & Abuse Defense",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Design fair per-IP/per-UID throttling rules for login, OTP, and AI endpoints.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("endpoints", "Endpoints to Protect", "e.g., /login, /sendOtp, /generateAiResponse", InputType.TEXT)
        ),
        systemPrompt = "Design defensive rate limiting, CAPTCHA/App Check triggers, and 429 retry headers.",
        userPromptTemplate = "Design rate-limiting and abuse protection for: {{endpoints}}"
    ),
    SecurityToolDefinition(
        id = "sec_auth_session_cookie_reviewer",
        name = "Session & JWT Cookie Security Reviewer",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Audit your app's session handling for HttpOnly, Secure, SameSite, and token expiration hygiene.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("auth_flow", "Current Auth Implementation", "e.g., Storing JWT in localStorage vs HttpOnly cookies", InputType.MULTILINE)
        ),
        systemPrompt = "Provide defensive auth storage, CSRF protection, and token rotation guidance.",
        userPromptTemplate = "Review session & token security for:\n{{auth_flow}}"
    ),
    SecurityToolDefinition(
        id = "sec_input_validation_checklist",
        name = "OWASP Top 10 Defensive Dev Checklist",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Pre-launch defensive checklist covering parameterized queries, SSRF defense, and output encoding.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("app_desc", "Web App Features", "e.g., Student portal with login, PDF upload, and search", InputType.MULTILINE)
        ),
        systemPrompt = "Generate an OWASP-aligned defensive engineering checklist with zero exploitation payloads.",
        userPromptTemplate = "Create a pre-launch defensive security checklist for:\n{{app_desc}}"
    ),
    SecurityToolDefinition(
        id = "sec_file_upload_defense_designer",
        name = "Secure File Upload Architecture Guide",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Design safe upload pipelines using MIME sniffing, size caps, randomized names, and isolated storage.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("upload_needs", "Allowed File Types & Storage", "e.g., PDF & PNG uploads stored on Cloud Storage", InputType.TEXT)
        ),
        systemPrompt = "Provide defensive file upload architecture best practices.",
        userPromptTemplate = "Design a secure upload pipeline for: {{upload_needs}}"
    ),
    SecurityToolDefinition(
        id = "sec_security_txt_generator",
        name = "security.txt & Responsible Disclosure Draft",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Generate a standards-compliant /.well-known/security.txt file for your website.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("domain_contact", "Domain & Security Email", "e.g., security@example.edu, policy URL", InputType.TEXT)
        ),
        systemPrompt = "Generate a clean RFC 9116 compliant security.txt template using user-provided contacts only.",
        userPromptTemplate = "Generate a RFC 9116 security.txt template for: {{domain_contact}}"
    ),
    SecurityToolDefinition(
        id = "sec_firestore_rules_defensive_review",
        name = "Cloud Database Rules Defensive Reviewer",
        category = SecurityCategory.WEBSITE_SECURITY,
        description = "Review pasted Firestore/Storage rules for overly broad 'if true' or missing ownership checks.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("rules_snippet", "Firestore / Storage Rules Snippet", "Paste rules block to audit for least-privilege access", InputType.MULTILINE)
        ),
        systemPrompt = "Audit pasted security rules for privilege escalation, missing auth checks, and schema validation gaps.",
        userPromptTemplate = "Perform a defensive least-privilege review of these rules:\n{{rules_snippet}}"
    ),

    // =========================================================================
    // 9. AI SECURITY ASSISTANT (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_defensive_threat_modeler",
        name = "App & Feature Threat Model Builder",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Generate a STRIDE defensive threat model and mitigations for any app feature you are building.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("architecture", "Feature / System Architecture", "Describe user roles, auth, data flows, and storage", InputType.MULTILINE)
        ),
        systemPrompt = "You are an application security architect. Produce a constructive STRIDE threat model with concrete defensive mitigations.",
        userPromptTemplate = "Build a STRIDE threat model and mitigation table for:\n{{architecture}}"
    ),
    SecurityToolDefinition(
        id = "sec_secure_code_defender",
        name = "Defensive Code Review Assistant",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Spot insecure coding patterns in your own Kotlin, Java, JS, or Python snippet and get safer fixes.",
        defaultCreditCost = 3,
        inputs = listOf(
            ToolInputField("language", "Language", type = InputType.SELECT, options = listOf("Kotlin / Android", "JavaScript / Node.js", "Python", "SQL / Java"), defaultValue = "Kotlin / Android"),
            ToolInputField("code", "Your Code Snippet", "Paste code you want hardened (redact any secrets first)", InputType.MULTILINE)
        ),
        systemPrompt = "Review code strictly defensively to fix bugs, injections, hardcoded keys, and unsafe deserialization.",
        userPromptTemplate = "Perform a defensive security review of this {{language}} code and provide fixed code:\n{{code}}"
    ),
    SecurityToolDefinition(
        id = "sec_incident_log_summarizer",
        name = "Security Alert & Audit Log Summarizer",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Turn messy admin or cloud audit logs into clear timeline summaries and recommended triage actions.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("logs", "Sanitized Audit Log Excerpt", "Paste non-secret log lines", InputType.MULTILINE)
        ),
        systemPrompt = "Summarize audit logs objectively without inventing missing events.",
        userPromptTemplate = "Summarize key events, anomalies, and safe next steps from these logs:\n{{logs}}"
    ),
    SecurityToolDefinition(
        id = "sec_prompt_injection_defender",
        name = "LLM Prompt-Injection Defense Architect",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Harden AI apps against untrusted user/document instruction hijacking and unsafe tool execution.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("ai_feature", "AI App Feature Description", "e.g., Chatbot summarizing uploaded PDFs or calling backend APIs", InputType.MULTILINE)
        ),
        systemPrompt = "Provide defensive prompt isolation, schema validation, and least-privilege tool-calling patterns.",
        userPromptTemplate = "Recommend prompt-injection and output-safety defenses for:\n{{ai_feature}}"
    ),
    SecurityToolDefinition(
        id = "sec_dependency_cve_triage",
        name = "Vulnerability Advisory Impact Triager",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Paste a public CVE or GitHub Dependabot summary to assess whether your usage pattern is affected.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("advisory", "Advisory Summary + How You Use Library", "Paste advisory text and library usage notes", InputType.MULTILINE)
        ),
        systemPrompt = "Help developers triage public advisories constructively and plan safe upgrades.",
        userPromptTemplate = "Triage remediation priority for this advisory & usage:\n{{advisory}}"
    ),
    SecurityToolDefinition(
        id = "sec_android_manifest_reviewer",
        name = "AndroidManifest Security Config Reviewer",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Check pasted AndroidManifest.xml flags (exported components, allowBackup, cleartextTraffic, permissions).",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("manifest", "AndroidManifest.xml Snippet", "Paste manifest tags to inspect", InputType.MULTILINE)
        ),
        systemPrompt = "Audit pasted AndroidManifest attributes defensively (exported, cleartextTraffic, permissions, FileProvider).",
        userPromptTemplate = "Audit this AndroidManifest snippet for defensive best practices:\n{{manifest}}"
    ),
    SecurityToolDefinition(
        id = "sec_iam_least_privilege_advisor",
        name = "Cloud IAM Least-Privilege Reviewer",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Replace broad Admin/Editor roles with narrow task-specific IAM permissions.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("role_needs", "Service or Team Role Needs", "e.g., CI/CD runner deploying Firebase Hosting & Rules only", InputType.MULTILINE)
        ),
        systemPrompt = "Recommend minimal IAM permissions following least-privilege design.",
        userPromptTemplate = "Recommend a least-privilege IAM role setup for:\n{{role_needs}}"
    ),
    SecurityToolDefinition(
        id = "sec_privacy_by_design_advisor",
        name = "Privacy-by-Design Architecture Coach",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Design student/user features that minimize data collection, retention, and exposure.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("feature", "Planned Feature", "Describe data collected and why it is needed", InputType.MULTILINE)
        ),
        systemPrompt = "Provide practical data minimization, encryption, and retention improvements.",
        userPromptTemplate = "Apply Privacy-by-Design principles to:\n{{feature}}"
    ),
    SecurityToolDefinition(
        id = "sec_security_quiz_mentor",
        name = "Cybersecurity Fundamentals Study Mentor",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Learn CIA triad, symmetric vs asymmetric encryption, TLS handshakes, and zero-trust basics.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("concept", "Defensive Security Topic", "e.g., Public-key cryptography vs hashing, Zero Trust", InputType.TEXT)
        ),
        systemPrompt = "Teach defensive cybersecurity concepts clearly for students.",
        userPromptTemplate = "Explain '{{concept}}' clearly with real-world defensive examples and 3 check questions."
    ),
    SecurityToolDefinition(
        id = "sec_ai_deepfake_scam_shield",
        name = "Voice Clone & Deepfake Scam Defense",
        category = SecurityCategory.AI_SECURITY_ASSISTANT,
        description = "Set up family safe-words and verification protocols to defeat AI voice-cloning emergency scams.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("family_context", "Family / Group Setup", "e.g., College student living away from parents", InputType.TEXT)
        ),
        systemPrompt = "Help families adopt practical callback rules and verification habits against AI voice/video impersonation.",
        userPromptTemplate = "Create a family deepfake-scam defense protocol for: {{family_context}}"
    ),

    // =========================================================================
    // 10. CYBER SAFETY & RECOVERY (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_hacked_account_recovery",
        name = "Hacked Account Recovery Playbook",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "Urgent ordered steps when someone changes your password or takes over your email/social account.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("account", "Account & Current Access Status", "e.g., Instagram hacked, still have access to primary Gmail", InputType.MULTILINE)
        ),
        systemPrompt = "Provide clear official account-recovery priorities: secure primary email first, use official recovery forms, warn contacts.",
        userPromptTemplate = "Create an immediate recovery playbook for:\n{{account}}"
    ),
    SecurityToolDefinition(
        id = "sec_upi_bank_fraud_first_aid",
        name = "UPI / Bank Fraud Golden-Hour Response",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "Immediate first-hour steps in India: bank freeze, 1930 cybercrime helpline, and cybercrime.gov.in preservation.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("incident", "Fraud Summary (Do Not Paste Card PIN/CVV)", "e.g., Unauthorized UPI debit 20 mins ago, bank name & transaction type", InputType.MULTILINE)
        ),
        systemPrompt = "Provide urgent accurate fraud response: call bank fraud desk immediately to block cards/UPI, call National Cyber Crime Helpline 1930, file on cybercrime.gov.in, preserve UTR/SMS/screenshots. Do not promise guaranteed refunds.",
        userPromptTemplate = "Provide immediate golden-hour financial fraud response steps for:\n{{incident}}"
    ),
    SecurityToolDefinition(
        id = "sec_cybercrime_report_preparer",
        name = "Cybercrime Incident Timeline Organizer",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "Structure factual dates, transaction IDs, URLs, and evidence cleanly before filing at cybercrime.gov.in.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("facts", "Incident Facts (Dates, Handles, Amounts)", "Enter only real facts you observed", InputType.MULTILINE)
        ),
        systemPrompt = "Organize user-supplied facts into a clear chronological incident summary for official cybercrime reporting. Never invent facts or timestamps.",
        userPromptTemplate = "Organize these real incident facts into a factual timeline for official reporting:\n{{facts}}"
    ),
    SecurityToolDefinition(
        id = "sec_blackmail_sextortion_support",
        name = "Online Blackmail & Extortion Crisis Guide",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "Urgent, non-judgmental steps if someone threatens to leak private photos or chat screenshots.",
        defaultCreditCost = 0,
        inputs = listOf(
            ToolInputField("context", "Brief Context (No Private Images)", "e.g., Stranger on social media demanding payment", InputType.MULTILINE)
        ),
        systemPrompt = "Provide compassionate crisis safety guidance: NEVER pay extortion (paying triggers further demands), cease contact without deleting chat evidence first, lock social accounts, save URLs/IDs, involve a trusted adult/counselor, and report via cybercrime.gov.in / 1930 / StopNCII.org / 112.",
        userPromptTemplate = "Provide calm, immediate anti-extortion and evidence preservation steps for:\n{{context}}"
    ),
    SecurityToolDefinition(
        id = "sec_cyberbullying_evidence_guide",
        name = "Cyberbullying Evidence & Reporting Guide",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "Document online harassment, preserve full-screen URLs/timestamps, and escalate to platforms & authorities.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("platform", "Platform & Harassment Nature", "e.g., Repeated fake accounts impersonating student on Instagram", InputType.MULTILINE)
        ),
        systemPrompt = "Provide structured evidence capture and platform/campus reporting steps.",
        userPromptTemplate = "Create an evidence preservation & reporting checklist for cyberbullying on:\n{{platform}}"
    ),
    SecurityToolDefinition(
        id = "sec_identity_theft_action_plan",
        name = "Stolen ID / Aadhaar / PAN Misuse Checklist",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "Steps to lock biometrics, check credit reports, and document misuse if identity docs were leaked.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("exposure", "Which Document / Data Was Exposed", "e.g., PAN + phone + selfie shared with suspicious loan app", InputType.MULTILINE)
        ),
        systemPrompt = "Provide verified identity protection steps (e.g., UIDAI biometric lock awareness, credit bureau freeze/check, bank alerts, official cyber reporting).",
        userPromptTemplate = "Provide an identity-theft containment plan for:\n{{exposure}}"
    ),
    SecurityToolDefinition(
        id = "sec_malware_cleanup_plan",
        name = "Post-Malware Safe Device Cleanse Plan",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "Ordered containment, network disconnect, data backup caution, and clean OS reinstall steps.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("device", "Impacted Device & What Happened", "e.g., Opened suspicious zip on Windows laptop", InputType.MULTILINE)
        ),
        systemPrompt = "Give calm containment steps: disconnect network, change critical passwords from a DIFFERENT clean device, scan/reinstall cleanly.",
        userPromptTemplate = "Create a post-infection recovery plan for:\n{{device}}"
    ),
    SecurityToolDefinition(
        id = "sec_loan_app_harassment_help",
        name = "Predatory Loan App Harassment Defense",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "Handle illegal instant-loan app threats, contact-list extortion, and RBI Sachet / cybercrime escalation.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("situation", "Situation Details", "e.g., Uninstalled app but callers threatening contacts with edited photos", InputType.MULTILINE)
        ),
        systemPrompt = "Guide victims cleanly: do not install follow-up APKs, revoke app permissions, inform close contacts calmly, file on cybercrime.gov.in / 1930 and RBI Sachet portal for illegal lending apps.",
        userPromptTemplate = "Provide immediate protection and reporting steps for:\n{{situation}}"
    ),
    SecurityToolDefinition(
        id = "sec_safe_emergency_contacts_card",
        name = "Official Cyber & Emergency Helpline Card",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "Quick printable checklist of official India emergency, cybercrime, women, and child safety helplines.",
        defaultCreditCost = 0,
        inputs = listOf(
            ToolInputField("region", "Country / Context", type = InputType.SELECT, options = listOf("India (National Official Helplines)", "Campus / General Digital Safety"), defaultValue = "India (National Official Helplines)")
        ),
        systemPrompt = "Share ONLY verified official public helplines (India: 112 Emergency, 1930 Cyber Crime + cybercrime.gov.in, 181 Women Helpline, 1098 Childline). Remind users to verify local station numbers independently.",
        userPromptTemplate = "Generate a clear quick-reference emergency & cyber safety helpline card for {{region}}."
    ),
    SecurityToolDefinition(
        id = "sec_monthly_security_review",
        name = "Monthly Personal Security Health Checkup",
        category = SecurityCategory.CYBER_SAFETY_RECOVERY,
        description = "15-minute monthly checklist covering backups, recovery emails, app permissions, and bank alerts.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("focus", "Monthly Review Scope", "e.g., Student phone, laptop, and UPI accounts", InputType.TEXT)
        ),
        systemPrompt = "Create a repeatable 15-minute monthly security hygiene routine.",
        userPromptTemplate = "Build a 15-minute monthly security checkup for: {{focus}}"
    )
)
