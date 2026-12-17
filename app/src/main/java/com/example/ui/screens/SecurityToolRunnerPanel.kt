package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SecurityExecutionMode
import com.example.model.SecurityToolDefinition
import com.example.model.UserWallet
import com.example.ui.components.StudyExportController
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet
import com.example.ui.viewmodel.SecurityRunState
import com.example.ui.viewmodel.SecuritySuiteViewModel
import com.example.util.StudyExportFormat
import com.example.util.StudyExportPayload
import kotlinx.coroutines.launch

@Composable
fun SecurityToolRunnerPanel(
    tool: SecurityToolDefinition,
    userWallet: UserWallet?,
    runState: SecurityRunState,
    viewModel: SecuritySuiteViewModel,
    exportController: StudyExportController,
    disabledToolIds: Set<String>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val isLocalOnly = tool.executionMode == SecurityExecutionMode.LOCAL_DETERMINISTIC

    val inputState = remember(tool.id) {
        mutableStateMapOf<String, String>().apply {
            tool.inputs.forEach { field ->
                this[field.id] = field.options.firstOrNull().orEmpty()
            }
        }
    }
    var consentGiven by remember(tool.id) { mutableStateOf(isLocalOnly) }
    var maskSecretInput by remember(tool.id) {
        mutableStateOf(tool.id == "sec_password_strength")
    }
    var fileHashStatus by remember(tool.id) { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            fileHashStatus = "Computing SHA-256 on device..."
            scope.launch {
                viewModel.computeFileSha256(uri)
                    .onSuccess { sha256 ->
                        fileHashStatus = "SHA-256 computed locally ($sha256)"
                        if (tool.id == "sec_checksum_verifier") {
                            inputState["actual_hash"] = sha256
                        } else if (tool.id == "sec_hash_generator") {
                            inputState["input_text"] = "File SHA-256: $sha256"
                        } else {
                            val firstTextField = tool.inputs.firstOrNull { it.options.isEmpty() }?.id
                            if (firstTextField != null) {
                                inputState[firstTextField] = sha256
                            }
                        }
                    }
                    .onFailure { err ->
                        fileHashStatus = "File read failed: ${err.message ?: "Unknown error"}"
                    }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Surface(color = colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("security_runner_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Security tools",
                        tint = colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${tool.category.displayName} • ${tool.executionMode.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLocalOnly) AerovantEmerald else AerovantCyan
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isLocalOnly) AerovantEmerald.copy(alpha = 0.16f) else AerovantAmber.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isLocalOnly) Icons.Default.Shield else Icons.Default.Bolt,
                            contentDescription = "Tool credit cost",
                            tint = if (isLocalOnly) AerovantEmerald else AerovantAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isLocalOnly) "0 Cr (Offline)" else "${tool.defaultCreditCost} Cr",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLocalOnly) AerovantEmerald else AerovantAmber
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tool.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            lineHeight = 19.sp
                        )
                        Text(
                            text = if (isLocalOnly) {
                                "Privacy Guarantee: Runs 100% locally on your device. No raw passwords or file contents leave your phone."
                            } else {
                                "Defensive Security Policy: Designed solely for lawful protection, verification, and remediation. Common secret patterns are automatically redacted."
                            },
                            fontSize = 11.sp,
                            color = if (isLocalOnly) AerovantEmerald else AerovantCyan,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (tool.supportsFileHashCheck) {
                item {
                    OutlinedButton(
                        onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("security_pick_file_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Select file for SHA-256 hash",
                            tint = AerovantCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Pick File to Compute Local SHA-256",
                            color = AerovantCyan,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    fileHashStatus?.let { status ->
                        Text(
                            text = status,
                            fontSize = 11.sp,
                            color = AerovantEmerald,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            items(tool.inputs, key = { it.id }) { field ->
                val value = inputState[field.id].orEmpty()
                if (field.options.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(field.options) { option ->
                                FilterChip(
                                    selected = value == option,
                                    onClick = { inputState[field.id] = option },
                                    label = { Text(option, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AerovantElectricBlue,
                                        selectedLabelColor = Color.White,
                                        containerColor = colorScheme.surfaceVariant,
                                        labelColor = colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                } else {
                    val isMaskedField = tool.id == "sec_password_strength" && maskSecretInput
                    OutlinedTextField(
                        value = value,
                        onValueChange = { inputState[field.id] = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_input_${field.id}"),
                        label = {
                            Text(
                                text = if (field.isRequired) "${field.label} *" else field.label,
                                fontSize = 12.sp
                            )
                        },
                        placeholder = {
                            Text(
                                text = field.placeholder,
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        },
                        minLines = if (field.type == com.example.model.InputType.MULTILINE) 3 else 1,
                        maxLines = if (field.type == com.example.model.InputType.MULTILINE) 6 else 1,
                        visualTransformation = if (isMaskedField) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        trailingIcon = if (tool.id == "sec_password_strength") {
                            {
                                IconButton(
                                    onClick = { maskSecretInput = !maskSecretInput },
                                    modifier = Modifier.testTag("security_toggle_mask_button")
                                ) {
                                    Icon(
                                        imageVector = if (maskSecretInput) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (maskSecretInput) "Show password" else "Hide password",
                                        tint = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else null,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AerovantCyan,
                            unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.55f),
                            focusedContainerColor = colorScheme.surface,
                            unfocusedContainerColor = colorScheme.surface
                        )
                    )
                }
            }

            if (!isLocalOnly) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AerovantAmber.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { consentGiven = !consentGiven }
                            .testTag("security_consent_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = consentGiven,
                                onCheckedChange = { consentGiven = it },
                                colors = CheckboxDefaults.colors(checkedColor = AerovantCyan)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "I confirm private OTPs, PINs, passwords, and confidential keys are removed before Cloud AI analysis.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurface,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }

            item {
                val isRunning = runState is SecurityRunState.Streaming
                Button(
                    onClick = {
                        viewModel.executeSecurityTool(
                            tool = tool,
                            inputValues = inputState.toMap(),
                            userWallet = userWallet,
                            consentGivenForCloudAi = consentGiven,
                            disabledToolIds = disabledToolIds
                        )
                    },
                    enabled = !isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("security_execute_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLocalOnly) AerovantEmerald else AerovantElectricBlue,
                        contentColor = Color.White
                    )
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Analyzing...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isLocalOnly) "Run On-Device Tool (0 Cr)" else "Run Defensive Security AI (${tool.defaultCreditCost} Cr)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            when (runState) {
                is SecurityRunState.Error -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = AerovantRose.copy(alpha = 0.12f)),
                            border = BorderStroke(1.dp, AerovantRose.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("security_error_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Error",
                                    tint = AerovantRose,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = runState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurface,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }

                is SecurityRunState.Streaming, is SecurityRunState.Success -> {
                    val outputText = when (runState) {
                        is SecurityRunState.Streaming -> runState.partialText.ifBlank { "Generating defensive analysis..." }
                        is SecurityRunState.Success -> runState.output
                        else -> ""
                    }
                    val isDone = runState is SecurityRunState.Success
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("security_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.Security,
                                            contentDescription = "Result status",
                                            tint = if (isDone) AerovantEmerald else AerovantCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isDone) "Security Output Ready" else "Streaming Analysis...",
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onSurface,
                                            fontSize = 14.sp
                                        )
                                    }
                                    if (runState is SecurityRunState.Success) {
                                        Text(
                                            text = if (runState.isOnDeviceOnly) "On-Device" else "${runState.creditsCharged} Cr used",
                                            fontSize = 11.sp,
                                            color = AerovantEmerald,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Text(
                                    text = outputText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurface,
                                    lineHeight = 20.sp
                                )

                                if (isDone) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText(tool.name, outputText))
                                                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("security_copy_button")
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Copy", fontSize = 12.sp)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                exportController.requestExport(
                                                    payload = StudyExportPayload(
                                                        toolId = tool.id,
                                                        title = tool.name,
                                                        category = tool.category.displayName,
                                                        language = "English",
                                                        content = outputText,
                                                        userWallet = userWallet
                                                    ),
                                                    initialFormat = StudyExportFormat.PDF
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("security_export_pdf_button")
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("PDF", fontSize = 12.sp)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "${tool.name} — Aerovant Security AI")
                                                    putExtra(Intent.EXTRA_TEXT, outputText)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share Security Report"))
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("security_share_button")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share", fontSize = 12.sp)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            exportController.requestExport(
                                                payload = StudyExportPayload(
                                                    toolId = tool.id,
                                                    title = tool.name,
                                                    category = tool.category.displayName,
                                                    language = "English",
                                                    content = outputText,
                                                    userWallet = userWallet
                                                ),
                                                initialFormat = StudyExportFormat.MARKDOWN
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Export Markdown Report (.md)", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                SecurityRunState.Idle -> Unit
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
