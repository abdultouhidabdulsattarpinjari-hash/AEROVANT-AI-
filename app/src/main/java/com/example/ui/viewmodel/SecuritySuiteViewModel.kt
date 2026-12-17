package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AuthRepository
import com.example.data.FirestoreRepository
import com.example.data.SecurityToolRegistry
import com.example.model.AccountApprovalStatus
import com.example.model.DeviceSecurityCheckItem
import com.example.model.SecurityExecutionMode
import com.example.model.SecurityHistoryEntry
import com.example.model.SecurityToolDefinition
import com.example.model.UserEntitlementService
import com.example.model.UserWallet
import com.example.util.SecurityLocalProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "SecuritySuiteVM"
private const val PREFS_NAME = "aerovant_security_suite_prefs"
private const val KEY_COMPLETED_CHECKS = "completed_security_checks"

sealed class SecurityRunState {
    data object Idle : SecurityRunState()
    data class Streaming(val partialText: String) : SecurityRunState()
    data class Success(
        val output: String,
        val creditsCharged: Int,
        val isOnDeviceOnly: Boolean
    ) : SecurityRunState()
    data class Error(val message: String) : SecurityRunState()
}

class SecuritySuiteViewModel(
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

    private val _history = MutableStateFlow<List<SecurityHistoryEntry>>(emptyList())
    val history: StateFlow<List<SecurityHistoryEntry>> = _history.asStateFlow()

    private val _runState = MutableStateFlow<SecurityRunState>(SecurityRunState.Idle)
    val runState: StateFlow<SecurityRunState> = _runState.asStateFlow()

    private val _checklist = MutableStateFlow(loadInitialChecklist())
    val checklist: StateFlow<List<DeviceSecurityCheckItem>> = _checklist.asStateFlow()

    private var activeJob: Job? = null
    private var historyObserverJob: Job? = null

    init {
        viewModelScope.launch {
            authRepo.authStateFlow().collect { user ->
                historyObserverJob?.cancel()
                if (user != null) {
                    historyObserverJob = viewModelScope.launch {
                        firestoreRepo.observeSecurityHistory(user.uid)
                            .catch { e -> Log.w(TAG, "Security history observe error", e) }
                            .collect { _history.value = it }
                    }
                } else {
                    _history.value = emptyList()
                }
            }
        }
    }

    fun clearRunState() {
        activeJob?.cancel()
        _runState.value = SecurityRunState.Idle
    }

    fun toggleChecklistItem(itemId: String) {
        val updated = _checklist.value.map {
            if (it.id == itemId) it.copy(completed = !it.completed) else it
        }
        _checklist.value = updated
        saveCompletedChecklistIds(updated.filter { it.completed }.map { it.id }.toSet())
    }

    fun securityReadinessScore(): Int {
        val items = _checklist.value
        val totalWeight = items.sumOf { it.weight }.coerceAtLeast(1)
        val completedWeight = items.filter { it.completed }.sumOf { it.weight }
        return ((completedWeight.toFloat() / totalWeight.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    fun saveChecklistReport() {
        val uid = authRepo.currentUser?.uid ?: return
        val score = securityReadinessScore()
        val pending = _checklist.value.filterNot { it.completed }.joinToString(", ") { it.title }
        viewModelScope.launch {
            firestoreRepo.saveSecurityReport(
                title = "Personal Device Security Readiness Snapshot",
                category = "Device & Account Hygiene",
                summary = "Score: $score/100. Pending items: ${pending.ifBlank { "All completed!" }}",
                scoreOutOf100 = score
            )
        }
    }

    suspend fun computeFileSha256(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = getApplication<Application>().contentResolver
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Unable to read selected file.")
            SecurityLocalProcessor.computeHashHex(bytes, "SHA-256")
        }
    }

    fun executeSecurityTool(
        tool: SecurityToolDefinition,
        inputValues: Map<String, String>,
        userWallet: UserWallet?,
        consentGivenForCloudAi: Boolean,
        disabledToolIds: Set<String> = emptySet()
    ) {
        if (tool.id in disabledToolIds) {
            _runState.value = SecurityRunState.Error("${tool.name} is temporarily disabled by an administrator.")
            return
        }

        val uid = authRepo.currentUser?.uid
        if (uid == null) {
            _runState.value = SecurityRunState.Error("Please sign in to run Security AI Suite tools.")
            return
        }

        if (!UserEntitlementService.canRunProtectedAi(userWallet)) {
            val statusLabel = AccountApprovalStatus.fromId(userWallet?.accountStatus).label
            _runState.value = SecurityRunState.Error("Account status ($statusLabel) must be approved before using Security AI tools.")
            return
        }

        val missing = tool.inputs.firstOrNull { it.isRequired && inputValues[it.id].isNullOrBlank() }
        if (missing != null) {
            _runState.value = SecurityRunState.Error("Please fill in '${missing.label}' before running.")
            return
        }

        // Offline local deterministic path (no network, zero credits, zero plaintext password storage)
        if (tool.executionMode == SecurityExecutionMode.LOCAL_DETERMINISTIC) {
            activeJob?.cancel()
            activeJob = viewModelScope.launch {
                val output = withContext(Dispatchers.Default) {
                    SecurityLocalProcessor.executeLocalToolIfSupported(tool.id, inputValues)
                }
                if (output.isNullOrBlank()) {
                    _runState.value = SecurityRunState.Error("Local processor returned empty output.")
                    return@launch
                }
                val redactedSummary = SecurityToolRegistry.buildRedactedInputSummary(tool, inputValues)
                // Save history ONLY if tool does not handle raw user passwords directly (for password tester, log anonymized score metadata only)
                val historyOutput = if (tool.id == "sec_password_strength" || tool.id == "sec_password_generator" || tool.id == "sec_passphrase_builder") {
                    "Executed ${tool.name} locally on-device. Raw secret values are excluded from saved history for your security."
                } else {
                    output
                }
                firestoreRepo.saveSecurityHistory(
                    SecurityHistoryEntry(
                        userId = uid,
                        toolId = tool.id,
                        toolName = tool.name,
                        category = tool.category.displayName,
                        executionMode = tool.executionMode.label,
                        redactedInputSummary = redactedSummary,
                        output = historyOutput,
                        creditsUsed = 0
                    )
                )
                firestoreRepo.logSecurityToolUsage(
                    userId = uid,
                    toolId = tool.id,
                    toolName = tool.name,
                    category = tool.category.displayName,
                    executionMode = tool.executionMode.label,
                    creditsUsed = 0
                )
                _runState.value = SecurityRunState.Success(
                    output = output,
                    creditsCharged = 0,
                    isOnDeviceOnly = true
                )
            }
            return
        }

        // Explicit consent check before transmitting user-provided security text to cloud AI
        if (!consentGivenForCloudAi) {
            _runState.value = SecurityRunState.Error(
                "Please confirm the Privacy Consent checkbox (confirming sensitive OTPs/passwords/secrets are removed) before sending input to Cloud AI."
            )
            return
        }

        val effectiveCost = tool.defaultCreditCost
        val balance = userWallet?.creditsBalance ?: 0L
        val hasPass = (userWallet?.freeToolPasses ?: 0L) > 0L
        if (userWallet?.isOwner != true && !hasPass && balance < effectiveCost) {
            _runState.value = SecurityRunState.Error(
                "Insufficient credits (Balance: $balance, Required: $effectiveCost). Watch an ad or upgrade to continue."
            )
            return
        }
        val charged = if (userWallet?.isOwner == true || hasPass) 0 else effectiveCost

        // Automatically scrub accidental secrets before sending to AI
        val scrubbedInputs = inputValues.mapValues { (_, v) ->
            SecurityLocalProcessor.scanAndRedactSecrets(v).second
        }
        val sysPrompt = SecurityToolRegistry.buildSystemPrompt(tool)
        val userPrompt = SecurityToolRegistry.buildUserPrompt(tool, scrubbedInputs)
        val redactedSummary = SecurityToolRegistry.buildRedactedInputSummary(tool, scrubbedInputs)

        activeJob?.cancel()
        _runState.value = SecurityRunState.Streaming("")

        activeJob = viewModelScope.launch {
            var latestText = ""
            try {
                aiRepo.executeMultimodalToolStream(
                    systemPrompt = sysPrompt,
                    userPrompt = userPrompt,
                    image = null,
                    modelOverride = "gemini-4-hydrogen",
                    context = getApplication()
                ).collect { chunk ->
                    latestText = chunk
                    _runState.value = SecurityRunState.Streaming(chunk)
                }

                if (latestText.isBlank()) {
                    _runState.value = SecurityRunState.Error("The AI engine returned an empty response. No credits were deducted.")
                    return@launch
                }

                firestoreRepo.deductCredits(
                    userId = uid,
                    toolId = tool.id,
                    cost = effectiveCost,
                    toolName = "Security AI: ${tool.name}"
                )
                firestoreRepo.saveSecurityHistory(
                    SecurityHistoryEntry(
                        userId = uid,
                        toolId = tool.id,
                        toolName = tool.name,
                        category = tool.category.displayName,
                        executionMode = tool.executionMode.label,
                        redactedInputSummary = redactedSummary,
                        output = latestText,
                        creditsUsed = charged
                    )
                )
                firestoreRepo.logSecurityToolUsage(
                    userId = uid,
                    toolId = tool.id,
                    toolName = tool.name,
                    category = tool.category.displayName,
                    executionMode = tool.executionMode.label,
                    creditsUsed = charged
                )

                _runState.value = SecurityRunState.Success(
                    output = latestText,
                    creditsCharged = charged,
                    isOnDeviceOnly = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Security tool execution failed", e)
                _runState.value = SecurityRunState.Error(
                    (e.message?.takeIf { it.isNotBlank() } ?: "Security analysis failed due to a temporary connection issue.") +
                        "\n\nNo credits were deducted."
                )
            }
        }
    }

    fun deleteHistoryEntry(entryId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteSecurityHistory(entryId)
        }
    }

    private fun loadInitialChecklist(): List<DeviceSecurityCheckItem> {
        val completedIds = try {
            getApplication<Application>().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getStringSet(KEY_COMPLETED_CHECKS, emptySet())
                ?: emptySet()
        } catch (_: Throwable) {
            emptySet()
        }
        return defaultSecurityChecklist().map { it.copy(completed = it.id in completedIds) }
    }

    private fun saveCompletedChecklistIds(ids: Set<String>) {
        try {
            getApplication<Application>().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_COMPLETED_CHECKS, ids)
                .apply()
        } catch (_: Throwable) {
            // Safe no-op in non-Android unit test context
        }
    }

    companion object {
        fun defaultSecurityChecklist(): List<DeviceSecurityCheckItem> = listOf(
            DeviceSecurityCheckItem("chk_screen_lock", "Strong PIN / Biometric Lock Enabled", "Use a 6+ digit PIN or alphanumeric passphrase.", 15),
            DeviceSecurityCheckItem("chk_2fa_email", "Primary Email Protected with App 2FA / Passkey", "Move primary Gmail/Outlook off SMS OTP.", 20),
            DeviceSecurityCheckItem("chk_play_protect", "Google Play Protect & Auto-Updates Active", "Verify Play Protect scanning is enabled.", 15),
            DeviceSecurityCheckItem("chk_private_dns", "Private DNS (DoT) Enabled", "Encrypt DNS lookups against public Wi-Fi spoofing.", 15),
            DeviceSecurityCheckItem("chk_sim_pin", "SIM Lock PIN & Find My Device Active", "Protect mobile number and enable remote erase.", 15),
            DeviceSecurityCheckItem("chk_backups", "3-2-1 Encrypted Backup Verified", "Ensure thesis, notes & photos have offline/cloud backup.", 20)
        )
    }
}
