package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Phishing
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SecurityToolRegistry
import com.example.model.SecurityCategory
import com.example.model.SecurityExecutionMode
import com.example.model.SecurityHistoryEntry
import com.example.model.SecurityToolDefinition
import com.example.model.UserWallet
import com.example.ui.components.rememberStudyExportController
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet
import com.example.ui.viewmodel.SecuritySuiteViewModel
import java.text.SimpleDateFormat
import java.util.Locale

private enum class SecuritySuiteTab(val label: String) {
    TOOLS("100 Tools"),
    CHECKLIST("Readiness"),
    HISTORY("History")
}

private fun securityCategoryIcon(category: SecurityCategory): ImageVector = when (category) {
    SecurityCategory.PASSWORD_SECURITY -> Icons.Default.Lock
    SecurityCategory.PHISHING_PROTECTION -> Icons.Default.Phishing
    SecurityCategory.DEVICE_SECURITY -> Icons.Default.Devices
    SecurityCategory.NETWORK_SECURITY -> Icons.Default.NetworkCheck
    SecurityCategory.PRIVACY_PROTECTION -> Icons.Default.PrivacyTip
    SecurityCategory.FILE_SECURITY -> Icons.Default.FolderSpecial
    SecurityCategory.ACCOUNT_PROTECTION -> Icons.Default.AdminPanelSettings
    SecurityCategory.WEBSITE_SECURITY -> Icons.Default.Language
    SecurityCategory.AI_SECURITY_ASSISTANT -> Icons.Default.Security
    SecurityCategory.CYBER_SAFETY_RECOVERY -> Icons.Default.BugReport
}

private fun securityCategoryAccent(category: SecurityCategory): Color = when (category) {
    SecurityCategory.PASSWORD_SECURITY -> AerovantCyan
    SecurityCategory.PHISHING_PROTECTION -> AerovantAmber
    SecurityCategory.DEVICE_SECURITY -> AerovantEmerald
    SecurityCategory.NETWORK_SECURITY -> AerovantElectricBlue
    SecurityCategory.PRIVACY_PROTECTION -> AerovantViolet
    SecurityCategory.FILE_SECURITY -> AerovantCyan
    SecurityCategory.ACCOUNT_PROTECTION -> AerovantEmerald
    SecurityCategory.WEBSITE_SECURITY -> AerovantElectricBlue
    SecurityCategory.AI_SECURITY_ASSISTANT -> AerovantViolet
    SecurityCategory.CYBER_SAFETY_RECOVERY -> AerovantRose
}

