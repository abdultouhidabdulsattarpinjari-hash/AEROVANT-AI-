package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FreeModelApiRepository
import com.example.data.StudentToolRegistry
import com.example.model.AvailableAiModels
import com.example.model.InputType
import com.example.model.StudentToolDefinition
import com.example.model.StudentToolStatus
import com.example.model.SubscriptionTier
import com.example.model.UserWallet
import com.example.model.shouldShowBannerAds
import com.example.ui.components.ToolOpenLaunchAura
import com.example.ui.components.ToolSharedElementKey
import com.example.ui.components.ToolSharedElementPart
import com.example.ui.components.rememberButtonClickTrigger
import com.example.ui.components.rememberStudyExportController
import com.example.ui.components.sharedToolBounds
import com.example.ui.components.sharedToolTitle
import com.example.ui.components.toolOpenReveal
import com.example.ui.components.UnityBannerStrip
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantViolet
import com.example.ui.viewmodel.StudentRunState
import com.example.ui.viewmodel.StudentZoneViewModel
import com.example.util.StudyExportFormat
import com.example.util.StudyExportPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StudentToolRunnerScreen(
    tool: StudentToolDefinition,
    userWallet: UserWallet?,
    viewModel: StudentZoneViewModel,
    onBack: () -> Unit,
    onUpgradePlan: () -> Unit,
    onWatchAd: (() -> Unit)? = null,
    onQuickWatchRewardedAd: (() -> Unit)? = onWatchAd
) {
    BackHandler {
        viewModel.clearRunState()
        onBack()
    }

    DisposableEffect(tool.id) {
        viewModel.clearRunState()
        onDispose { }
    }

    val context = LocalContext.current
    val playClick = rememberButtonClickTrigger()
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val exportController = rememberStudyExportController()

    val runState by viewModel.runState.collectAsState()
    val preferences by viewModel.preferences.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()
    val costOverrides by viewModel.adminCostOverrides.collectAsState()

    val isFavorite = tool.id in preferences.favoriteToolIds
    val estimatedCredits = costOverrides[tool.id] ?: tool.defaultCreditCost
    val tier = SubscriptionTier.fromId(userWallet?.planId ?: SubscriptionTier.FREE.id)
    val accent = studentCategoryAccent(tool.category)

    val inputValues = remember(tool.id) {
        mutableStateMapOf<String, String>().apply {
            tool.inputs.forEach { field ->
                put(field.id, field.defaultValue)
            }
        }
    }

    var selectedLanguage by remember(tool.id) { mutableStateOf(StudentToolRegistry.outputLanguages.first()) }
    var attachedBitmap by remember(tool.id) { mutableStateOf<Bitmap?>(null) }
    val modelChoices = remember(context) {
        val dynamicFree = FreeModelApiRepository.getCachedDynamicModels(context)
        AvailableAiModels.allModelsWithFreeGateway(dynamicFree)
    }
    var selectedModelId by remember(tool.id) { mutableStateOf("gemini-4-hydrogen") }

    // Zero-permission Android Photo Picker (Play Policy Compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    decodeScaledBitmap(context, uri, maxDim = 1280)
                }
                if (decoded != null) {
                    attachedBitmap = decoded
                } else {
                    Toast.makeText(context, "Could not read selected image.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusBanner()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        // Pinned Top Bar with Luminous Launch Aura (Never scrolls off screen)
        val sharedId = "student_${tool.id}"
        Surface(
            color = colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .sharedToolBounds(ToolSharedElementKey(sharedId, ToolSharedElementPart.CONTAINER))
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ToolOpenLaunchAura(
                    toolKey = sharedId,
                    accentColor = accent,
                    secondaryColor = AerovantCyan,
                    modifier = Modifier.matchParentSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            playClick()
                            viewModel.clearRunState()
                            onBack()
                        },
                        modifier = Modifier.testTag("student_runner_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Student Zone",
                            tint = colorScheme.onSurface
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tool.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.sharedToolTitle(
                                ToolSharedElementKey(sharedId, ToolSharedElementPart.TITLE)
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tool.category.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontSize = 11.sp
                            )
                            Text("•", color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
                            Text(
                                text = tool.status.displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (tool.status == StudentToolStatus.WORKING) AerovantEmerald else AerovantAmber,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            playClick()
                            viewModel.toggleFavoriteTool(tool.id)
                        },
                        modifier = Modifier.testTag("student_runner_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Save to favorites",
                            tint = if (isFavorite) Color(0xFFEC4899) else colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = AerovantAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "$estimatedCredits cr",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.toolOpenReveal(sharedId, step = 0)) {
            CreditBalanceBar(
                userWallet = userWallet,
                onWatchAd = onWatchAd
            )
        }

        // Scrollable Tool Workspace
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Description & Student-Friendly Guardrail Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toolOpenReveal(sharedId, step = 1),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = tool.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = AerovantCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Step-by-step learning mode • Honest uncertainty • No invented citations",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // 2. Output Language Selector
            item {
                Column(modifier = Modifier.toolOpenReveal(sharedId, step = 2)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = AerovantViolet,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Output Language",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudentToolRegistry.outputLanguages) { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang,
                                onClick = {
                                    playClick()
                                    selectedLanguage = lang
                                },
                                label = { Text(lang, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AerovantViolet,
                                    selectedLabelColor = Color.White,
                                    containerColor = colorScheme.surface,
                                    labelColor = colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2b. AI Model Engine Selector (Gemini + FreeModel.in Free APIs)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AerovantCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI Model Engine (Gemini & FreeModel APIs)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(modelChoices, key = { it.id }) { model ->
                            val isSelected = selectedModelId == model.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    playClick()
                                    selectedModelId = model.id
                                },
                                modifier = Modifier.testTag("student_model_${model.id}"),
                                label = {
                                    Text(
                                        text = if (model.isFreeModelGateway) "${model.displayName} (Free API)" else model.displayName,
                                        fontSize = 12.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (model.isFreeModelGateway) AerovantEmerald else AerovantElectricBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = colorScheme.surface,
                                    labelColor = colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            // 3. Dedicated Dynamic Input Fields
            items(tool.inputs, key = { it.id }) { field ->
                val value = inputValues[field.id].orEmpty()
                Column(modifier = Modifier.toolOpenReveal(sharedId, step = 3)) {
                    Text(
                        text = if (field.isRequired) "${field.label} *" else field.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    when (field.type) {
                        InputType.SELECT -> {
                            var expanded by remember { mutableStateOf(false) }
                            Box {
                                OutlinedTextField(
                                    value = value.ifBlank { field.options.firstOrNull().orEmpty() },
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expanded = true },
                                    enabled = false,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        disabledContainerColor = colorScheme.surface,
                                        disabledBorderColor = colorScheme.outline,
                                        disabledTextColor = colorScheme.onSurface
                                    )
                                )
                                DropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false }
                                ) {
                                    field.options.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                inputValues[field.id] = option
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        InputType.MULTILINE -> {
                            OutlinedTextField(
                                value = value,
                                onValueChange = { inputValues[field.id] = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .testTag("student_input_${field.id}"),
                                placeholder = {
                                    Text(field.placeholder, color = colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colorScheme.surface,
                                    unfocusedContainerColor = colorScheme.surface,
                                    focusedBorderColor = AerovantCyan,
                                    unfocusedBorderColor = colorScheme.outline,
                                    focusedTextColor = colorScheme.onSurface,
                                    unfocusedTextColor = colorScheme.onSurface
                                )
                            )
                        }

                        InputType.NUMBER -> {
                            OutlinedTextField(
                                value = value,
                                onValueChange = { inputValues[field.id] = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_input_${field.id}"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                placeholder = {
                                    Text(field.placeholder, color = colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colorScheme.surface,
                                    unfocusedContainerColor = colorScheme.surface,
                                    focusedBorderColor = AerovantCyan,
                                    unfocusedBorderColor = colorScheme.outline,
                                    focusedTextColor = colorScheme.onSurface,
                                    unfocusedTextColor = colorScheme.onSurface
                                )
                            )
                        }

                        InputType.TEXT -> {
                            OutlinedTextField(
                                value = value,
                                onValueChange = { inputValues[field.id] = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("student_input_${field.id}"),
                                singleLine = true,
                                placeholder = {
                                    Text(field.placeholder, color = colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colorScheme.surface,
                                    unfocusedContainerColor = colorScheme.surface,
                                    focusedBorderColor = AerovantCyan,
                                    unfocusedBorderColor = colorScheme.outline,
                                    focusedTextColor = colorScheme.onSurface,
                                    unfocusedTextColor = colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }

            // 4. Optional Photo / Handwritten Notes Upload (Android Photo Picker — Zero Permissions)
            if (tool.supportsImageInput) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        tint = AerovantCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Attach Photo of Notes / Question (Optional)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Analyzed securely via Gemini Vision",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("student_attach_photo_button"),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(if (attachedBitmap == null) "Pick Photo" else "Change", fontSize = 12.sp)
                                }
                            }

                            attachedBitmap?.let { bmp ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Attached study photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    IconButton(
                                        onClick = { attachedBitmap = null },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.Black.copy(alpha = 0.65f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove attached photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Pre-Execution Credit Estimate & Generate Button
            item {
                val isRunning = runState is StudentRunState.Streaming
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Estimated cost: $estimatedCredits credits (charged only on success)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (userWallet?.isOwner == true) "Balance: ∞" else "Balance: ${userWallet?.creditsBalance ?: 0}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantAmber,
                                fontWeight = FontWeight.Bold
                            )
                            if (onWatchAd != null) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "+ Watch Ad",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AerovantCyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable { onWatchAd() }
                                        .padding(2.dp)
                                        .testTag("student_runner_balance_watch_ad")
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            playClick()
                            viewModel.executeStudentTool(
                                tool = tool,
                                inputValues = inputValues.toMap(),
                                selectedLanguage = selectedLanguage,
                                attachedImage = attachedBitmap,
                                userWallet = userWallet,
                                selectedModelId = selectedModelId
                            )
                        },
                        enabled = !isRunning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("student_generate_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AerovantElectricBlue,
                            contentColor = Color.White
                        )
                    ) {
                        if (isRunning) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Analyzing & Generating...", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Generate / Analyze ($estimatedCredits Credits)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }

            // 6. Live Streaming / Result / Error Panel
            when (val state = runState) {
                is StudentRunState.Idle -> Unit

                is StudentRunState.Streaming -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                Brush.horizontalGradient(listOf(AerovantCyan, AerovantViolet))
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        color = AerovantCyan,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Streaming live from ${tool.providerRoute}...",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AerovantCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = state.partialText.ifBlank { "Thinking through step-by-step explanation..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                is StudentRunState.Success -> {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_result_card"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "STUDY RESULT (${state.language})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AerovantEmerald,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = "${state.creditsCharged} credits used",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = state.output,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                // Action Row: Copy, Save, Share, Export PDF, Export .md
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        OutlinedButton(
                                            onClick = { copyTextToClipboard(context, tool.name, state.output) },
                                            modifier = Modifier.testTag("student_copy_button")
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Copy")
                                        }
                                    }
                                    item {
                                        Button(
                                            onClick = { viewModel.saveCurrentResultToWorkspace(userWallet) },
                                            enabled = !state.isSavedToWorkspace,
                                            modifier = Modifier.testTag("student_save_button"),
                                            colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald)
                                        ) {
                                            Icon(
                                                imageVector = if (state.isSavedToWorkspace) Icons.Default.BookmarkAdded else Icons.Default.BookmarkBorder,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                if (state.isSavedToWorkspace) "Saved" else "Save Note",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    item {
                                        OutlinedButton(
                                            onClick = {
                                                exportController.requestExport(
                                                    payload = StudyExportPayload(
                                                        toolId = tool.id,
                                                        title = tool.name,
                                                        category = tool.category.displayName,
                                                        language = state.language,
                                                        content = state.output,
                                                        userWallet = userWallet
                                                    ),
                                                    initialFormat = StudyExportFormat.PDF
                                                )
                                            },
                                            modifier = Modifier.testTag("student_export_pdf_button")
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Export PDF")
                                        }
                                    }
                                    item {
                                        OutlinedButton(
                                            onClick = {
                                                exportController.requestExport(
                                                    payload = StudyExportPayload(
                                                        toolId = tool.id,
                                                        title = tool.name,
                                                        category = tool.category.displayName,
                                                        language = state.language,
                                                        content = state.output,
                                                        userWallet = userWallet
                                                    ),
                                                    initialFormat = StudyExportFormat.MARKDOWN
                                                )
                                            },
                                            modifier = Modifier.testTag("student_export_md_button")
                                        ) {
                                            Icon(Icons.Default.Description, contentDescription = null, tint = AerovantViolet, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Export .md")
                                        }
                                    }
                                    item {
                                        OutlinedButton(
                                            onClick = {
                                                val formatted = viewModel.formatExportDocument(
                                                    toolName = tool.name,
                                                    category = tool.category.displayName,
                                                    language = state.language,
                                                    content = state.output,
                                                    userWallet = userWallet,
                                                    asMarkdown = false
                                                )
                                                shareText(context, tool.name, formatted)
                                            },
                                            modifier = Modifier.testTag("student_share_button")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share Text")
                                        }
                                    }
                                }

                                if (tier.hasWatermark && userWallet?.isOwner != true) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Free Plan exports include an Aerovant Student Zone footer. Upgrade to Pro for clean watermark-free study exports.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                is StudentRunState.Error -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D).copy(alpha = 0.2f)),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Generation Notice (${state.creditsCharged} Credits Charged)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFFEF4444),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.executeStudentTool(
                                                tool = tool,
                                                inputValues = inputValues.toMap(),
                                                selectedLanguage = selectedLanguage,
                                                attachedImage = attachedBitmap,
                                                userWallet = userWallet,
                                                selectedModelId = selectedModelId
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Retry")
                                    }
                                    if (state.message.contains("credits", ignoreCase = true) ||
                                        state.message.contains("Pro", ignoreCase = true)
                                    ) {
                                        if (onQuickWatchRewardedAd != null) {
                                            Button(
                                                onClick = onQuickWatchRewardedAd,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = AerovantAmber,
                                                    contentColor = Color(0xFF0F172A)
                                                ),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("student_error_watch_ad_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Bolt,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Watch Ad (+15 Cr)", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Button(
                                            onClick = onUpgradePlan,
                                            colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                                        ) {
                                            Text("View Plans", color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }

        if (userWallet.shouldShowBannerAds()) {
            UnityBannerStrip(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                showMetaBadge = false
            )
        }
    }
}

private fun decodeScaledBitmap(context: android.content.Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        var sampleSize = 1
        val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        while (maxSide / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}
