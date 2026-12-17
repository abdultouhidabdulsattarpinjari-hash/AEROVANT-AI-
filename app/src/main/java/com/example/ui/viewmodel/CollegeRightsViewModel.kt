package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AuthRepository
import com.example.data.CollegeRightsRegistry
import com.example.data.FirestoreRepository
import com.example.model.AccountApprovalStatus
import com.example.model.CollegeRightsToolDefinition
import com.example.model.ComplaintAuthority
import com.example.model.StudentAgeGroup
import com.example.model.UserEntitlementService
import com.example.model.UserWallet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "CollegeRightsVM"

sealed class CollegeRightsAiState {
    data object Idle : CollegeRightsAiState()
    data class Loading(val partialText: String = "") : CollegeRightsAiState()
    data class Success(val text: String, val creditsUsed: Int) : CollegeRightsAiState()
    data class Error(val message: String) : CollegeRightsAiState()
}

class CollegeRightsViewModel(
    application: Application,
    private val aiRepo: AiRepository = AiRepository(),
    private val firestoreRepo: FirestoreRepository = FirestoreRepository(application),
    private val authRepo: AuthRepository = AuthRepository()
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        aiRepo = AiRepository(),
        firestoreRepo = FirestoreRepository(application),
        authRepo = AuthRepository()
    )

    private val _aiState = MutableStateFlow<CollegeRightsAiState>(CollegeRightsAiState.Idle)
    val aiState: StateFlow<CollegeRightsAiState> = _aiState.asStateFlow()

    private val _checkedEvidenceSteps = MutableStateFlow<Set<Int>>(emptySet())
    val checkedEvidenceSteps: StateFlow<Set<Int>> = _checkedEvidenceSteps.asStateFlow()

    private var activeJob: Job? = null

    fun resetAiState() {
        activeJob?.cancel()
        _aiState.value = CollegeRightsAiState.Idle
    }

    fun toggleEvidenceStep(index: Int) {
        val current = _checkedEvidenceSteps.value.toMutableSet()
        if (!current.add(index)) {
            current.remove(index)
        }
        _checkedEvidenceSteps.value = current
    }

    fun generateLocalTemplate(
        tool: CollegeRightsToolDefinition,
        authority: ComplaintAuthority,
        ageGroup: StudentAgeGroup,
        studentName: String,
        institutionName: String,
        incidentDateLocation: String,
        incidentSummary: String,
        evidenceNotes: String
    ): String {
        return CollegeRightsRegistry.buildEditableComplaintTemplate(
            tool = tool,
            authority = authority,
            ageGroup = ageGroup,
            studentName = studentName,
            institutionName = institutionName,
            incidentDateLocation = incidentDateLocation,
            incidentSummary = incidentSummary,
            evidenceNotes = evidenceNotes
        )
    }

    fun generateAiLegalGuidanceAndDraft(
        tool: CollegeRightsToolDefinition,
        authority: ComplaintAuthority,
        ageGroup: StudentAgeGroup,
        injuredOrThreatened: Boolean,
        studentName: String,
        institutionName: String,
        incidentDateLocation: String,
        incidentSummary: String,
        evidenceNotes: String,
        userWallet: UserWallet?,
        onDraftReady: (String) -> Unit
    ) {
        val uid = authRepo.currentUser?.uid
        if (uid == null) {
            _aiState.value = CollegeRightsAiState.Error("Please sign in to run AI legal guidance. Offline templates & official helplines remain available immediately.")
            return
        }
        if (!UserEntitlementService.canRunProtectedAi(userWallet)) {
            val statusLabel = AccountApprovalStatus.fromId(userWallet?.accountStatus).label
            _aiState.value = CollegeRightsAiState.Error("Account status ($statusLabel) must be approved before using AI legal drafting.")
            return
        }
        if (tool.requiresAgeGroupCheck && ageGroup == StudentAgeGroup.UNSPECIFIED) {
            _aiState.value = CollegeRightsAiState.Error("Please select Below 18 (Minor) or 18 or Above (Adult) so age-appropriate safeguards are shown accurately.")
            return
        }
        if (incidentSummary.trim().length < 15) {
            _aiState.value = CollegeRightsAiState.Error("Please describe the situation factually (at least 15 characters) before requesting AI guidance.")
            return
        }

        val effectiveCost = tool.creditCost
        val balance = userWallet?.creditsBalance ?: 0L
        val hasPass = (userWallet?.freeToolPasses ?: 0L) > 0L
        if (userWallet?.isOwner != true && !hasPass && balance < effectiveCost) {
            _aiState.value = CollegeRightsAiState.Error("Insufficient credits (Balance: $balance, Required: $effectiveCost). Offline templates remain free to edit and export.")
            return
        }
        val charged = if (userWallet?.isOwner == true || hasPass) 0 else effectiveCost

        val userPrompt = buildString {
            appendLine("Tool: ${tool.name}")
            appendLine("Target Authority: ${authority.displayName}")
            appendLine("Student Age Category: ${ageGroup.label}")
            appendLine("Physical Injury or Ongoing Threat Reported: ${if (injuredOrThreatened) "YES" else "No / Unspecified"}")
            appendLine("Institution: ${institutionName.ifBlank { "[Not provided]" }}")
            appendLine("Complainant Alias/Name: ${studentName.ifBlank { "[Keep Confidential Placeholder]" }}")
            appendLine("Date/Time/Location: ${incidentDateLocation.ifBlank { "[Insert Exact Date, Time & Place]" }}")
            appendLine("Factual Incident Summary: ${incidentSummary.trim()}")
            appendLine("Evidence Mentioned: ${evidenceNotes.ifBlank { "[None listed yet]" }}")
            appendLine()
            appendLine("Please respond in 2 clear sections:")
            appendLine("## 1. Immediate Safety & Verified Procedural Guidance (India)")
            appendLine("- Cover safety steps, medical attention/MLC recommendation if injured, age-specific protections (${ageGroup.label}), evidence & CCTV preservation, Institutional SGRC / University / UGC / Police approach, and NALSA free legal aid.")
            appendLine("- Reference verified portals (UGC, India Code, NALSA, MoE, Anti-Ragging, Digital Police) with verification date ${CollegeRightsRegistry.VERIFIED_SOURCES_DATE}. Do NOT invent statute section numbers or penalties.")
            appendLine("## 2. Editable Formal Complaint Draft (${authority.displayName})")
            appendLine("- Use strictly factual wording based ONLY on the facts above; insert [Placeholder] brackets wherever details are missing. Never invent witnesses.")
        }

        activeJob?.cancel()
        _aiState.value = CollegeRightsAiState.Loading("")

        activeJob = viewModelScope.launch {
            var latest = ""
            try {
                aiRepo.executeMultimodalToolStream(
                    systemPrompt = tool.systemPrompt,
                    userPrompt = userPrompt,
                    image = null,
                    modelOverride = "gemini-4-hydrogen",
                    context = getApplication()
                ).collect { chunk ->
                    latest = chunk
                    _aiState.value = CollegeRightsAiState.Loading(chunk)
                }

                if (latest.isBlank()) {
                    _aiState.value = CollegeRightsAiState.Error("AI returned empty output. No credits deducted.")
                    return@launch
                }

                firestoreRepo.deductCredits(
                    userId = uid,
                    toolId = tool.id,
                    cost = effectiveCost,
                    toolName = "Student Rights: ${tool.name}"
                )
                firestoreRepo.logStudentToolUsage(
                    userId = uid,
                    toolId = tool.id,
                    toolName = tool.name,
                    category = "College Student Rights & Safety AI",
                    creditsUsed = charged
                )

                _aiState.value = CollegeRightsAiState.Success(latest, charged)
                onDraftReady(latest)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "College rights AI guidance error", e)
                _aiState.value = CollegeRightsAiState.Error(
                    (e.message?.takeIf { it.isNotBlank() } ?: "Unable to connect right now. Use the offline template generator below — no credits deducted.")
                )
            }
        }
    }
}
