package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.FreeModelApiRepository
import com.example.model.AccountApprovalStatus
import com.example.model.AiModelInfo
import com.example.model.AvailableAiModels
import com.example.model.ChatMessage
import com.example.model.UserEntitlementService
import com.example.model.UserWallet
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class ChatViewModel(
    private val aiRepo: AiRepository = AiRepository()
) : ViewModel() {

    constructor() : this(
        aiRepo = AiRepository()
    )

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome_greeting",
                role = "model",
                text = "Welcome to AEROVANT AI Chat! Ask me anything — scripts, video concepts, code, strategy, or writing.",
                modelName = "gemini-4-hydrogen"
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _selectedModel = MutableStateFlow(AvailableAiModels.models.first().id)
    val selectedModel: StateFlow<String> = _selectedModel.asStateFlow()

    private val _availableModels = MutableStateFlow(AvailableAiModels.allModelsWithFreeGateway())
    val availableModels: StateFlow<List<AiModelInfo>> = _availableModels.asStateFlow()

    private val _hasFreeModelKey = MutableStateFlow(false)
    val hasFreeModelKey: StateFlow<Boolean> = _hasFreeModelKey.asStateFlow()

    private var appContext: Context? = null

    fun attachContext(context: Context) {
        val app = context.applicationContext
        appContext = app
        refreshFreeModelCatalogState()
    }

    fun refreshFreeModelCatalogState() {
        val ctx = appContext
        val dynamic = FreeModelApiRepository.getCachedDynamicModels(ctx)
        _availableModels.value = AvailableAiModels.allModelsWithFreeGateway(dynamic)
        _hasFreeModelKey.value = FreeModelApiRepository.hasConfiguredKey(ctx)
    }

    fun setModel(modelId: String) {
        _selectedModel.value = modelId
    }

    private var latestWallet: UserWallet? = null
    private var latestIsVerifiedOwner: Boolean = false

    fun updateAccessState(userWallet: UserWallet?, isVerifiedOwner: Boolean) {
        latestWallet = userWallet
        latestIsVerifiedOwner = isVerifiedOwner
    }

    fun sendMessage(
        userText: String,
        userWallet: UserWallet? = latestWallet,
        isVerifiedOwner: Boolean = latestIsVerifiedOwner
    ) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _isStreaming.value) return

        val isSignedIn = runCatching { FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)
        if (isSignedIn && !UserEntitlementService.canRunProtectedAi(userWallet, isVerifiedOwner)) {
            val statusLabel = AccountApprovalStatus.fromId(userWallet?.accountStatus).label
            _messages.value = _messages.value + ChatMessage(
                role = "model",
                text = "Account access blocked ($statusLabel). Administrator approval is required before using AI Chat.",
                modelName = _selectedModel.value
            )
            return
        }

        // Capture prior conversation BEFORE appending the new user turn so history never duplicates userMsg
        val priorHistory = _messages.value.filter { it.id != "welcome_greeting" }

        val userMsg = ChatMessage(
            role = "user",
            text = trimmed,
            modelName = _selectedModel.value
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val emptyAssistantMsg = ChatMessage(
            id = assistantMsgId,
            role = "model",
            text = "",
            modelName = _selectedModel.value,
            isStreaming = true
        )

        _messages.value = _messages.value + userMsg + emptyAssistantMsg
        _isStreaming.value = true

        viewModelScope.launch {
            try {
                var latestText = ""

                aiRepo.chatStream(
                    history = priorHistory,
                    newMessage = trimmed,
                    selectedModel = _selectedModel.value,
                    context = appContext
                ).collect { snapshotText ->
                    latestText = snapshotText
                    _messages.value = _messages.value.map { msg ->
                        if (msg.id == assistantMsgId) {
                            msg.copy(text = latestText, isStreaming = true)
                        } else {
                            msg
                        }
                    }
                }

                _messages.value = _messages.value.map { msg ->
                    if (msg.id == assistantMsgId) {
                        msg.copy(
                            text = latestText.ifBlank { "Error: Model returned an empty response. Tap Regenerate to retry." },
                            isStreaming = false
                        )
                    } else {
                        msg
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.value = _messages.value.map { msg ->
                    if (msg.id == assistantMsgId) {
                        msg.copy(
                            text = "Error: ${e.localizedMessage ?: "Unable to complete response."}",
                            isStreaming = false
                        )
                    } else {
                        msg
                    }
                }
            } finally {
                _isStreaming.value = false
            }
        }
    }

    fun clearChat() {
        _messages.value = listOf(
            ChatMessage(
                id = "welcome_greeting",
                role = "model",
                text = "Chat cleared. What would you like to explore next?",
                modelName = _selectedModel.value
            )
        )
    }

    fun regenerate() {
        if (_isStreaming.value) return
        val lastUserIdx = _messages.value.indexOfLast { it.role == "user" }
        if (lastUserIdx < 0) return
        val lastUserText = _messages.value[lastUserIdx].text
        // Drop the last user turn and any following assistant reply before re-sending cleanly
        _messages.value = _messages.value.take(lastUserIdx)
        sendMessage(lastUserText)
    }
}
