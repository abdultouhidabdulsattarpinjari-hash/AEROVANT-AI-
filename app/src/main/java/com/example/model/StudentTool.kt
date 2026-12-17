package com.example.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

enum class StudentCategory(
    val displayName: String,
    val shortLabel: String,
    val subtitle: String,
    val expectedCount: Int
) {
    AI_LEARNING(
        displayName = "AI Learning",
        shortLabel = "AI Learn",
        subtitle = "Concept tutors, analogies, Feynman recall & visual breakdowns",
        expectedCount = 10
    ),
    MATHEMATICS(
        displayName = "Mathematics",
        shortLabel = "Math",
        subtitle = "Algebra, calculus, geometry, statistics, proofs & word problems",
        expectedCount = 10
    ),
    SCIENCE(
        displayName = "Science",
        shortLabel = "Science",
        subtitle = "Physics, chemistry, biology, genetics, earth & space sciences",
        expectedCount = 10
    ),
    EXAM_PREP(
        displayName = "Exam Preparation",
        shortLabel = "Exams",
        subtitle = "Quizzes, MCQ drills, viva prep, mock tests & revision sheets",
        expectedCount = 10
    ),
    NOTES_DOCUMENTS(
        displayName = "Notes and Documents",
        shortLabel = "Notes",
        subtitle = "Summaries, Cornell notes, flashcards, photo notes & mind maps",
        expectedCount = 10
    ),
    LANGUAGE_LEARNING(
        displayName = "Language Learning",
        shortLabel = "Language",
        subtitle = "Grammar coaching, translation, vocabulary, speaking & scripts",
        expectedCount = 10
    ),
    CODING_EDUCATION(
        displayName = "Coding Education",
        shortLabel = "Coding",
        subtitle = "Debugging, DSA, SQL, Kotlin, Python, complexity & Git coaching",
        expectedCount = 10
    ),
    RESEARCH_PROJECTS(
        displayName = "Research and Projects",
        shortLabel = "Research",
        subtitle = "Theses, citations, lab reports, literature reviews & capstones",
        expectedCount = 10
    ),
    CAREER_SKILLS(
        displayName = "Career and Skills",
        shortLabel = "Career",
        subtitle = "Resumes, SOPs, mock interviews, portfolios & skill roadmaps",
        expectedCount = 10
    ),
    PRODUCTIVITY(
        displayName = "Student Productivity",
        shortLabel = "Focus",
        subtitle = "Timetables, Pomodoro plans, milestone breakers & GPA strategy",
        expectedCount = 10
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

data class StudyProgressSnapshot(
    val userId: String = "",
    val selectedSubjects: List<String> = listOf("Mathematics", "Science", "Computer Science"),
    val dailyStudyGoalMinutes: Int = 90,
    val reminderEnabled: Boolean = false,
    val reminderTimeLabel: String = "07:00 PM",
    val completedTopicsCount: Int = 0,
    val quizAveragePercent: Int = 0,
    val activeStudyPlanTitle: String = "",
    val activeStudyPlanSummary: String = "",
    val updatedAt: Timestamp? = null
)