@Composable
fun SecuritySuiteScreen(
    userWallet: UserWallet?,
    viewModel: SecuritySuiteViewModel,
    disabledToolIds: Set<String> = emptySet(),
    onOpenCollegeRights: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val exportController = rememberStudyExportController()

    val history by viewModel.history.collectAsState()
    val runState by viewModel.runState.collectAsState()
    val checklist by viewModel.checklist.collectAsState()

    var activeTool by remember { mutableStateOf<SecurityToolDefinition?>(null) }
    var activeTab by remember { mutableStateOf(SecuritySuiteTab.TOOLS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<SecurityCategory?>(null) }

    val selectedTool = activeTool
    if (selectedTool != null) {
        SecurityToolRunnerPanel(
            tool = selectedTool,
            userWallet = userWallet,
            runState = runState,
            viewModel = viewModel,
            exportController = exportController,
            disabledToolIds = disabledToolIds,
            onBack = {
                viewModel.clearRunState()
                activeTool = null
            }
        )
        return
    }

    BackHandler { onBack() }

    val availableTools = remember(disabledToolIds) {
        SecurityToolRegistry.allTools.filter { it.id !in disabledToolIds }
    }
    val filteredTools = remember(searchQuery, selectedCategory, availableTools) {
        val base = if (searchQuery.isNotBlank()) {
            SecurityToolRegistry.searchTools(searchQuery).filter { it.id !in disabledToolIds }
        } else {
            availableTools
        }
        if (selectedCategory != null) base.filter { it.category == selectedCategory } else base
    }
    val readinessScore = remember(checklist) { viewModel.securityReadinessScore() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Surface(color = colorScheme.surface, tonalElevation = 4.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("security_suite_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colorScheme.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.linearGradient(listOf(AerovantEmerald, AerovantCyan))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Security AI Suite",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Security AI Suite",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "${availableTools.size} Defensive Tools • 10 Categories",
                                fontSize = 11.sp,
                                color = AerovantEmerald,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AerovantEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Score $readinessScore%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AerovantEmerald,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SecuritySuiteTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) AerovantElectricBlue else colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("security_tab_${tab.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = tab.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            SecuritySuiteTab.TOOLS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("security_search_input"),
                            placeholder = { Text("Search 100 security tools (phishing, SHA-256, 2FA, CSP...)", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AerovantCyan) },
                            trailingIcon = if (searchQuery.isNotBlank()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AerovantCyan,
                                unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.55f),
                                focusedContainerColor = colorScheme.surface,
                                unfocusedContainerColor = colorScheme.surface
                            )
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text("All (${availableTools.size})", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AerovantElectricBlue,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                            items(SecurityCategory.entries) { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = {
                                        selectedCategory = if (selectedCategory == category) null else category
                                    },
                                    label = { Text(category.shortLabel, fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = securityCategoryIcon(category),
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = securityCategoryAccent(category),
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            onClick = onOpenCollegeRights,
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = AerovantViolet.copy(alpha = 0.12f)),
                            border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("security_open_college_rights_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Gavel,
                                    contentDescription = "College Student Rights & Safety AI",
                                    tint = AerovantViolet,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "College Student Rights & Safety AI (20 Tools)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Cyber & campus safety, FIR/UGC guidance, verified helplines 112 & 1930.",
                                        fontSize = 11.sp,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("Open →", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AerovantCyan)
                            }
                        }
                    }

                    items(filteredTools, key = { it.id }) { tool ->
                        val accent = securityCategoryAccent(tool.category)
                        val isLocal = tool.executionMode == SecurityExecutionMode.LOCAL_DETERMINISTIC
                        Card(
                            onClick = {
                                viewModel.clearRunState()
                                activeTool = tool
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("security_tool_card_${tool.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = securityCategoryIcon(tool.category),
                                        contentDescription = tool.category.displayName,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tool.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tool.description,
                                        fontSize = 12.sp,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = tool.category.shortLabel,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accent
                                        )
                                        Text(
                                            text = if (isLocal) "On-Device • 0 Cr" else "${tool.defaultCreditCost} Cr • Consent AI",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isLocal) AerovantEmerald else AerovantAmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SecuritySuiteTab.CHECKLIST -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.45f))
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
                                    Text(
                                        text = "Personal Device Readiness",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$readinessScore / 100",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = AerovantEmerald
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { readinessScore / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = AerovantEmerald,
                                    trackColor = colorScheme.surfaceVariant
                                )
                                Button(
                                    onClick = {
                                        viewModel.saveChecklistReport()
                                        Toast.makeText(context, "Saved readiness snapshot to your account", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("security_save_readiness_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Save Readiness Snapshot", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    items(checklist, key = { it.id }) { item ->
                        Card(
                            onClick = { viewModel.toggleChecklistItem(item.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (item.completed) AerovantEmerald.copy(alpha = 0.5f) else colorScheme.outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.completed,
                                    onCheckedChange = { viewModel.toggleChecklistItem(item.id) },
                                    colors = CheckboxDefaults.colors(checkedColor = AerovantEmerald)
                                )
                                Spacer(Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.guidance,
                                        fontSize = 11.sp,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "+${item.weight}%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.completed) AerovantEmerald else colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            SecuritySuiteTab.HISTORY -> {
                if (history.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.History, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(40.dp))
                            Text("No Security History Yet", fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                            Text(
                                text = "Run any on-device or AI security tool to save redacted reports here. Raw passwords are never stored.",
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(history, key = { it.id }) { entry: SecurityHistoryEntry ->
                            val dateStr = entry.createdAt?.toDate()?.let {
                                SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(it)
                            } ?: "Recent"
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                                border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.toolName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                                            Text("${entry.category} • $dateStr • ${entry.executionMode}", fontSize = 11.sp, color = AerovantCyan)
                                        }
                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText(entry.toolName, entry.output))
                                                Toast.makeText(context, "Copied report", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy report", tint = AerovantCyan)
                                        }
                                        IconButton(onClick = { viewModel.deleteHistoryEntry(entry.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete history entry", tint = AerovantRose)
                                        }
                                    }
                                    Text(
                                        text = entry.output,
                                        fontSize = 12.sp,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
