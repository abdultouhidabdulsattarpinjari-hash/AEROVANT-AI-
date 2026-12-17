package com.example.data

import com.example.model.InputType
import com.example.model.SecurityCategory
import com.example.model.SecurityExecutionMode
import com.example.model.SecurityToolDefinition
import com.example.model.ToolInputField

internal val SECURITY_TOOLS_PART_1: List<SecurityToolDefinition> = listOf(
    // =========================================================================
    // 1. PASSWORD SECURITY (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_password_strength",
        name = "Password Strength & Entropy Analyzer",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Check password entropy bits, pattern risks, and cracking resilience offline without saving your password.",
        defaultCreditCost = 0,
        executionMode = SecurityExecutionMode.LOCAL_DETERMINISTIC,
        containsSensitiveSecretInput = true,
        inputs = listOf(
            ToolInputField("password", "Password to Test (Processed Locally Only)", "Enter password (never stored or sent)", InputType.TEXT)
        ),
        systemPrompt = "Analyze password hygiene defensively.",
        userPromptTemplate = "Evaluate password hygiene."
    ),
    SecurityToolDefinition(
        id = "sec_password_generator",
        name = "Cryptographic Password Generator",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Generate high-entropy random passwords offline using SecureRandom.",
        defaultCreditCost = 0,
        executionMode = SecurityExecutionMode.LOCAL_DETERMINISTIC,
        inputs = listOf(
            ToolInputField("length", "Length (10-64)", type = InputType.SELECT, options = listOf("14", "18", "24", "32"), defaultValue = "18"),
            ToolInputField("symbols", "Include Symbols", type = InputType.SELECT, options = listOf("Yes (Recommended)", "No (Alphanumeric Only)"), defaultValue = "Yes (Recommended)")
        ),
        systemPrompt = "Generate secure random password.",
        userPromptTemplate = "Length {{length}}, symbols {{symbols}}."
    ),
    SecurityToolDefinition(
        id = "sec_passphrase_builder",
        name = "Memorable Passphrase Builder",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Create easy-to-remember multi-word passphrases resistant to brute-force attacks.",
        defaultCreditCost = 0,
        executionMode = SecurityExecutionMode.LOCAL_DETERMINISTIC,
        inputs = listOf(
            ToolInputField("words", "Word Count", type = InputType.SELECT, options = listOf("4", "5", "6", "7"), defaultValue = "5"),
            ToolInputField("separator", "Separator", type = InputType.SELECT, options = listOf("-", ".", "_"), defaultValue = "-")
        ),
        systemPrompt = "Build passphrase.",
        userPromptTemplate = "Words {{words}}."
    ),
    SecurityToolDefinition(
        id = "sec_password_reuse_planner",
        name = "Password Reuse Elimination Plan",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Create a safe step-by-step schedule to migrate reused logins into unique credentials.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("accounts", "Priority Account Types", "e.g., Primary email, banking, UPI apps, college portal, social media", InputType.MULTILINE)
        ),
        systemPrompt = "You are a defensive credential hygiene coach. Order account upgrades by blast radius without asking for actual passwords.",
        userPromptTemplate = "Create a prioritized password migration plan for:\n{{accounts}}"
    ),
    SecurityToolDefinition(
        id = "sec_vault_organization_guide",
        name = "Password Manager Vault Blueprint",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Design clean folders, emergency access notes, and recovery kit backups for your password vault.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("setup", "Devices & Family Setup", "e.g., Android phone + Windows laptop, personal + work accounts", InputType.TEXT)
        ),
        systemPrompt = "Design a secure password manager workflow covering master passphrase backup, folders, and 2FA seed storage.",
        userPromptTemplate = "Design a password vault organization & emergency recovery sheet plan for: {{setup}}"
    ),
    SecurityToolDefinition(
        id = "sec_breach_rotation_checklist",
        name = "Credential Breach Response Checklist",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Exact action sequence when a service notifies you of a data breach.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("service", "Impacted Service / Data Exposed", "e.g., E-commerce site leaked email + hashed password", InputType.TEXT)
        ),
        systemPrompt = "Provide calm, accurate post-breach password and session revocation guidance.",
        userPromptTemplate = "Build a breach response checklist for: {{service}}"
    ),
    SecurityToolDefinition(
        id = "sec_passkey_readiness_advisor",
        name = "Passkey & FIDO2 Migration Advisor",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Plan a smooth transition from SMS codes and passwords to phishing-resistant passkeys.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("ecosystem", "Primary Ecosystem", type = InputType.SELECT, options = listOf("Android + Google Account", "Cross-Platform (Android + Windows)", "Multi-Device + Hardware Key"), defaultValue = "Android + Google Account")
        ),
        systemPrompt = "Explain FIDO2/Passkey setup, backup passkey sync risks, and fallback recovery codes.",
        userPromptTemplate = "Give a Passkey rollout checklist for {{ecosystem}}."
    ),
    SecurityToolDefinition(
        id = "sec_master_password_coach",
        name = "Master Passphrase Design Coach",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Learn how to construct a memorable high-entropy master passphrase without entering your secret.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("preference", "Memory Style", type = InputType.SELECT, options = listOf("Random Story Words", "Sentence Initials + Symbols", "Multilingual Blend"), defaultValue = "Random Story Words")
        ),
        systemPrompt = "Teach rules for creating an unguessable master passphrase; explicitly instruct the user NOT to share their real secret.",
        userPromptTemplate = "Explain how to craft and memorize a strong master passphrase using {{preference}}."
    ),
    SecurityToolDefinition(
        id = "sec_pin_biometric_hardener",
        name = "PIN, Pattern & Biometric Hardening",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Compare lock screen, banking PIN, and SIM PIN best practices against shoulder surfing.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("context", "Device / Banking Context", "e.g., Android lock screen + UPI PIN + SIM lock", InputType.TEXT)
        ),
        systemPrompt = "Provide defensive advice on screen lock strength, SIM PINs, and avoiding date-of-birth PINs.",
        userPromptTemplate = "Recommend PIN and biometric hardening controls for: {{context}}"
    ),
    SecurityToolDefinition(
        id = "sec_team_credential_policy",
        name = "Developer Secret & Key Policy Generator",
        category = SecurityCategory.PASSWORD_SECURITY,
        description = "Generate team rules for API keys, rotation schedules, and keeping secrets out of Git repos.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("stack", "Project Stack", "e.g., Android Kotlin, Firebase, Node.js, GitHub Actions", InputType.TEXT)
        ),
        systemPrompt = "Draft a practical secret-management policy covering .env exclusion, GitHub Secrets, and rotation cadences.",
        userPromptTemplate = "Draft a developer secret hygiene policy for: {{stack}}"
    ),

    // =========================================================================
    // 2. PHISHING PROTECTION (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_phishing_url_analyzer",
        name = "Suspicious Link & URL Risk Analyzer",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Inspect links offline for IP literals, punycode lookalikes, shorteners, HTTP downgrade, and lure patterns.",
        defaultCreditCost = 0,
        executionMode = SecurityExecutionMode.LOCAL_DETERMINISTIC,
        inputs = listOf(
            ToolInputField("url", "Suspicious URL (Do Not Open Link)", "e.g., http://secure-kyc-update.xyz/login", InputType.TEXT)
        ),
        systemPrompt = "Analyze URL structure defensively.",
        userPromptTemplate = "Analyze URL {{url}}."
    ),
    SecurityToolDefinition(
        id = "sec_phishing_email_triage",
        name = "Scam Email & Message Triage",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Evaluate suspicious email or message text for urgency traps, impersonation, and header red flags.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("sender", "Displayed Sender / Domain (Optional)", "e.g., support@bank-alert-verify.info", InputType.TEXT, isRequired = false),
            ToolInputField("message", "Message Body (Redact Personal OTPs/Passwords First)", "Paste the suspicious email or message text", InputType.MULTILINE)
        ),
        systemPrompt = "You are a phishing triage analyst. Identify social engineering markers, brand spoofing signs, and safe verification steps.",
        userPromptTemplate = "Sender: {{sender}}\nMessage:\n{{message}}\nAnalyze phishing likelihood and tell the user exactly how to verify safely."
    ),
    SecurityToolDefinition(
        id = "sec_upi_scam_detector",
        name = "UPI, QR & Payment Scam Checker",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Spot fake collect requests, 'receive money by entering PIN' scams, and forged payment screenshots.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("scenario", "Describe What Happened", "e.g., Buyer sent a QR code asking me to enter UPI PIN to receive refund", InputType.MULTILINE)
        ),
        systemPrompt = "You are a digital payments fraud educator. Explain UPI rules accurately (you NEVER enter a PIN to receive money) and prevention steps.",
        userPromptTemplate = "Evaluate this payment scenario for fraud indicators:\n{{scenario}}"
    ),
    SecurityToolDefinition(
        id = "sec_sms_smishing_checker",
        name = "SMS / OTP / KYC Smishing Inspector",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Analyze urgent bank KYC, electricity disconnection, courier, or parcel SMS texts.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("sms", "SMS Text", "Paste the suspicious SMS (remove personal bank numbers)", InputType.MULTILINE)
        ),
        systemPrompt = "Analyze SMS messages for smishing red flags and explain official verification channels.",
        userPromptTemplate = "Inspect this SMS for smishing risks:\n{{sms}}"
    ),
    SecurityToolDefinition(
        id = "sec_whatsapp_impersonation_guard",
        name = "Messaging & Boss/Friend Impersonation Guard",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Check urgent money/gift-card/OTP requests from unknown numbers claiming to be family, teachers, or bosses.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("details", "Message Claims & Context", "e.g., Unknown number with teacher's photo asks for urgent transfer", InputType.MULTILINE)
        ),
        systemPrompt = "Guide users on out-of-band voice verification and reporting messaging impersonation scams.",
        userPromptTemplate = "Assess this messaging impersonation scenario:\n{{details}}"
    ),
    SecurityToolDefinition(
        id = "sec_job_internship_scam_audit",
        name = "Fake Job & Internship Scam Checker",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Spot fraudulent campus placement offers asking for registration fees, security deposits, or task pre-payments.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("offer", "Offer Letter / Message Details", "Paste company name, domain, fee demands, or task promise", InputType.MULTILINE)
        ),
        systemPrompt = "Help students identify fraudulent recruitment schemes and verify legitimate employers.",
        userPromptTemplate = "Audit this job/internship offer for scam signs:\n{{offer}}"
    ),
    SecurityToolDefinition(
        id = "sec_email_header_spf_explainer",
        name = "Email Header (SPF/DKIM/DMARC) Explainer",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Translate pasted email Authentication-Results headers to see if sender spoofing occurred.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("headers", "Pasted Email Headers", "Paste Received / SPF / DKIM / DMARC / Return-Path lines", InputType.MULTILINE)
        ),
        systemPrompt = "Explain SPF, DKIM, DMARC, and Return-Path mismatches clearly without fabricating header fields not present.",
        userPromptTemplate = "Interpret these email headers:\n{{headers}}"
    ),
    SecurityToolDefinition(
        id = "sec_qr_quishing_safety_guide",
        name = "QR Code (Quishing) Safety Checklist",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Verify public or sticker QR codes before scanning or authorizing app permissions.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("context", "Where You Found the QR Code", "e.g., Parking meter sticker, cafe Wi-Fi, unexpected parcel flyer", InputType.TEXT)
        ),
        systemPrompt = "Explain QR code phishing (quishing) defenses and safe URL preview checks.",
        userPromptTemplate = "Provide QR code safety checks for: {{context}}"
    ),
    SecurityToolDefinition(
        id = "sec_call_vishing_script_detector",
        name = "Scam Call / Digital Arrest Vishing Defense",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Recognize fake police/customs/'digital arrest' coercion calls and follow safe disconnect steps.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("call_summary", "What the Caller Claimed", "e.g., Claimed parcel seized or bank account frozen and demanded Skype call", InputType.MULTILINE)
        ),
        systemPrompt = "Clearly warn against coercive vishing scams including fake law-enforcement video calls, emphasizing disconnecting and verifying via official 1930/112 channels.",
        userPromptTemplate = "Analyze this suspicious call and provide immediate protection steps:\n{{call_summary}}"
    ),
    SecurityToolDefinition(
        id = "sec_anti_phishing_drill_quiz",
        name = "Phishing Awareness Mini-Drill",
        category = SecurityCategory.PHISHING_PROTECTION,
        description = "Practice spotting real-world scam clues with safe defensive training scenarios.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("audience", "Learner Profile", type = InputType.SELECT, options = listOf("College Student", "Senior Citizen / Parent", "Small Business Staff"), defaultValue = "College Student")
        ),
        systemPrompt = "Create a 5-question educational phishing spotting quiz with answer explanations.",
        userPromptTemplate = "Create a 5-scenario anti-phishing training quiz tailored for: {{audience}}"
    ),

    // =========================================================================
    // 3. DEVICE SECURITY (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_android_permission_auditor",
        name = "Android App Permission Risk Inspector",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Inspect app permissions offline to see which permissions carry high privacy or overlay risks.",
        defaultCreditCost = 0,
        executionMode = SecurityExecutionMode.LOCAL_DETERMINISTIC,
        inputs = listOf(
            ToolInputField("permissions", "Permissions List", "e.g., CAMERA, READ_SMS, SYSTEM_ALERT_WINDOW, BIND_ACCESSIBILITY_SERVICE", InputType.MULTILINE)
        ),
        systemPrompt = "Explain Android permissions defensively.",
        userPromptTemplate = "Inspect permissions {{permissions}}."
    ),
    SecurityToolDefinition(
        id = "sec_device_hardening_baseline",
        name = "Android Device Hardening Checklist",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Step-by-step OS security settings audit covering Play Protect, USB debugging, Lock Screen, and Private DNS.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("profile", "Usage Profile", type = InputType.SELECT, options = listOf("Everyday Student Phone", "Banking & High-Security", "Shared Family Device"), defaultValue = "Everyday Student Phone")
        ),
        systemPrompt = "Provide accurate Android settings hardening guidance by risk tier.",
        userPromptTemplate = "Create an Android security hardening checklist for: {{profile}}"
    ),
    SecurityToolDefinition(
        id = "sec_sideload_apk_safety_guide",
        name = "APK & Unknown Sources Risk Checklist",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Evaluate risks before installing outside Google Play and verify publisher authenticity safely.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("source", "Where the App Came From", "e.g., Messaging link, modded app site, official GitHub release", InputType.TEXT)
        ),
        systemPrompt = "Explain sideloading risks, Play Protect verification, and why 'modded/cracked' APKs commonly contain spyware/banking trojans.",
        userPromptTemplate = "Assess installation safety practices for an APK obtained from: {{source}}"
    ),
    SecurityToolDefinition(
        id = "sec_lost_phone_prep_plan",
        name = "Lost or Stolen Phone Preparation Plan",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Prepare Find My Device, IMEI records, SIM lock, and remote wipe readiness before an emergency.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("devices", "Devices to Protect", "e.g., Android phone + college laptop", InputType.TEXT)
        ),
        systemPrompt = "Provide practical anti-theft preparedness and remote lock/wipe steps.",
        userPromptTemplate = "Build a device anti-theft & remote-lock readiness guide for: {{devices}}"
    ),
    SecurityToolDefinition(
        id = "sec_battery_malware_symptom_check",
        name = "Suspicious App & Spyware Symptom Triage",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Safely inspect abnormal battery drain, unknown device admins, Accessibility abuse, or pop-up ads.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("symptoms", "Observed Symptoms", "e.g., Pop-up ads on home screen, Accessibility permission enabled unexpectedly", InputType.MULTILINE)
        ),
        systemPrompt = "Guide users to legitimate Android settings (Device Admin Apps, Accessibility, App Permissions, Play Protect) to clean up adware/spyware safely.",
        userPromptTemplate = "Provide safe Android inspection and cleanup steps for these symptoms:\n{{symptoms}}"
    ),
    SecurityToolDefinition(
        id = "sec_usb_juice_jacking_defense",
        name = "Public Charging & USB Security Guide",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Protect against unsafe USB data connections at airports, cafes, and shared computers.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("scenario", "Travel / Charging Setup", "e.g., Train station USB port, shared lab PC", InputType.TEXT)
        ),
        systemPrompt = "Explain Android USB Default Charge-Only mode, ADB disabling, and AC wall adapter best practices.",
        userPromptTemplate = "Give USB & public charging safety rules for: {{scenario}}"
    ),
    SecurityToolDefinition(
        id = "sec_laptop_os_security_baseline",
        name = "Student Laptop (Windows/Mac/Linux) Baseline",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Checklist for disk encryption (BitLocker/FileVault), firewall, auto-updates, and standard user accounts.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("os", "Operating System", type = InputType.SELECT, options = listOf("Windows 11", "macOS", "Ubuntu / Linux"), defaultValue = "Windows 11")
        ),
        systemPrompt = "Provide a practical OS security baseline for students.",
        userPromptTemplate = "Create a defensive hardening baseline for {{os}}."
    ),
    SecurityToolDefinition(
        id = "sec_browser_extension_auditor",
        name = "Browser Hardening & Extension Audit",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Reduce risk from over-privileged browser extensions and unsafe auto-fill habits.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("browser", "Primary Browser", "e.g., Chrome on Android + Desktop with 12 extensions", InputType.TEXT)
        ),
        systemPrompt = "Guide browser permission cleanup, Safe Browsing Enhanced Protection, and extension least-privilege checks.",
        userPromptTemplate = "Provide a browser hardening & extension cleanup plan for: {{browser}}"
    ),
    SecurityToolDefinition(
        id = "sec_iot_dorm_device_safety",
        name = "Smartwatch, Earbuds & Hostel IoT Safety",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Harden Bluetooth accessories, smart bulbs, and cameras against unauthorized pairing.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("devices", "Smart Devices Used", "e.g., Bluetooth speaker, smartwatch, study room camera", InputType.TEXT)
        ),
        systemPrompt = "Provide clear IoT and Bluetooth privacy/firmware update recommendations.",
        userPromptTemplate = "Create a security checklist for these connected devices: {{devices}}"
    ),
    SecurityToolDefinition(
        id = "sec_os_patch_readiness",
        name = "Patch & Firmware Update Hygiene Planner",
        category = SecurityCategory.DEVICE_SECURITY,
        description = "Organize OS, browser, router, and critical app update routines to close known vulnerabilities.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("inventory", "Device Inventory", "e.g., Android 14 phone, Windows laptop, home Wi-Fi router", InputType.TEXT)
        ),
        systemPrompt = "Design a low-effort update hygiene schedule.",
        userPromptTemplate = "Build a security patch & firmware update schedule for: {{inventory}}"
    ),

    // =========================================================================
    // 4. NETWORK SECURITY (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_public_wifi_checklist",
        name = "Public & Campus Wi-Fi Safety Checklist",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Protect logins and banking on cafe, airport, hostel, or open campus Wi-Fi networks.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("network_type", "Network Environment", "e.g., College hostel Wi-Fi or airport hotspot", InputType.TEXT)
        ),
        systemPrompt = "Explain HTTPS verification, turning off auto-connect, Private DNS, and cellular fallback for sensitive banking.",
        userPromptTemplate = "Create a safe usage checklist for: {{network_type}}"
    ),
    SecurityToolDefinition(
        id = "sec_router_hardening_guide",
        name = "Home / Hostel Wi-Fi Router Hardening",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Step-by-step WPA3/WPA2-AES configuration, admin password, WPS disable, and guest network setup.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("router_context", "Router Setup", "e.g., Dual-band fiber home router shared by 4 students", InputType.TEXT)
        ),
        systemPrompt = "Give step-by-step defensive router security settings (no default passwords, disable WPS/UPnP if unused, isolate guest Wi-Fi).",
        userPromptTemplate = "Provide a router security hardening guide for: {{router_context}}"
    ),
    SecurityToolDefinition(
        id = "sec_private_dns_configurator",
        name = "DNS-over-TLS / Private DNS Setup Guide",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Configure encrypted DNS on Android and browsers to block DNS spoofing on local networks.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("goal", "Primary Goal", type = InputType.SELECT, options = listOf("Encrypted Privacy DNS", "Malware/Phishing Blocking DNS", "Family-Safe Filtering DNS"), defaultValue = "Malware/Phishing Blocking DNS")
        ),
        systemPrompt = "Explain Android Private DNS (DoT) and DoH configuration clearly using well-known reputable public resolvers.",
        userPromptTemplate = "Provide a Private DNS setup guide focused on: {{goal}}"
    ),
    SecurityToolDefinition(
        id = "sec_vpn_trust_evaluator",
        name = "VPN Privacy & Trust Evaluation Rubric",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Evaluate whether a VPN is trustworthy or a risky free data-harvesting proxy.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("vpn_use", "Intended Use Case", "e.g., Traveling abroad, protecting campus Wi-Fi traffic", InputType.TEXT)
        ),
        systemPrompt = "Provide objective criteria to evaluate VPN security (independent audits, WireGuard/OpenVPN, jurisdiction, avoiding shady 'free' VPN apps).",
        userPromptTemplate = "Build a VPN safety & vetting checklist for: {{vpn_use}}"
    ),
    SecurityToolDefinition(
        id = "sec_firewall_rule_explainer",
        name = "Defensive Firewall Rule Explainer",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Understand or draft safe inbound/outbound allowlist rules for personal computers or servers.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("environment", "Firewall Type & Goal", "e.g., UFW on Ubuntu student VPS hosting a web app on 443", InputType.MULTILINE)
        ),
        systemPrompt = "Provide least-privilege defensive firewall guidance (default deny inbound, explicit SSH key-only access).",
        userPromptTemplate = "Explain safe defensive firewall rules for:\n{{environment}}"
    ),
    SecurityToolDefinition(
        id = "sec_bluetooth_airdrop_guard",
        name = "Bluetooth, Nearby Share & Hotspot Guard",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Prevent unwanted file drops, hotspot piggybacking, and wireless tracking in crowded places.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("context", "Environment", "e.g., Commuting on metro or crowded exam hall", InputType.TEXT)
        ),
        systemPrompt = "Explain contacts-only Nearby Share, disabling discoverable Bluetooth, and strong WPA3 hotspot passphrases.",
        userPromptTemplate = "Give wireless & hotspot defense steps for: {{context}}"
    ),
    SecurityToolDefinition(
        id = "sec_tls_certificate_warning_guide",
        name = "HTTPS / SSL Warning Troubleshooter",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Understand what browser certificate errors mean (captive portal vs real interception risk).",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("error_msg", "Warning or Situation", "e.g., NET::ERR_CERT_AUTHORITY_INVALID on cafe Wi-Fi", InputType.TEXT)
        ),
        systemPrompt = "Explain TLS certificate warnings safely; warn never to bypass real bank/login certificate errors.",
        userPromptTemplate = "Diagnose safely what this certificate warning implies: {{error_msg}}"
    ),
    SecurityToolDefinition(
        id = "sec_ssh_server_hardening",
        name = "Student Cloud / Linux SSH Hardening",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Secure student project servers with Ed25519 keys, fail2ban concepts, and disabled root password login.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("server", "Server Context", "e.g., Ubuntu cloud VM for final-year project API", InputType.TEXT)
        ),
        systemPrompt = "Provide defensive SSH hardening practices for authorized server owners.",
        userPromptTemplate = "Write a defensive SSH hardening guide for: {{server}}"
    ),
    SecurityToolDefinition(
        id = "sec_home_network_segmentation",
        name = "Guest vs Work Network Segmentation Plan",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Isolate smart gadgets and visitor devices away from laptops containing academic or banking work.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("devices", "Devices on Network", "e.g., 2 laptops, 3 phones, smart TV, smart bulbs", InputType.TEXT)
        ),
        systemPrompt = "Explain practical home/shared-apartment Wi-Fi segmentation using Guest SSID / AP isolation.",
        userPromptTemplate = "Plan safe network segmentation for: {{devices}}"
    ),
    SecurityToolDefinition(
        id = "sec_packet_anomaly_concept_tutor",
        name = "Defensive Network Log Explainer",
        category = SecurityCategory.NETWORK_SECURITY,
        description = "Understand common firewall or router log entries (SYN drops, DNS timeouts, failed SSH probes).",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("log_snippet", "Sanitized Router/Firewall Log Snippet", "Paste non-secret log lines to explain what they mean", InputType.MULTILINE)
        ),
        systemPrompt = "Explain network log events defensively and clearly without fabricating findings.",
        userPromptTemplate = "Explain these network log entries and whether any action is needed:\n{{log_snippet}}"
    ),

    // =========================================================================
    // 5. PRIVACY PROTECTION (10 TOOLS)
    // =========================================================================
    SecurityToolDefinition(
        id = "sec_pii_redactor",
        name = "PII & Secret Leak Redactor (Offline)",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Automatically mask emails, API tokens, card-like 16-digit strings, and AWS keys locally before sharing text.",
        defaultCreditCost = 0,
        executionMode = SecurityExecutionMode.LOCAL_DETERMINISTIC,
        containsSensitiveSecretInput = true,
        inputs = listOf(
            ToolInputField("text", "Text or Logs to Scrub Locally", "Paste notes, config, or logs to redact on-device", InputType.MULTILINE)
        ),
        systemPrompt = "Redact sensitive text.",
        userPromptTemplate = "Redact {{text}}."
    ),
    SecurityToolDefinition(
        id = "sec_social_media_privacy_audit",
        name = "Social Media Privacy Lock Checklist",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Lock down profile visibility, location tagging, phone-number lookup, and contact syncing.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("platforms", "Platforms Used", "e.g., Instagram, WhatsApp, LinkedIn, X", InputType.TEXT)
        ),
        systemPrompt = "Provide actionable privacy settings steps for major social platforms.",
        userPromptTemplate = "Build a privacy lockdown checklist for: {{platforms}}"
    ),
    SecurityToolDefinition(
        id = "sec_photo_exif_metadata_guide",
        name = "Photo EXIF & Location Stripping Guide",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Prevent leaking home/campus GPS coordinates and camera serials when sharing photos online.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("use_case", "Where You Share Photos", "e.g., Marketplace listings, college forums, Discord", InputType.TEXT)
        ),
        systemPrompt = "Explain EXIF GPS metadata risks and how to disable camera location tags or strip metadata safely.",
        userPromptTemplate = "Explain photo metadata privacy practices for: {{use_case}}"
    ),
    SecurityToolDefinition(
        id = "sec_data_minimization_planner",
        name = "Digital Footprint Cleanup Planner",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Delete unused old accounts, revoke ad personalization, and shrink exposed personal data.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("goal", "Cleanup Focus", "e.g., Old shopping accounts, Gmail search/ad tracking, public profiles", InputType.TEXT)
        ),
        systemPrompt = "Create a systematic digital footprint reduction plan.",
        userPromptTemplate = "Design a digital footprint cleanup roadmap for: {{goal}}"
    ),
    SecurityToolDefinition(
        id = "sec_privacy_policy_summarizer",
        name = "App Privacy Policy Red-Flag Reader",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Spot third-party data broker sharing, ad SDK collection, and unclear retention clauses in pasted terms.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("policy_excerpt", "Pasted Privacy Policy / Data Safety Excerpt", "Paste section of an app's privacy notice", InputType.MULTILINE)
        ),
        systemPrompt = "Summarize privacy policy clauses objectively in plain language, highlighting data sharing, retention, and deletion rights.",
        userPromptTemplate = "Summarize privacy risks and user rights in this policy excerpt:\n{{policy_excerpt}}"
    ),
    SecurityToolDefinition(
        id = "sec_tracker_cookie_blocker_guide",
        name = "Cross-Site Tracker & Cookie Defense",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Harden browsers against third-party cookies, fingerprinting, and intrusive telemetry.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("browser", "Browser & OS", "e.g., Android Chrome & Desktop Firefox", InputType.TEXT)
        ),
        systemPrompt = "Give balanced privacy browser settings that don't break college portals or banking.",
        userPromptTemplate = "Recommend tracker and cookie privacy settings for: {{browser}}"
    ),
    SecurityToolDefinition(
        id = "sec_masked_email_alias_strategy",
        name = "Email Alias & Anti-Spam Strategy",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Separate banking, academic, and untrusted signups using dedicated email aliases.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("needs", "Account Categories", "e.g., Banking, college, shopping, newsletters", InputType.TEXT)
        ),
        systemPrompt = "Design a compartmentalized email alias structure to contain spam and credential stuffing.",
        userPromptTemplate = "Create an email alias compartmentalization plan for: {{needs}}"
    ),
    SecurityToolDefinition(
        id = "sec_ai_data_sharing_safety",
        name = "Safe AI Prompting & Confidentiality Guide",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Checklist of what sensitive data (IDs, grades, source code secrets, medical info) must never enter public AI.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("context", "Work/Study Context", "e.g., College research paper, internship code, student complaints", InputType.TEXT)
        ),
        systemPrompt = "Provide clear anonymization and confidentiality guidelines for using AI tools safely.",
        userPromptTemplate = "Create a confidential-data safety checklist for AI usage in: {{context}}"
    ),
    SecurityToolDefinition(
        id = "sec_doxxing_harassment_privacy_shield",
        name = "Anti-Doxxing & Stalker Privacy Shield",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Emergency privacy lock steps if someone threatens to share private info or harasses you online.",
        defaultCreditCost = 2,
        inputs = listOf(
            ToolInputField("situation", "Situation Summary", "e.g., Unknown account threatening to contact family or leak number", InputType.MULTILINE)
        ),
        systemPrompt = "Provide calm anti-doxxing defense: screenshot preservation, account privacy lockdown, blocking, and reporting channels.",
        userPromptTemplate = "Create an immediate privacy shield and evidence checklist for:\n{{situation}}"
    ),
    SecurityToolDefinition(
        id = "sec_microphone_camera_audit_guide",
        name = "Camera & Mic Indicator Privacy Habit",
        category = SecurityCategory.PRIVACY_PROTECTION,
        description = "Verify Android privacy dashboard logs to ensure no background app abuses camera or microphone.",
        defaultCreditCost = 1,
        inputs = listOf(
            ToolInputField("android_ver", "Device / Android Version", "e.g., Android 13/14/15", InputType.TEXT)
        ),
        systemPrompt = "Explain Android Privacy Dashboard, camera/mic quick toggles, and revoking background sensor permissions.",
        userPromptTemplate = "Explain how to audit camera, mic, and location access history on {{android_ver}}."
    )
)
