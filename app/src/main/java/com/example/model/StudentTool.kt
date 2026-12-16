package com.example.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

enum class StudentCategory(
    val displayName: String,
    val shortLabel: String,
    val subtitle: String,
    val expectedCount: Int
) {
    STUDY_LEARNING(
        displayName = "Study & Learning",
        shortLabel = "Study",
        subtitle = "Concepts, notes, flashcards & memory mastery",
        expectedCount = 10
    ),
    EXAM_PREP(
        displayName = "Exam Preparation",
        shortLabel = "Exams",
        subtitle = "Quizzes, drills, viva prep & revision plans",
        expectedCount = 10
    ),
    SUBJECT_TOOLS(
        displayName = "Subject Tools",
        shortLabel = "Subjects",
        subtitle = "Math, Physics, Chemistry, Bio, CS & Humanities",
        expectedCount = 10
    ),
    WRITING_RESEARCH(
        displayName = "Writing & Research",
        shortLabel = "Writing",
        subtitle = "Essays, lab reports, citations & clarity coaching",
        expectedCount = 10
    ),
    PRODUCTIVITY(
        displayName = "Smart Student Productivity",
        shortLabel = "Productivity",
        subtitle = "Timetables, focus sessions, milestones & GPA strategy",
        expectedCount = 10
    ),
    CAREER_SKILLS(
        displayName = "Career & Skills",
        shortLabel = "Career",
        subtitle = "Resumes, cover letters, interviews & roadmaps",
        expectedCount = 5
    )
}

enum class StudentToolStatus(val displayLabel: String) {
    WORKING("Working"),
    CONFIGURATION_REQUIRED("Configuration Required"),
    TEMPORARILY_UNAVAILABLE("Temporarily Unavailable")
}

data class StudentToolDefinition(
    val id: String,
    val name: String,
    val category: StudentCategory,
    val description: String,
    val defaultCreditCost: Int = 3,
    val inputs: List<ToolInputField>,
    val systemPrompt: String,
    val userPromptTemplate: String,
    val supportsImageInput: Boolean = false,
    val requiresProPlan: Boolean = false,
    val status: StudentToolStatus = StudentToolStatus.WORKING,
    val providerRoute: String = "Firebase AI Logic (Gemini)"
)

data class StudentHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val toolId: String = "",
    val toolName: String = "",
    val category: String = "",
    val language: String = "English",
    val inputSummary: String = "",
    val output: String = "",
    val creditsUsed: Int = 0,
    val createdAt: Timestamp? = null
)

data class StudentPreferences(
    val favoriteToolIds: List<String> = emptyList(),
    val recentToolIds: List<String> = emptyList()
)
