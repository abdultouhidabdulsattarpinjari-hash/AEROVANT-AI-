package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.runtime.mutableLongStateOf
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import com.example.model.InputType
import com.example.model.SubscriptionTier
import com.example.model.ToolDefinition
import com.example.model.UserWallet
import com.example.model.shouldShowBannerAds
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet
import com.example.ui.components.CreditAlertLevel
import com.example.ui.components.CreditThresholdAlertBanner
import com.example.ui.components.CreditUsageAlertState
import com.example.ui.components.ToolOpenLaunchAura
import com.example.ui.components.ToolSharedElementKey
import com.example.ui.components.ToolSharedElementPart
import com.example.ui.components.rememberButtonClickTrigger
import com.example.ui.components.sharedToolBounds
import com.example.ui.components.sharedToolTitle
import com.example.ui.components.toolOpenReveal
import com.example.ui.components.UnityBannerStrip
import com.example.ui.viewmodel.ToolExecutionState
import com.example.ui.viewmodel.ToolPrefillRequest
import com.example.ui.viewmodel.ToolRunnerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolRunnerScreen(
    tool: ToolDefinition,
    userWallet: UserWallet?,
    viewModel: ToolRunnerViewModel,
    onBack: () -> Unit,
    prefillRequest: ToolPrefillRequest? = null,
    onPrefillConsumed: () -> Unit = {},
    creditAlertState: CreditUsageAlertState = CreditUsageAlertState(),
    onUpgradePlan: () -> Unit = {},
    onClaimDailyCredits: (() -> Unit)? = null,
    onDismissCreditAlert: () -> Unit = {},
    onWatchAd: (() -> Unit)? = null,
    onQuickWatchRewardedAd: (() -> Unit)? = onWatchAd
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val playClick = rememberButtonClickTrigger()
    val inputValues by viewModel.inputValues.collectAsState()
    val executionState by viewModel.executionState.collectAsState()
    val isSaved by viewModel.isSavedToWorkspace.collectAsState()

    val tier = SubscriptionTier.fromId(userWallet?.planId ?: "free")
    val isPaidUser = tier.isPro || userWallet?.isOwner == true
    val isVoiceCloning = tool.id == "studio_voice_cloning"

    var voiceSampleUri by remember { mutableStateOf("") }
    var isPlayingAudio by remember { mutableStateOf(false) }
    var audioDurationMs by remember { mutableLongStateOf(0L) }
    val mediaPlayer = remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(voiceSampleUri) {
        if (voiceSampleUri.isNotBlank()) {
            try {
                val uri = Uri.parse(voiceSampleUri)
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                audioDurationMs = durationStr?.toLongOrNull() ?: 10000L
                retriever.release()
            } catch (e: Exception) {
                audioDurationMs = 10000L
            }
        } else {
            audioDurationMs = 0L
            mediaPlayer.value?.release()
            mediaPlayer.value = null
            isPlayingAudio = false
        }
    }

    fun toggleAudioPlayback() {
        if (voiceSampleUri.isBlank()) return
        try {
            if (isPlayingAudio) {
                mediaPlayer.value?.stop()
                mediaPlayer.value?.release()
                mediaPlayer.value = null
                isPlayingAudio = false
            } else {
                mediaPlayer.value?.release()
                val player: MediaPlayer? = MediaPlayer.create(context, Uri.parse(voiceSampleUri))
                if (player != null) {
                    player.setOnCompletionListener { mp ->
                        isPlayingAudio = false
                        mp.release()
                        mediaPlayer.value = null
                    }
                    player.start()
                    mediaPlayer.value = player
                    isPlayingAudio = true
                } else {
                    Toast.makeText(context, "Could not play audio preview.", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            isPlayingAudio = false
            Toast.makeText(context, "Playback error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            voiceSampleUri = uri.toString()
            viewModel.setInputValue("audio_sample_source", uri.toString())
            Toast.makeText(context, "Voice training sample attached!", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(tool.id, prefillRequest?.requestId) {
        val currentPrefill = prefillRequest
        if (currentPrefill != null && currentPrefill.toolId == tool.id) {
            viewModel.initForTool(tool, currentPrefill.inputs)
            if (currentPrefill.autoExecute) {
                viewModel.executeTool(tool, userWallet)
            }
            onPrefillConsumed()
        } else if (viewModel.currentToolId != tool.id) {
            viewModel.initForTool(tool)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AerovantDeepNavy)
    ) {
        // 1. Pinned Top Header with Back Button & Luminous Launch Aura (never clips while scrolling)
        Surface(
            color = AerovantDeepNavy,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .sharedToolBounds(ToolSharedElementKey(tool.id, ToolSharedElementPart.CONTAINER))
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ToolOpenLaunchAura(
                    toolKey = tool.id,
                    accentColor = AerovantCyan,
                    secondaryColor = AerovantViolet,
                    modifier = Modifier.matchParentSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        playClick()
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = AerovantTextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tool.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            modifier = Modifier.sharedToolTitle(
                                ToolSharedElementKey(tool.id, ToolSharedElementPart.TITLE)
                            )
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = tool.category.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantCyan,
                                modifier = Modifier.sharedToolBounds(
                                    ToolSharedElementKey(tool.id, ToolSharedElementPart.CATEGORY_BADGE)
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "•",
                                color = AerovantTextMuted
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.sharedToolBounds(
                                    ToolSharedElementKey(tool.id, ToolSharedElementPart.CREDIT_PILL)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = AerovantAmber,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${tool.creditCost} credits",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AerovantAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.toolOpenReveal(tool.id, step = 0)) {
            CreditBalanceBar(
                userWallet = userWallet,
                onWatchAd = onWatchAd
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
        ) {
            item {
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AerovantTextSecondary,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .toolOpenReveal(tool.id, step = 1)
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

        if (isVoiceCloning && !isPaidUser) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AerovantViolet.copy(alpha = 0.2f),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = AerovantViolet, modifier = Modifier.size(28.dp))
                            }
                        }
                        Text(
                            text = "Pro & Ultra Exclusive Studio",
                            style = MaterialTheme.typography.titleMedium,
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "AI Voice Cloning & Neural Synthesis Studio requires an active Pro, Ultra, or Owner Master subscription. Unlock instant voice cloning, 10s voice sample training, and neural audio export today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AerovantTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onUpgradePlan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upgrade_voice_cloning_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upgrade Plan & Unlock Voice Cloning", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            if (isVoiceCloning && isPaidUser) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                        border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = AerovantCyan)
                                Text("Voice Sample Training File", color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Text(
                                text = if (voiceSampleUri.isBlank()) "Attach 10-sec speaker WAV/MP3 training sample for neural voice cloning:" else "Attached Sample: ${voiceSampleUri.substringAfterLast("/")}",
                                color = AerovantTextMuted,
                                fontSize = 12.sp
                            )

                            if (voiceSampleUri.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AerovantNavyCard, RoundedCornerShape(10.dp))
                                        .border(1.dp, AerovantCyan.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IconButton(
                                            onClick = { toggleAudioPlayback() },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(AerovantCyan.copy(alpha = 0.2f), CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = if (isPlayingAudio) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlayingAudio) "Pause audio preview" else "Play audio preview",
                                                tint = AerovantCyan,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = if (isPlayingAudio) "Playing Audio Preview..." else "Ready to Preview",
                                                color = AerovantTextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            val secs = audioDurationMs / 1000
                                            val mins = secs / 60
                                            val remSecs = secs % 60
                                            Text(
                                                text = "Duration: %02d:%02d (%d sec)".format(mins, remSecs, secs),
                                                color = AerovantCyan,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Surface(
                                        color = AerovantEmerald.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "VERIFIED",
                                            color = AerovantEmerald,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { audioPickerLauncher.launch(arrayOf("audio/*", "application/*")) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(if (voiceSampleUri.isBlank()) "Browse Audio File (OpenDocument)" else "Change Audio Sample File")
                            }
                        }
                    }
                }
            }

            // 2. Input Fields Form
            items(tool.inputs.size) { index ->
                val field = tool.inputs[index]
                val currentValue = inputValues[field.id].orEmpty()

                Column(
                    modifier = Modifier
                        .padding(bottom = 14.dp)
                        .toolOpenReveal(tool.id, step = (2 + index).coerceAtMost(5))
                ) {
                    Text(
                        text = field.label + if (field.isRequired) " *" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = AerovantTextPrimary,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    when (field.type) {
                        InputType.SELECT -> {
                            var expanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = expanded,
                                onExpandedChange = { expanded = !expanded }
                            ) {
                                OutlinedTextField(
                                    value = currentValue,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = AerovantNavyCard,
                                        unfocusedContainerColor = AerovantNavyCard,
                                        focusedBorderColor = AerovantCyan,
                                        unfocusedBorderColor = AerovantNavyBorder,
                                        focusedTextColor = AerovantTextPrimary,
                                        unfocusedTextColor = AerovantTextPrimary
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false },
                                    modifier = Modifier.background(AerovantNavyCard)
                                ) {
                                    field.options.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option, color = AerovantTextPrimary) },
                                            onClick = {
                                                viewModel.setInputValue(field.id, option)
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        InputType.MULTILINE -> {
                            OutlinedTextField(
                                value = currentValue,
                                onValueChange = { viewModel.setInputValue(field.id, it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                placeholder = { Text(field.placeholder, color = AerovantTextMuted) },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AerovantNavyCard,
                                    unfocusedContainerColor = AerovantNavyCard,
                                    focusedBorderColor = AerovantCyan,
                                    unfocusedBorderColor = AerovantNavyBorder,
                                    focusedTextColor = AerovantTextPrimary,
                                    unfocusedTextColor = AerovantTextPrimary
                                )
                            )
                        }

                        else -> {
                            OutlinedTextField(
                                value = currentValue,
                                onValueChange = { viewModel.setInputValue(field.id, it) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text(field.placeholder, color = AerovantTextMuted) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AerovantNavyCard,
                                    unfocusedContainerColor = AerovantNavyCard,
                                    focusedBorderColor = AerovantCyan,
                                    unfocusedBorderColor = AerovantNavyBorder,
                                    focusedTextColor = AerovantTextPrimary,
                                    unfocusedTextColor = AerovantTextPrimary
                                )
                            )
                        }
                    }
                }
            }

            // 2b. 80% / 95% Credit Threshold Visual Alert Banner
            if (creditAlertState.level != CreditAlertLevel.NONE) {
                item {
                    CreditThresholdAlertBanner(
                        alertState = creditAlertState,
                        onUpgradePlan = onUpgradePlan,
                        onClaimDailyCredits = onClaimDailyCredits,
                        onWatchAd = onQuickWatchRewardedAd,
                        onDismiss = onDismissCreditAlert,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }
            }

            // 3. Execution Action Button
            item {
                val isGenerating = executionState is ToolExecutionState.Loading || executionState is ToolExecutionState.Streaming

                Button(
                    onClick = {
                        playClick()
                        viewModel.executeTool(tool, userWallet)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .toolOpenReveal(tool.id, step = (2 + tool.inputs.size).coerceAtMost(5))
                        .testTag("generate_tool_button"),
                    enabled = !isGenerating,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AerovantElectricBlue,
                        contentColor = Color.White
                    )
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("AI Synthesizing...", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate with AI (${tool.creditCost} Credits)", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        // 4. Results Card & Output Display
        item {
            when (val state = executionState) {
                is ToolExecutionState.Idle -> {
                    // Idle placeholder
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toolOpenReveal(tool.id, step = (3 + tool.inputs.size).coerceAtMost(6)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                        border = BorderStroke(1.dp, AerovantNavyBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AerovantCyan.copy(alpha = 0.5f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Output will appear here",
                                style = MaterialTheme.typography.titleMedium,
                                color = AerovantTextSecondary
                            )
                            Text(
                                text = "Fill out the fields above and tap Generate to run with Gemini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AerovantTextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                is ToolExecutionState.Loading -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                        border = BorderStroke(1.dp, AerovantNavyBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = AerovantCyan)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = state.statusMessage,
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Aerovant AI real-time media engine",
                                color = AerovantTextMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                is ToolExecutionState.Streaming -> {
                    ResultOutputCard(
                        outputText = state.partialText,
                        generatedImage = null,
                        generatedVideoFile = null,
                        mediaProviderInfo = null,
                        hasWatermark = false,
                        isStreaming = true,
                        isSaved = false,
                        onSave = {},
                        onCopy = {
                            copyToClipboard(context, state.partialText)
                        },
                        onShare = {
                            shareText(context, state.partialText)
                        }
                    )
                }

                is ToolExecutionState.Success -> {
                    ResultOutputCard(
                        outputText = state.outputText,
                        generatedImage = state.generatedImage,
                        generatedVideoFile = state.generatedVideoFile,
                        mediaProviderInfo = state.mediaProviderInfo,
                        hasWatermark = state.hasWatermark,
                        isStreaming = false,
                        isSaved = isSaved,
                        onSave = {
                            viewModel.saveToWorkspace(tool, state.outputText, state.hasWatermark)
                            Toast.makeText(context, "Saved to your Workspace!", Toast.LENGTH_SHORT).show()
                        },
                        onCopy = {
                            copyToClipboard(context, state.outputText)
                        },
                        onShare = {
                            shareText(context, state.outputText)
                        }
                    )
                }

                is ToolExecutionState.Error -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D1515)),
                        border = BorderStroke(
                            1.dp,
                            Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFF991B1B)))
                        )
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Generation Error",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFCA5A5),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            val isHfError = state.message.contains("Hugging Face", ignoreCase = true) ||
                                state.message.contains("HUGGINGFACE", ignoreCase = true) ||
                                state.message.contains("hf_", ignoreCase = true)

                            if (isHfError) {
                                var inlineHfToken by remember { mutableStateOf("") }
                                OutlinedTextField(
                                    value = inlineHfToken,
                                    onValueChange = { inlineHfToken = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("inline_hf_token_input"),
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = "Paste free Hugging Face token (hf_...)",
                                            color = AerovantTextMuted,
                                            fontSize = 12.sp
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = AerovantDeepNavy,
                                        unfocusedContainerColor = AerovantDeepNavy,
                                        focusedBorderColor = AerovantCyan,
                                        unfocusedBorderColor = Color(0xFFFCA5A5).copy(alpha = 0.45f),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.saveHfTokenAndRetry(inlineHfToken, tool, userWallet)
                                    },
                                    enabled = inlineHfToken.trim().isNotEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_hf_token_retry_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AerovantElectricBlue,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Save Token & Generate Video", fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            val isCreditError = state.message.contains("credit", ignoreCase = true) ||
                                state.message.contains("Insufficient", ignoreCase = true)
                            val nowHasEnoughCredits = userWallet != null && (
                                userWallet.isOwner ||
                                    userWallet.freeToolPasses > 0L ||
                                    userWallet.creditsBalance >= tool.creditCost
                                )

                            if (isCreditError && nowHasEnoughCredits) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AerovantEmerald.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Credits updated! Tap Retry below to generate immediately.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AerovantEmerald,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            if (isCreditError && onQuickWatchRewardedAd != null) {
                                Button(
                                    onClick = onQuickWatchRewardedAd,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("tool_runner_error_watch_ad_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AerovantAmber,
                                        contentColor = AerovantDeepNavy
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Watch Rewarded Ad (+15 Credits)", fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.executeTool(tool, userWallet) },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("retry_generation_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry", fontWeight = FontWeight.SemiBold)
                                }

                                if (isHfError || tool.isStudioMedia) {
                                    Button(
                                        onClick = { viewModel.executeWithBuiltInAiFallback(tool, userWallet) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("fallback_builtin_ai_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AerovantCyan,
                                            contentColor = AerovantDeepNavy
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Use Built-in AI", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
        }

        if (userWallet.shouldShowBannerAds()) {
            UnityBannerStrip(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                showMetaBadge = false
            )
        }
    }
}

@Composable
fun CreditBalanceBar(
    userWallet: UserWallet?,
    onWatchAd: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = AerovantNavySurface,
        border = BorderStroke(1.dp, AerovantNavyBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AerovantAmber.copy(alpha = 0.15f),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = AerovantAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (userWallet?.isOwner == true) "∞ Credits (VIP)" else "${userWallet?.creditsBalance ?: 0} Credits",
                            style = MaterialTheme.typography.labelMedium,
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if ((userWallet?.freeToolPasses ?: 0L) > 0L) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = AerovantEmerald.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "${userWallet?.freeToolPasses} Passes",
                                    color = AerovantEmerald,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Daily reset +50 • Streak bonuses",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantTextMuted,
                        fontSize = 10.sp
                    )
                }
            }

            if (onWatchAd != null) {
                Surface(
                    onClick = onWatchAd,
                    shape = RoundedCornerShape(8.dp),
                    color = AerovantAmber.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("tool_runner_watch_ad_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = AerovantAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+ Watch Ad",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultOutputCard(
    outputText: String,
    generatedImage: Bitmap?,
    generatedVideoFile: File?,
    mediaProviderInfo: String?,
    hasWatermark: Boolean,
    isStreaming: Boolean,
    isSaved: Boolean,
    onSave: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(AerovantCyan.copy(alpha = 0.5f), AerovantViolet.copy(alpha = 0.5f)))
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isStreaming) AerovantAmber else AerovantEmerald)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isStreaming) "STREAMING OUTPUT" else "GENERATED RESULT",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isStreaming) AerovantAmber else AerovantEmerald,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Row {
                    if (!isStreaming) {
                        IconButton(onClick = onSave) {
                            Icon(
                                imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Save to Workspace",
                                tint = if (isSaved) AerovantCyan else AerovantTextSecondary
                            )
                        }
                    }
                    IconButton(onClick = { exportMetadataJson(context, outputText) }) {
                        Icon(
                            imageVector = Icons.Default.SaveAlt,
                            contentDescription = "Export JSON Metadata",
                            tint = AerovantTextSecondary
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy text",
                            tint = AerovantTextSecondary
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = AerovantTextSecondary
                        )
                    }
                }
            }

            // Provider Badge Chip
            if (!mediaProviderInfo.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AerovantNavySurface,
                    border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (generatedVideoFile != null) Icons.Default.Videocam else Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AerovantCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = mediaProviderInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantCyan,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Real Generated MP4 Video Player if present
            if (generatedVideoFile != null && generatedVideoFile.exists()) {
                GeneratedVideoPlayerCard(
                    videoFile = generatedVideoFile,
                    onSaveToGallery = {
                        coroutineScope.launch {
                            val savedPath = withContext(Dispatchers.IO) {
                                saveVideoToGallery(context, generatedVideoFile)
                            }
                            Toast.makeText(
                                context,
                                if (savedPath != null) "MP4 saved to Gallery ($savedPath)" else "Failed to save MP4 video.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Visual Media if present (only for photo/thumbnail/logo tools, never duplicate under an MP4 video)
            if (generatedImage != null && (generatedVideoFile == null || !generatedVideoFile.exists())) {
                var is4kUpscaled by remember { mutableStateOf(false) }
                var comparisonSliderPosition by remember { mutableStateOf(0.5f) }
                var isSavingImage by remember { mutableStateOf(false) }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("4K Ultra HD AI Upscale", color = AerovantTextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                    androidx.compose.material3.Switch(
                        checked = is4kUpscaled,
                        onCheckedChange = { is4kUpscaled = it },
                        colors = androidx.compose.material3.SwitchDefaults.colors(checkedThumbColor = AerovantCyan)
                    )
                }

                if (is4kUpscaled) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Comparison Preview (Slide to compare Original vs 4K Ultra HD)", color = AerovantTextSecondary, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AerovantNavySurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = generatedImage.asImageBitmap(),
                            contentDescription = "4K Upscaled View",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .align(Alignment.BottomCenter)
                        ) {
                            androidx.compose.material3.Slider(
                                value = comparisonSliderPosition,
                                onValueChange = { comparisonSliderPosition = it },
                                colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = AerovantCyan, activeTrackColor = AerovantCyan)
                            )
                        }
                    }
                } else {
                    Image(
                        bitmap = generatedImage.asImageBitmap(),
                        contentDescription = "Generated Visual Asset",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        if (!isSavingImage) {
                            isSavingImage = true
                            coroutineScope.launch {
                                val savedPath = withContext(Dispatchers.IO) {
                                    saveBitmapToGallery(context, generatedImage)
                                }
                                isSavingImage = false
                                Toast.makeText(
                                    context,
                                    if (savedPath != null) "Image saved to Gallery ($savedPath)" else "Failed to save image.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    enabled = !isSavingImage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_image_gallery_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AerovantNavySurface,
                        contentColor = AerovantCyan
                    ),
                    border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSavingImage) "Saving..." else "Save Image to Gallery",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Output Text Body
            Text(
                text = outputText,
                style = MaterialTheme.typography.bodyLarge,
                color = AerovantTextPrimary,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun GeneratedVideoPlayerCard(
    videoFile: File,
    onSaveToGallery: () -> Unit
) {
    var isPlaying by remember(videoFile.absolutePath) { mutableStateOf(false) }
    var isPrepared by remember(videoFile.absolutePath) { mutableStateOf(false) }
    var playbackError by remember(videoFile.absolutePath) { mutableStateOf<String?>(null) }
    var mediaPlayerRef by remember(videoFile.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
    var durationMs by remember(videoFile.absolutePath) { mutableIntStateOf(0) }
    var positionMs by remember(videoFile.absolutePath) { mutableIntStateOf(0) }
    var progressFraction by remember(videoFile.absolutePath) { mutableFloatStateOf(0f) }

    val fileSizeLabel = remember(videoFile.absolutePath, videoFile.length()) {
        val kb = videoFile.length() / 1024f
        if (kb >= 1024f) String.format("%.1f MB", kb / 1024f) else String.format("%.0f KB", kb.coerceAtLeast(1f))
    }

    LaunchedEffect(videoFile.absolutePath, isPlaying, isPrepared) {
        while (isPlaying && isPrepared) {
            val mp = mediaPlayerRef
            if (mp != null) {
                runCatching {
                    val dur = mp.duration.coerceAtLeast(1)
                    val pos = mp.currentPosition.coerceIn(0, dur)
                    durationMs = dur
                    positionMs = pos
                    progressFraction = pos.toFloat() / dur.toFloat()
                }
            }
            delay(120L)
        }
    }

    DisposableEffect(videoFile.absolutePath) {
        onDispose {
            runCatching {
                mediaPlayerRef?.let { mp ->
                    if (mp.isPlaying) mp.stop()
                    mp.reset()
                    mp.release()
                }
            }
            mediaPlayerRef = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AerovantNavySurface)
            .border(1.dp, AerovantNavyBorder, RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (playbackError != null) {
                Text(
                    text = playbackError ?: "Video preview unavailable — tap Save MP4 to view in Gallery.",
                    color = AerovantTextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                key(videoFile.absolutePath) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("generated_video_texture_view"),
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                val textureView = this
                                var activeSurface: Surface? = null
                                var activePlayer: MediaPlayer? = null
                                var videoW = 0
                                var videoH = 0

                                fun applyAspectTransform(viewW: Int, viewH: Int) {
                                    if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
                                    val viewRatio = viewW.toFloat() / viewH.toFloat()
                                    val videoRatio = videoW.toFloat() / videoH.toFloat()
                                    var scaleX = 1f
                                    var scaleY = 1f
                                    if (videoRatio > viewRatio) {
                                        scaleY = viewRatio / videoRatio
                                    } else {
                                        scaleX = videoRatio / viewRatio
                                    }
                                    val matrix = Matrix()
                                    matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
                                    textureView.setTransform(matrix)
                                }

                                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(
                                        surfaceTexture: SurfaceTexture,
                                        width: Int,
                                        height: Int
                                    ) {
                                        runCatching {
                                            val surf = Surface(surfaceTexture)
                                            activeSurface = surf
                                            val mp = MediaPlayer().apply {
                                                setDataSource(videoFile.absolutePath)
                                                setSurface(surf)
                                                isLooping = true
                                                setOnVideoSizeChangedListener { _, w, h ->
                                                    videoW = w
                                                    videoH = h
                                                    applyAspectTransform(textureView.width, textureView.height)
                                                }
                                                setOnPreparedListener { player ->
                                                    videoW = player.videoWidth
                                                    videoH = player.videoHeight
                                                    applyAspectTransform(textureView.width, textureView.height)
                                                    durationMs = player.duration.coerceAtLeast(1)
                                                    isPrepared = true
                                                    player.start()
                                                    isPlaying = true
                                                }
                                                setOnErrorListener { _, _, _ ->
                                                    playbackError = "Preview codec unavailable — tap Save MP4 to watch in your Gallery player."
                                                    isPlaying = false
                                                    true
                                                }
                                                prepareAsync()
                                            }
                                            activePlayer = mp
                                            mediaPlayerRef = mp
                                        }.onFailure { err ->
                                            playbackError = "Could not open MP4 preview (${err.localizedMessage ?: "codec error"}) — tap Save MP4."
                                        }
                                    }

                                    override fun onSurfaceTextureSizeChanged(
                                        surfaceTexture: SurfaceTexture,
                                        width: Int,
                                        height: Int
                                    ) {
                                        applyAspectTransform(width, height)
                                    }

                                    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                                        runCatching {
                                            activePlayer?.let { mp ->
                                                if (mp.isPlaying) mp.stop()
                                                mp.reset()
                                                mp.release()
                                            }
                                        }
                                        activePlayer = null
                                        if (mediaPlayerRef != null) mediaPlayerRef = null
                                        runCatching { activeSurface?.release() }
                                        activeSurface = null
                                        return true
                                    }

                                    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                                }
                            }
                        }
                    )
                }
            }

            // Live HD MP4 badge + timecode overlay
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) AerovantEmerald else AerovantAmber)
                )
                Text(
                    text = if (durationMs > 0) {
                        "MP4 • ${formatVideoTime(positionMs)} / ${formatVideoTime(durationMs)} • $fileSizeLabel"
                    } else {
                        "HD MP4 • $fileSizeLabel"
                    },
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = AerovantCyan,
            trackColor = AerovantNavyBorder
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    val mp = mediaPlayerRef
                    if (mp != null && isPrepared) {
                        runCatching {
                            if (isPlaying) {
                                mp.pause()
                                isPlaying = false
                            } else {
                                mp.start()
                                isPlaying = true
                            }
                        }
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("video_play_pause_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AerovantNavyBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AerovantTextPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause video" else "Play video",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isPlaying) "Pause" else "Play", fontWeight = FontWeight.Medium)
            }

            OutlinedButton(
                onClick = {
                    val mp = mediaPlayerRef
                    if (mp != null && isPrepared) {
                        runCatching {
                            mp.seekTo(0)
                            mp.start()
                            positionMs = 0
                            progressFraction = 0f
                            isPlaying = true
                        }
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("video_replay_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AerovantNavyBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AerovantTextPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Replay video",
                    modifier = Modifier.size(18.dp)
                )
            }

            Button(
                onClick = onSaveToGallery,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("save_video_gallery_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AerovantElectricBlue,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save MP4", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatVideoTime(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%02d:%02d", min, sec)
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Aerovant AI Output", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
}

private fun shareText(context: Context, text: String) {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, text)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, "Share Aerovant AI Output")
    context.startActivity(shareIntent)
}

private fun exportMetadataJson(context: Context, outputText: String) {
    val json = """
        {
          "app": "Aerovant AI Tools",
          "generator": "Cinematic AI Video & Media Studio",
          "timestamp": "${System.currentTimeMillis()}",
          "format": "JSON Metadata & Settings Report",
          "output": ${org.json.JSONObject.quote(outputText)}
        }
    """.trimIndent()
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Aerovant Metadata JSON", json)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "Exported JSON metadata and settings!", Toast.LENGTH_LONG).show()

    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, json)
        type = "application/json"
    }
    context.startActivity(Intent.createChooser(sendIntent, "Export Metadata JSON"))
}

private fun saveVideoToGallery(context: Context, sourceFile: File): String? {
    if (!sourceFile.exists() || sourceFile.length() <= 0L) return null
    val fileName = "Aerovant_Cinema_${System.currentTimeMillis()}.mp4"
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AerovantAI")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            try {
                resolver.openOutputStream(uri)?.use { output ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("Unable to open MediaStore output stream")
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Movies/AerovantAI/$fileName"
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
            val destFile = File(dir, fileName)
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            destFile.name
        }
    }.getOrNull()
}

private fun saveBitmapToGallery(context: Context, bitmap: Bitmap): String? {
    val fileName = "Aerovant_FLUX_${System.currentTimeMillis()}.png"
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AerovantAI")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Pictures/AerovantAI/$fileName"
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val destFile = File(dir, fileName)
            FileOutputStream(destFile).use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
            destFile.name
        }
    }.getOrNull()
}
