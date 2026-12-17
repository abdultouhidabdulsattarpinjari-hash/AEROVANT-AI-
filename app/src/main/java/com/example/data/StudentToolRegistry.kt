package com.example.data

import com.example.model.StudentCategory
import com.example.model.StudentToolDefinition

object StudentToolRegistry {

    val outputLanguages: List<String> = listOf(
        "English",
        "Hindi (हिंदी)",
        "Hinglish (Easy Hindi + English)",
        "Urdu (اردو)",
        "Spanish (Español)",
        "French (Français)",
        "German (Deutsch)",
        "Arabic (العربية)"
    )

    const val STUDENT_GUARDRAILS_DIRECTIVE: String =
        "STUDENT-FRIENDLY EDUCATIONAL POLICY (MANDATORY):\n" +
            "1. Use simple, crystal-clear explanations suited for learners, breaking difficult ideas into small logical steps.\n" +
            "2. Teach step-by-step understanding (explain the 'why') and encourage genuine learning instead of blindly writing copy-paste homework answers.\n" +
            "3. Keep all content strictly age-appropriate, safe, encouraging, and academically honest.\n" +
            "4. Explicitly state uncertainty whenever a fact, date, formula condition, handwriting detail, or source cannot be verified.\n" +
            "5. NEVER invent fake textbook references, page numbers, citations, DOIs, or guaranteed exam paper predictions/leaks."

    val allTools: List<StudentToolDefinition> =
        STUDENT_TOOLS_PART_1 + STUDENT_TOOLS_PART_2 + STUDENT_TOOLS_PART_3

    fun getToolsByCategory(category: StudentCategory): List<StudentToolDefinition> =
        allTools.filter { it.category == category }

    fun getToolById(id: String): StudentToolDefinition? =
        allTools.find { it.id == id }

    fun searchTools(query: String): List<StudentToolDefinition> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allTools
        return allTools.filter {
            it.name.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.category.displayName.lowercase().contains(q) ||
                it.id.lowercase().contains(q)
        }
    }

    fun buildSystemPrompt(tool: StudentToolDefinition, selectedLanguage: String): String {
        return buildString {
            append(STUDENT_GUARDRAILS_DIRECTIVE)
            append("\n\nOUTPUT LANGUAGE REQUIREMENT:\n")
            append("Write your entire response clearly in $selectedLanguage (keep standard technical symbols/formulas readable).")
            append("\n\nROLE:\n")
            append(tool.systemPrompt)
        }
    }

    fun buildUserPrompt(tool: StudentToolDefinition, inputValues: Map<String, String>): String {
        var prompt = tool.userPromptTemplate
        tool.inputs.forEach { field ->
            val rawValue = inputValues[field.id]?.trim().orEmpty()
            val value = rawValue.ifBlank {
                field.defaultValue.ifBlank { "Not specified" }
            }
            prompt = prompt.replace("{{${field.id}}}", value)
        }
        return prompt
    }

    fun buildInputSummary(tool: StudentToolDefinition, inputValues: Map<String, String>, hasImage: Boolean): String {
        val summary = tool.inputs.mapNotNull { field ->
            val v = inputValues[field.id]?.trim().orEmpty()
            if (v.isNotBlank()) "${field.label}: ${v.take(70)}" else null
        }.joinToString(" • ")
        val withImage = if (hasImage) {
            if (summary.isNotBlank()) "[Photo Attached] $summary" else "[Photo Attached] ${tool.name}"
        } else {
            summary
        }
        return withImage.ifBlank { tool.name }.take(450)
    }
}
