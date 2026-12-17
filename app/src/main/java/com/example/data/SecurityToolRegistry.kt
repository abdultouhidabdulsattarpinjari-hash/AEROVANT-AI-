package com.example.data

import com.example.model.SecurityCategory
import com.example.model.SecurityToolDefinition

object SecurityToolRegistry {

    const val DEFENSIVE_SECURITY_DIRECTIVE: String =
        "STRICTLY DEFENSIVE & ETHICAL SECURITY POLICY (MANDATORY):\n" +
            "1. Provide ONLY defensive, educational, privacy-preserving, or authorized configuration analysis.\n" +
            "2. NEVER generate exploits, malware, phishing lures, brute-force scripts, credential-stealing code, or bypasses against systems the user does not own.\n" +
            "3. Remind the user never to paste real banking PINs, OTPs, CVVs, or live production secrets.\n" +
            "4. Never fabricate CVE numbers, statutory penalties, or guaranteed legal/technical outcomes.\n" +
            "5. If the user asks about an active emergency or fraud, prioritize immediate safe containment and official reporting portals."

    val allTools: List<SecurityToolDefinition> =
        SECURITY_TOOLS_PART_1 + SECURITY_TOOLS_PART_2

    fun getToolsByCategory(category: SecurityCategory): List<SecurityToolDefinition> =
        allTools.filter { it.category == category }

    fun getToolById(id: String): SecurityToolDefinition? =
        allTools.find { it.id == id }

    fun searchTools(query: String): List<SecurityToolDefinition> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allTools
        return allTools.filter {
            it.name.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.category.displayName.lowercase().contains(q) ||
                it.id.lowercase().contains(q)
        }
    }

    fun buildSystemPrompt(tool: SecurityToolDefinition): String = buildString {
        append(DEFENSIVE_SECURITY_DIRECTIVE)
        append("\n\nROLE:\n")
        append(tool.systemPrompt)
    }

    fun buildUserPrompt(tool: SecurityToolDefinition, inputValues: Map<String, String>): String {
        var prompt = tool.userPromptTemplate
        tool.inputs.forEach { field ->
            val rawValue = inputValues[field.id]?.trim().orEmpty()
            val value = rawValue.ifBlank { field.defaultValue.ifBlank { "Not specified" } }
            prompt = prompt.replace("{{${field.id}}}", value)
        }
        return prompt
    }

    /**
     * Produces a safe summary for history/logs.
     * NEVER records raw passwords or flagged sensitive secrets in history/analytics.
     */
    fun buildRedactedInputSummary(tool: SecurityToolDefinition, inputValues: Map<String, String>): String {
        if (tool.containsSensitiveSecretInput) {
            return "[Sensitive input processed locally on-device — redacted for privacy]"
        }
        return tool.inputs.mapNotNull { field ->
            val v = inputValues[field.id]?.trim().orEmpty()
            if (v.isNotBlank()) "${field.label}: ${v.take(65)}" else null
        }.joinToString(" • ").ifBlank { tool.name }.take(400)
    }
}
