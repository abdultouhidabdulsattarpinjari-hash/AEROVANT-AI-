package com.example.util

import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.log2

data class PasswordStrengthReport(
    val scoreOutOf100: Int,
    val rating: String,
    val entropyBits: Double,
    val length: Int,
    val warnings: List<String>,
    val recommendations: List<String>
)

data class PhishingUrlReport(
    val riskScore: Int,
    val riskLevel: String,
    val host: String,
    val scheme: String,
    val findings: List<String>,
    val recommendations: List<String>
)

object SecurityLocalProcessor {

    private val secureRandom = SecureRandom()

    private val dicewareStyleWords = listOf(
        "anchor", "beacon", "canyon", "delta", "ember", "falcon", "glacier", "harbor",
        "indigo", "jasper", "kestrel", "lantern", "meadow", "nebula", "oakland", "pioneer",
        "quartz", "redwood", "saffron", "timber", "uplift", "verbena", "walnut", "zenith",
        "arctic", "basalt", "cedar", "drizzle", "eclipse", "fjord", "granite", "horizon",
        "island", "juniper", "kingdom", "lagoon", "monarch", "north", "orchard", "prairie",
        "ripple", "summit", "tundra", "valley", "willow", "zephyr", "cobalt", "compass"
    )

    private val shortenerDomains = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "is.gd", "buff.ly", "rb.gy", "cutt.ly"
    )

    private val suspiciousTlds = setOf(
        "zip", "mov", "xyz", "top", "click", "gq", "tk", "ml", "cf", "ga", "work", "loan"
    )

    /**
     * Evaluates password strength locally using Shannon entropy and pattern heuristics.
     * NEVER stores or echoes the raw password in output strings.
     */
    fun analyzePasswordStrength(password: String): PasswordStrengthReport {
        if (password.isEmpty()) {
            return PasswordStrengthReport(
                scoreOutOf100 = 0,
                rating = "Empty",
                entropyBits = 0.0,
                length = 0,
                warnings = listOf("No password entered."),
                recommendations = listOf("Use a unique 14+ character passphrase.")
            )
        }

        val length = password.length
        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }

        var pool = 0
        if (hasLower) pool += 26
        if (hasUpper) pool += 26
        if (hasDigit) pool += 10
        if (hasSymbol) pool += 32

        val shannonPerChar = password.groupingBy { it }
            .eachCount()
            .values
            .sumOf { count ->
                val p = count.toDouble() / length.toDouble()
                -p * log2(p)
            }
        val poolEntropy = if (pool > 0) length * log2(pool.toDouble()) else 0.0
        val entropyBits = ((poolEntropy * 0.65) + (shannonPerChar * length * 0.35))

        val warnings = mutableListOf<String>()
        val recommendations = mutableListOf<String>()
        var penalty = 0

        if (length < 8) {
            penalty += 35
            warnings.add("Length under 8 characters is vulnerable to offline brute force.")
            recommendations.add("Increase length to at least 14–16 characters.")
        } else if (length < 12) {
            penalty += 15
            warnings.add("Length under 12 characters falls below modern password standards.")
            recommendations.add("Use 14+ characters or a 4-word random passphrase.")
        }

        val varietyCount = listOf(hasLower, hasUpper, hasDigit, hasSymbol).count { it }
        if (varietyCount < 3) {
            penalty += 15
            warnings.add("Limited character class diversity ($varietyCount of 4 classes present).")
            recommendations.add("Mix uppercase, lowercase, numbers, and symbols (or 4+ unrelated words).")
        }

        val lowerPass = password.lowercase()
        val commonFragments = listOf("password", "qwerty", "123456", "admin", "welcome", "aerovant", "india", "letmein")
        if (commonFragments.any { lowerPass.contains(it) }) {
            penalty += 30
            warnings.add("Contains a predictable dictionary or keyboard sequence pattern.")
            recommendations.add("Remove dictionary words, names, or keyboard walks.")
        }

        if (Regex("(.)\\1{2,}").containsMatchIn(password)) {
            penalty += 10
            warnings.add("Contains 3+ repeated identical characters in a row.")
        }

        if (Regex("^[A-Za-z]+\\d{1,4}[!@#\$]?$").matches(password)) {
            penalty += 12
            warnings.add("Follows the common Word+Digits+Symbol cracking mask.")
        }

        val rawScore = ((entropyBits / 90.0) * 100.0).toInt().coerceIn(0, 100)
        val finalScore = (rawScore - penalty).coerceIn(5, 100)
        val rating = when {
            finalScore >= 80 -> "Strong"
            finalScore >= 55 -> "Moderate"
            finalScore >= 30 -> "Weak"
            else -> "Critical"
        }

        if (recommendations.isEmpty()) {
            recommendations.add("Store uniquely in a reputable password manager and enable phishing-resistant 2FA/Passkeys.")
        }

        return PasswordStrengthReport(
            scoreOutOf100 = finalScore,
            rating = rating,
            entropyBits = entropyBits,
            length = length,
            warnings = warnings,
            recommendations = recommendations
        )
    }

    fun generateSecurePassword(length: Int = 18, includeSymbols: Boolean = true): String {
        val safeLen = length.coerceIn(10, 64)
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val digits = "23456789"
        val symbols = "!@#\$%^&*()-_=+[]?"
        val fullAlphabet = buildString {
            append(lower).append(upper).append(digits)
            if (includeSymbols) append(symbols)
        }
        val chars = mutableListOf<Char>()
        chars.add(lower[secureRandom.nextInt(lower.length)])
        chars.add(upper[secureRandom.nextInt(upper.length)])
        chars.add(digits[secureRandom.nextInt(digits.length)])
        if (includeSymbols) chars.add(symbols[secureRandom.nextInt(symbols.length)])
        while (chars.size < safeLen) {
            chars.add(fullAlphabet[secureRandom.nextInt(fullAlphabet.length)])
        }
        chars.shuffle(secureRandom)
        return chars.joinToString("")
    }

    fun generatePassphrase(wordCount: Int = 5, separator: String = "-"): String {
        val count = wordCount.coerceIn(4, 10)
        val chosen = (1..count).map {
            dicewareStyleWords[secureRandom.nextInt(dicewareStyleWords.size)]
        }
        val numSuffix = secureRandom.nextInt(90) + 10
        return chosen.joinToString(separator) + "$separator$numSuffix"
    }

    fun computeHashHex(input: ByteArray, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(input)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeAllHashes(text: String): Map<String, String> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        return linkedMapOf(
            "SHA-256" to computeHashHex(bytes, "SHA-256"),
            "SHA-512" to computeHashHex(bytes, "SHA-512"),
            "SHA-1 (Legacy)" to computeHashHex(bytes, "SHA-1"),
            "MD5 (Legacy)" to computeHashHex(bytes, "MD5")
        )
    }

    fun verifyChecksum(computedHex: String, expectedHex: String): Boolean {
        val a = computedHex.trim().lowercase()
        val b = expectedHex.trim().lowercase()
        return a.isNotEmpty() && a == b
    }

    fun analyzeUrlForPhishing(rawUrl: String): PhishingUrlReport {
        val trimmed = rawUrl.trim()
        val normalized = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        val findings = mutableListOf<String>()
        val recommendations = mutableListOf<String>()
        var riskScore = 10

        val uri = runCatching { URI(normalized) }.getOrNull()
        val scheme = uri?.scheme?.lowercase().orEmpty().ifBlank { "unknown" }
        val host = uri?.host?.lowercase().orEmpty()
        val path = uri?.path?.lowercase().orEmpty()

        if (host.isBlank()) {
            return PhishingUrlReport(
                riskScore = 75,
                riskLevel = "High Suspicion (Malformed URL)",
                host = "(unparseable)",
                scheme = scheme,
                findings = listOf("URL could not be cleanly parsed into a valid domain host."),
                recommendations = listOf("Do not open malformed links received via SMS, WhatsApp, or email.")
            )
        }

        if (scheme == "http") {
            riskScore += 22
            findings.add("Uses unencrypted HTTP instead of HTTPS — traffic can be intercepted or tampered with.")
        }
        if (trimmed.contains("@")) {
            riskScore += 30
            findings.add("Contains '@' userinfo syntax often abused to hide the real destination domain.")
        }
        if (Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$").matches(host)) {
            riskScore += 35
            findings.add("Points directly to a raw IPv4 address instead of a verified domain name.")
        }
        if (host.contains("xn--")) {
            riskScore += 30
            findings.add("Contains Punycode ('xn--') which can indicate an Internationalized Domain Name (IDN) homograph lookalike attack.")
        }
        if (host in shortenerDomains) {
            riskScore += 18
            findings.add("Uses URL shortener ($host) which conceals the true landing page.")
        }
        val labels = host.split('.').filter { it.isNotBlank() }
        if (labels.size >= 4) {
            riskScore += 15
            findings.add("Excessive subdomain nesting (${labels.size} labels) often used to mimic trusted brands.")
        }
        val tld = labels.lastOrNull().orEmpty()
        if (tld in suspiciousTlds) {
            riskScore += 15
            findings.add("Top-level domain '.$tld' is frequently abused in bulk phishing campaigns.")
        }
        val lureWords = listOf("verify", "kyc", "urgent", "suspend", "refund", "bonus", "login", "wallet", "upi", "gift")
        val matchedLures = lureWords.filter { host.contains(it) || path.contains(it) }
        if (matchedLures.isNotEmpty()) {
            riskScore += 18
            findings.add("Contains high-urgency/credential-lure keywords: ${matchedLures.joinToString(", ")}.")
        }
        if (path.endsWith(".apk") || path.endsWith(".exe") || path.endsWith(".bat") || path.endsWith(".scr")) {
            riskScore += 35
            findings.add("Direct link to an executable/installer file — high malware delivery risk.")
        }

        val clamped = riskScore.coerceIn(5, 100)
        val level = when {
            clamped >= 70 -> "High Risk"
            clamped >= 40 -> "Moderate Suspicion"
            else -> "Low Heuristic Risk (Still verify sender independently)"
        }
        if (findings.isEmpty()) {
            findings.add("No obvious structural phishing markers detected in URL syntax.")
        }
        recommendations.add("Navigate directly by typing the official website or opening your official bank/service app instead of tapping links.")
        recommendations.add("Never enter OTPs, UPI PINs, or passwords on pages opened from SMS/WhatsApp/email messages.")

        return PhishingUrlReport(
            riskScore = clamped,
            riskLevel = level,
            host = host,
            scheme = scheme,
            findings = findings,
            recommendations = recommendations
        )
    }

    fun auditSecurityHeaders(rawHeaders: String): String {
        val lower = rawHeaders.lowercase()
        val checks = listOf(
            "Strict-Transport-Security" to "strict-transport-security",
            "Content-Security-Policy" to "content-security-policy",
            "X-Content-Type-Options" to "x-content-type-options",
            "X-Frame-Options" to "x-frame-options",
            "Referrer-Policy" to "referrer-policy",
            "Permissions-Policy" to "permissions-policy"
        )
        return buildString {
            appendLine("### HTTP Security Header Audit (On-Device)")
            var presentCount = 0
            checks.forEach { (title, key) ->
                val present = lower.contains(key)
                if (present) presentCount++
                appendLine("- **$title**: ${if (present) "PRESENT" else "MISSING"}")
            }
            if (lower.contains("set-cookie")) {
                val hasHttpOnly = lower.contains("httponly")
                val hasSecure = lower.contains("secure")
                val hasSameSite = lower.contains("samesite")
                appendLine("- **Cookie Flags**: HttpOnly=${if (hasHttpOnly) "Yes" else "MISSING"}, Secure=${if (hasSecure) "Yes" else "MISSING"}, SameSite=${if (hasSameSite) "Yes" else "MISSING"}")
            }
            appendLine("\n**Score**: $presentCount / ${checks.size} core defensive headers present.")
            appendLine("**Priority Fixes**: Add missing CSP, HSTS (`max-age=31536000; includeSubDomains`), and `X-Content-Type-Options: nosniff`.")
        }
    }

    fun inspectAndroidPermissions(rawPermissions: String): String {
        val upper = rawPermissions.uppercase()
        val catalog = mapOf(
            "BIND_ACCESSIBILITY_SERVICE" to ("HIGH" to "Can observe screen contents & automate taps — only allow trusted accessibility apps."),
            "REQUEST_INSTALL_PACKAGES" to ("HIGH" to "Can trigger APK sideload installs outside Play Store."),
            "SYSTEM_ALERT_WINDOW" to ("HIGH" to "Can draw overlays above banking/login screens (tapjacking risk)."),
            "READ_SMS" to ("HIGH" to "Can read incoming OTPs and banking messages."),
            "ACCESS_BACKGROUND_LOCATION" to ("ELEVATED" to "Tracks device location even when app is closed."),
            "ACCESS_FINE_LOCATION" to ("MEDIUM" to "Precise GPS tracking — restrict to 'While using the app'."),
            "RECORD_AUDIO" to ("MEDIUM" to "Microphone capture — grant only when active voice features are needed."),
            "CAMERA" to ("MEDIUM" to "Camera access — verify active indicator dot on Android 12+."),
            "READ_CONTACTS" to ("MEDIUM" to "Reads full address book — deny unless essential for messaging/calling.")
        )
        val matched = catalog.filterKeys { upper.contains(it) }
        return buildString {
            appendLine("### Android Permission Risk Inspection (On-Device)")
            if (matched.isEmpty()) {
                appendLine("No known high-risk Android permission strings matched verbatim in your paste. Paste manifest permissions (e.g., `READ_SMS`, `CAMERA`, `SYSTEM_ALERT_WINDOW`) to inspect each one.")
            } else {
                matched.forEach { (perm, info) ->
                    appendLine("- **$perm** [${info.first} Risk]: ${info.second}")
                }
            }
        }
    }

    fun scanAndRedactSecrets(rawText: String): Pair<Int, String> {
        var count = 0
        var redacted = rawText

        val patterns = listOf(
            Regex("""AIza[0-9A-Za-z\-_]{20,}""") to "[REDACTED_GOOGLE_API_KEY]",
            Regex("""hf_[0-9A-Za-z]{12,}""") to "[REDACTED_HF_TOKEN]",
            Regex("""sk-[0-9A-Za-z\-_]{16,}""") to "[REDACTED_SECRET_KEY]",
            Regex("""AKIA[0-9A-Z]{16}""") to "[REDACTED_AWS_KEY_ID]",
            Regex("""Bearer\s+[0-9A-Za-z\._\-]{16,}""") to "Bearer [REDACTED_TOKEN]",
            Regex("""[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}""") to "[REDACTED_EMAIL]",
            Regex("""\b\d{4}[\s-]?\d{4}[\s-]?\d{4}[\s-]?\d{4}\b""") to "[REDACTED_CARD_OR_16_DIGITS]"
        )
        patterns.forEach { (regex, replacement) ->
            val matches = regex.findAll(redacted).count()
            if (matches > 0) {
                count += matches
                redacted = regex.replace(redacted, replacement)
            }
        }
        return count to redacted
    }

    /**
     * Executes deterministic local security tools completely offline.
     * Returns null if tool requires cloud AI generation after optional local enrichment.
     */
    fun executeLocalToolIfSupported(toolId: String, inputValues: Map<String, String>): String? {
        return when (toolId) {
            "sec_password_strength" -> {
                val pwd = inputValues["password"].orEmpty()
                val report = analyzePasswordStrength(pwd)
                buildString {
                    appendLine("### On-Device Password Strength Report")
                    appendLine("- **Score**: ${report.scoreOutOf100} / 100 (**${report.rating}**)")
                    appendLine("- **Length**: ${report.length} characters")
                    appendLine("- **Estimated Entropy**: ${"%.1f".format(report.entropyBits)} bits")
                    if (report.warnings.isNotEmpty()) {
                        appendLine("\n**Findings:**")
                        report.warnings.forEach { appendLine("- $it") }
                    }
                    appendLine("\n**Recommendations:**")
                    report.recommendations.forEach { appendLine("- $it") }
                    appendLine("\n_Privacy Guarantee: Your password was checked purely in memory on-device and is NEVER saved or transmitted._")
                }
            }
            "sec_password_generator" -> {
                val len = inputValues["length"]?.toIntOrNull() ?: 18
                val sym = inputValues["symbols"]?.contains("No", ignoreCase = true) != true
                val pass1 = generateSecurePassword(len, sym)
                val pass2 = generateSecurePassword(len, sym)
                val phrase = generatePassphrase(5)
                buildString {
                    appendLine("### Cryptographically Random Credentials (SecureRandom)")
                    appendLine("- **Option 1 (${len.coerceIn(10, 64)} chars)**: `$pass1`")
                    appendLine("- **Option 2 (${len.coerceIn(10, 64)} chars)**: `$pass2`")
                    appendLine("- **Memorable Passphrase**: `$phrase`")
                    appendLine("\n_Generated locally via `java.security.SecureRandom`. Save in your password manager rather than reusing across sites._")
                }
            }
            "sec_passphrase_builder" -> {
                val words = inputValues["words"]?.toIntOrNull() ?: 5
                val sep = inputValues["separator"]?.takeIf { it.isNotBlank() }?.take(2) ?: "-"
                val p1 = generatePassphrase(words, sep)
                val p2 = generatePassphrase(words, sep)
                val p3 = generatePassphrase(words, sep)
                buildString {
                    appendLine("### High-Entropy Passphrases ($words words)")
                    appendLine("1. `$p1`")
                    appendLine("2. `$p2`")
                    appendLine("3. `$p3`")
                }
            }
            "sec_hash_generator" -> {
                val payload = inputValues["payload"].orEmpty()
                val hashes = computeAllHashes(payload)
                buildString {
                    appendLine("### On-Device Cryptographic Hash Digests")
                    hashes.forEach { (algo, hex) ->
                        appendLine("- **$algo**:\n  `$hex`")
                    }
                    appendLine("\n_Note: SHA-256 and SHA-512 are recommended for integrity verification; MD5 and SHA-1 are legacy only._")
                }
            }
            "sec_checksum_verifier" -> {
                val computed = inputValues["computed_hash"].orEmpty()
                val expected = inputValues["expected_hash"].orEmpty()
                val match = verifyChecksum(computed, expected)
                buildString {
                    appendLine("### Checksum Integrity Verification")
                    appendLine("- **Match Result**: ${if (match) "VERIFIED MATCH (File/text hash matches expected value)" else "MISMATCH (Do NOT trust or execute until verified)"}")
                    appendLine("- **Computed (Normalized)**: `${computed.trim().lowercase()}`")
                    appendLine("- **Expected (Normalized)**: `${expected.trim().lowercase()}`")
                }
            }
            "sec_phishing_url_analyzer" -> {
                val url = inputValues["url"].orEmpty()
                val report = analyzeUrlForPhishing(url)
                buildString {
                    appendLine("### On-Device Phishing URL Inspection")
                    appendLine("- **Risk Score**: ${report.riskScore} / 100 (**${report.riskLevel}**)")
                    appendLine("- **Parsed Scheme / Host**: `${report.scheme}://${report.host}`")
                    appendLine("\n**Indicators:**")
                    report.findings.forEach { appendLine("- $it") }
                    appendLine("\n**Safe Next Steps:**")
                    report.recommendations.forEach { appendLine("- $it") }
                }
            }
            "sec_http_header_auditor" -> auditSecurityHeaders(inputValues["headers"].orEmpty())
            "sec_android_permission_auditor" -> inspectAndroidPermissions(inputValues["permissions"].orEmpty())
            "sec_pii_redactor" -> {
                val raw = inputValues["text"].orEmpty()
                val (hits, clean) = scanAndRedactSecrets(raw)
                buildString {
                    appendLine("### On-Device PII & Secret Redaction ($hits sensitive matches masked)")
                    appendLine("\n```\n$clean\n```")
                }
            }
            else -> null
        }
    }
}
