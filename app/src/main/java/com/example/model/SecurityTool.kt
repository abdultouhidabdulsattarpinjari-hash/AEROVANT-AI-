package com.example.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

enum class SecurityCategory(
    val displayName: String,
    val shortLabel: String,
    val subtitle: String,
    val expectedCount: Int
) {
    PASSWORD_SECURITY(
        displayName = "Password Security",
        shortLabel = "Passwords",
        subtitle = "Entropy checking, passphrases, vault hygiene, MFA & rotation policies",
        expectedCount = 10
    ),
    PHISHING_PROTECTION(
        displayName = "Phishing Protection",
        shortLabel = "Phishing",
        subtitle = "Suspicious link analysis, scam email/SMS triage, UPI & impersonation checks",
        expectedCount = 10
    ),
    DEVICE_SECURITY(
        displayName = "Device Security",
        shortLabel = "Device",
        subtitle = "Android permission audits, lock-screen hardening, Play Protect & theft prep",
        expectedCount = 10
    ),
    NETWORK_SECURITY(
        displayName = "Network Security",
        shortLabel = "Network",
        subtitle = "Public Wi-Fi safety, DNS-over-HTTPS, router hardening & firewall rules",
        expectedCount = 10
    ),
    PRIVACY_PROTECTION(
        displayName = "Privacy Protection",
        shortLabel = "Privacy",
        subtitle = "PII redaction, tracker minimization, app data audit & social privacy hardening",
        expectedCount = 10
    ),
    FILE_SECURITY(
        displayName = "File Security",
        shortLabel = "Files",
        subtitle = "SHA-256/SHA-512 verification, extension spoofing checks, macro & backup hygiene",
        expectedCount = 10
    ),
    ACCOUNT_PROTECTION(
        displayName = "Account Protection",
        shortLabel = "Accounts",
        subtitle = "2FA/Passkey rollout, OAuth app cleanup, SIM-swap defense & breach response",
        expectedCount = 10
    ),
    WEBSITE_SECURITY(
        displayName = "Website Security",
        shortLabel = "Websites",
        subtitle = "Security header checks, CSP, CORS, TLS posture, cookie flags & safe config review",
        expectedCount = 10
    ),
    AI_SECURITY_ASSISTANT(
        displayName = "AI Security Assistant",
        shortLabel = "AI Sec",
        subtitle = "Defensive alert triage, log summarization, threat modeling & secure code review",
        expectedCount = 10
    ),
    CYBER_SAFETY_RECOVERY(
        displayName = "Cyber Safety & Recovery",
        shortLabel = "Recovery",
        subtitle = "Incident checklists, UPI/bank fraud steps, hacked account recovery & reporting",
        expectedCount = 10
    )
}

enum class SecurityExecutionMode(val label: String) {
    LOCAL_DETERMINISTIC("On-Device Offline"),
    AI_ASSISTED("Defensive AI"),
    HYBRID_LOCAL_AND_AI("On-Device + AI")
}

data class SecurityToolDefinition(
    val id: String,
    val name: String,
    val category: SecurityCategory,
    val description: String,
    val defaultCreditCost: Int = 2,
    val executionMode: SecurityExecutionMode = SecurityExecutionMode.AI_ASSISTED,
    val inputs: List<ToolInputField>,
    val systemPrompt: String,
    val userPromptTemplate: String,
    val containsSensitiveSecretInput: Boolean = false,
    val supportsFileHashCheck: Boolean = false
)

data class SecurityHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toolId: String = "",
    val toolName: String = "",
    val category: String = "",
    val executionMode: String = "",
    val redactedInputSummary: String = "",
    val output: String = "",
    val creditsUsed: Int = 0,
    val createdAt: Timestamp? = null
)

data class DeviceSecurityCheckItem(
    val id: String,
    val title: String,
    val guidance: String,
    val weight: Int,
    val completed: Boolean = false
)
