package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.StudentToolRegistry
import com.example.model.StudentCategory
import com.example.model.StudentHistoryEntry
import com.example.model.StudentToolDefinition
import com.example.model.StudentToolStatus
import com.example.model.StudyProgressSnapshot
import com.example.model.UserWallet
import com.example.model.WorkspaceItem
import com.example.ui.components.AnimatedRollingMetricText
import com.example.ui.components.AnimatedRollingNumberText
import com.example.ui.components.PomodoroTimerCard
import com.example.ui.components.StudyExportController
import com.example.ui.components.ToolMotionSpecs
import com.example.ui.components.ToolSharedElementKey
import com.example.ui.components.ToolSharedElementPart
import com.example.ui.components.rememberStudyExportController
import com.example.ui.components.sharedToolBounds
import com.example.ui.components.sharedToolTitle
import com.example.ui.components.springPressScale
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantViolet
import com.example.ui.viewmodel.PomodoroUiState
import com.example.ui.viewmodel.StudentZoneViewModel
import com.example.util.StudyExportFormat
import com.example.util.StudyExportPayload
import com.example.util.StudyMilestone
import java.text.SimpleDateFormat
import java.util.Locale

private enum class StudentZoneTab(val label: String) {
    EXPLORE("100 Tools"),
    FAVORITES("Favorites"),
    HISTORY("History"),
    WORKSPACE("Workspace")
}

fun studentCategoryIcon(category: StudentCategory): ImageVector = when (category) {
    StudentCategory.AI_LEARNING -> Icons.AutoMirrored.Filled.MenuBook
    StudentCategory.MATHEMATICS -> Icons.Default.Calculate
    StudentCategory.SCIENCE -> Icons.Default.Science
    StudentCategory.EXAM_PREP -> Icons.Default.Quiz
    StudentCategory.NOTES_DOCUMENTS -> Icons.Default.EditNote
    StudentCategory.LANGUAGE_LEARNING -> Icons.Default.Translate
    StudentCategory.CODING_EDUCATION -> Icons.Default.Code
    StudentCategory.RESEARCH_PROJECTS -> Icons.Default.Biotech
    StudentCategory.CAREER_SKILLS -> Icons.Default.WorkOutline
    StudentCategory.PRODUCTIVITY -> Icons.Default.Schedule
}

fun studentCategoryAccent(category: StudentCategory): Color = when (category) {
    StudentCategory.AI_LEARNING -> AerovantCyan
    StudentCategory.MATHEMATICS -> AerovantElectricBlue
    StudentCategory.SCIENCE -> AerovantEmerald
    StudentCategory.EXAM_PREP -> AerovantViolet
    StudentCategory.NOTES_DOCUMENTS -> Color(0xFF38BDF8)
    StudentCategory.LANGUAGE_LEARNING -> Color(0xFFF472B6)
    StudentCategory.CODING_EDUCATION -> AerovantEmerald
    StudentCategory.RESEARCH_PROJECTS -> AerovantViolet
    StudentCategory.CAREER_SKILLS -> Color(0xFFEC4899)
    StudentCategory.PRODUCTIVITY -> AerovantAmber
}

@Composable
fun StudentZoneScreen(
    userWallet: UserWallet?,
    viewModel: StudentZoneViewModel,
    onOpenStudentTool: (StudentToolDefinition) -> Unit,
    onOpenCollegeRights: () -> Unit = {},
    disabledToolIds: Set<String> = emptySet(),
    onNavigateToPlans: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val preferences by viewModel.preferences.collectAsState()
    val history by viewModel.history.collectAsState()
    val workspaceItems by viewModel.studentWorkspaceItems.collectAsState()
    val costOverrides by viewModel.adminCostOverrides.collectAsState()
    val pomodoroState by viewModel.pomodoroState.collectAsState()
    val studyProgress by viewModel.studyProgress.collectAsState()
    val latestMilestone by viewModel.latestMilestone.collectAsState()
    val exportController = rememberStudyExportController()

    var activeTab by remember { mutableStateOf(StudentZoneTab.EXPLORE) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<StudentCategory?>(null) }

    val colorScheme = MaterialTheme.colorScheme
    val allStudentTools = remember(disabledToolIds) {
        StudentToolRegistry.allTools.filter { it.id !in disabledToolIds }
    }
    val workingCount = remember(allStudentTools) {
        allStudentTools.count { it.status == StudentToolStatus.WORKING }
    }

    val filteredTools = remember(searchQuery, selectedCategory, allStudentTools) {
        val base = if (searchQuery.isNotBlank()) {
            StudentToolRegistry.searchTools(searchQuery).filter { it.id !in disabledToolIds }
        } else {
            allStudentTools
        }
        if (selectedCategory != null) {
            base.filter { it.category == selectedCategory }
        } else {
            base
        }
    }

    val recentTools = remember(preferences.recentToolIds, disabledToolIds) {
        preferences.recentToolIds.mapNotNull { StudentToolRegistry.getToolById(it) }.filter { it.id !in disabledToolIds }
    }

    val favoriteTools = remember(preferences.favoriteToolIds, disabledToolIds) {
        preferences.favoriteToolIds.mapNotNull { StudentToolRegistry.getToolById(it) }.filter { it.id !in disabledToolIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        // Pinned Top Bar + Hero Strip
        Surface(
            color = colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 2.dp
        ) {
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
                            modifier = Modifier.testTag("student_zone_back_button")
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(listOf(AerovantElectricBlue, AerovantViolet))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "STUDENT ZONE",
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold
                            )
                            AnimatedRollingMetricText(
                                text = "$workingCount Working AI Study Tools • ${StudentCategory.entries.size} Categories",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantCyan,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Credit Wallet Pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        modifier = Modifier
                            .clickable { onNavigateToPlans() }
                            .testTag("student_zone_credit_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Credits",
                                tint = AerovantAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            if (userWallet?.isOwner == true) {
                                Text(
                                    text = "∞",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                AnimatedRollingNumberText(
                                    value = userWallet?.creditsBalance ?: 50,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4-Tab Pill Switcher (55 Tools / Favorites / History / Workspace)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StudentZoneTab.entries) { tab ->
                        val countSuffix = when (tab) {
                            StudentZoneTab.EXPLORE -> ""
                            StudentZoneTab.FAVORITES -> if (favoriteTools.isNotEmpty()) " (${favoriteTools.size})" else ""
                            StudentZoneTab.HISTORY -> if (history.isNotEmpty()) " (${history.size})" else ""
                            StudentZoneTab.WORKSPACE -> when {
                                pomodoroState.isRunning -> " • ${pomodoroState.formattedTime}"
                                workspaceItems.isNotEmpty() -> " (${workspaceItems.size})"
                                else -> ""
                            }
                        }
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            modifier = Modifier.testTag("student_tab_${tab.name.lowercase()}"),
                            label = {
                                Text(
                                    text = "${tab.label}$countSuffix",
                                    fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            },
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
        }

        // Animated Content Switching between Tabs
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "student_zone_tab_transition"
        ) { tab ->
            when (tab) {
                StudentZoneTab.EXPLORE -> {
                    StudentExploreTab(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        recentTools = recentTools,
                        filteredTools = filteredTools,
                        favoriteIds = preferences.favoriteToolIds.toSet(),
                        costOverrides = costOverrides,
                        studyProgress = studyProgress,
                        pomodoroState = pomodoroState,
                        historyCount = history.size,
                        workspaceCount = workspaceItems.size,
                        onToggleSubject = { viewModel.toggleStudySubject(it) },
                        onToggleReminder = { enabled -> viewModel.toggleStudyReminder(enabled) },
                        onOpenCustomPlan = {
                            StudentToolRegistry.getToolById("student_daily_study_plan")?.let(onOpenStudentTool)
                        },
                        onOpenCollegeRights = onOpenCollegeRights,
                        onToggleFavorite = { viewModel.toggleFavoriteTool(it) },
                        onOpenTool = onOpenStudentTool
                    )
                }

                StudentZoneTab.FAVORITES -> {
                    StudentFavoritesTab(
                        favoriteTools = favoriteTools,
                        costOverrides = costOverrides,
                        onToggleFavorite = { viewModel.toggleFavoriteTool(it) },
                        onOpenTool = onOpenStudentTool,
                        onExploreAll = { activeTab = StudentZoneTab.EXPLORE }
                    )
                }

                StudentZoneTab.HISTORY -> {
                    StudentHistoryTab(
                        history = history,
                        userWallet = userWallet,
                        exportController = exportController,
                        onDeleteEntry = { viewModel.deleteHistoryEntry(it) },
                        onRelaunchTool = { toolId ->
                            StudentToolRegistry.getToolById(toolId)?.let(onOpenStudentTool)
                        }
                    )
                }

                StudentZoneTab.WORKSPACE -> {
                    StudentWorkspaceTab(
                        items = workspaceItems,
                        userWallet = userWallet,
                        pomodoroState = pomodoroState,
                        latestMilestone = latestMilestone,
                        viewModel = viewModel,
                        exportController = exportController,
                        onDeleteItem = { viewModel.deleteWorkspaceNote(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentExploreTab(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: StudentCategory?,
    onSelectCategory: (StudentCategory?) -> Unit,
    recentTools: List<StudentToolDefinition>,
    filteredTools: List<StudentToolDefinition>,
    favoriteIds: Set<String>,
    costOverrides: Map<String, Int>,
    studyProgress: StudyProgressSnapshot,
    pomodoroState: PomodoroUiState,
    historyCount: Int,
    workspaceCount: Int,
    onToggleSubject: (String) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onOpenCustomPlan: () -> Unit,
    onOpenCollegeRights: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenTool: (StudentToolDefinition) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var dashboardExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        // Study Dashboard & College Rights Entry Strip
        if (searchQuery.isBlank() && selectedCategory == null) {
            item(key = "student_study_dashboard_card") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { dashboardExpanded = !dashboardExpanded }
                                    .testTag("student_dashboard_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "STUDY DASHBOARD & TRACKER",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AerovantCyan,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = "${studyProgress.completedTopicsCount} Topics • ${pomodoroState.totalFocusedMinutes}m Focus • $workspaceCount Saved Notes • $historyCount Runs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                }
                                Text(
                                    text = if (dashboardExpanded) "Hide ▲" else "Customize ▼",
                                    color = AerovantElectricBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (dashboardExpanded) {
                                Text(
                                    text = "Your Active Subjects",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val availableSubjects = listOf(
                                        "Mathematics", "Science", "Computer Science",
                                        "Physics", "Chemistry", "Biology", "English", "Commerce", "Law"
                                    )
                                    items(availableSubjects) { subj ->
                                        val selected = subj in studyProgress.selectedSubjects
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onToggleSubject(subj) },
                                            label = { Text(subj, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AerovantCyan,
                                                selectedLabelColor = Color.Black
                                            )
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = "Study reminder",
                                            tint = AerovantAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Daily Reminder (${studyProgress.reminderTimeLabel}) • Goal ${studyProgress.dailyStudyGoalMinutes}m",
                                            fontSize = 11.sp,
                                            color = colorScheme.onSurface
                                        )
                                    }
                                    Switch(
                                        checked = studyProgress.reminderEnabled,
                                        onCheckedChange = onToggleReminder
                                    )
                                }

                                Button(
                                    onClick = onOpenCustomPlan,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("student_generate_custom_plan_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "Generate Custom Study Plan (${studyProgress.selectedSubjects.joinToString(", ")})",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // College Student Rights & Safety AI (20 Tools) Module Entry
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCollegeRights() }
                            .testTag("student_open_college_rights_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1429)),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFF59E0B).copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Gavel,
                                        contentDescription = "College Student Rights & Safety AI",
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "College Student Rights & Safety AI • 20 Tools",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "UGC, Anti-Ragging, Police/FIR Guide, Physical Assault Help & Complaint Maker",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD1D5DB),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open →",
                                color = Color(0xFFF59E0B),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_search_input"),
                    placeholder = {
                        Text(
                            "Search ${StudentToolRegistry.allTools.size} study tools (Math, Coding, Language, Exam...)",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = AerovantCyan)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface,
                        focusedBorderColor = AerovantCyan,
                        unfocusedBorderColor = colorScheme.outline,
                        focusedTextColor = colorScheme.onSurface,
                        unfocusedTextColor = colorScheme.onSurface
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 6 Category Filter Chips with Icons and Counts
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = {
                                AnimatedRollingMetricText(
                                    text = "All (${StudentToolRegistry.allTools.size})",
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AerovantElectricBlue,
                                selectedLabelColor = Color.White,
                                containerColor = colorScheme.surface,
                                labelColor = colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    items(StudentCategory.entries) { cat ->
                        val count = StudentToolRegistry.getToolsByCategory(cat).size
                        val accent = studentCategoryAccent(cat)
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                            leadingIcon = {
                                Icon(
                                    imageVector = studentCategoryIcon(cat),
                                    contentDescription = null,
                                    tint = if (selectedCategory == cat) Color.White else accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                AnimatedRollingMetricText(
                                    text = "${cat.shortLabel} ($count)",
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent,
                                selectedLabelColor = Color.White,
                                containerColor = colorScheme.surface,
                                labelColor = colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }

        // Recently Used Tools Horizontal Rail
        if (recentTools.isNotEmpty() && searchQuery.isBlank() && selectedCategory == null) {
            item {
                Column(modifier = Modifier.padding(bottom = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = AerovantCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "RECENTLY USED",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(recentTools.take(8), key = { "recent_${it.id}" }) { tool ->
                            val accent = studentCategoryAccent(tool.category)
                            val cost = costOverrides[tool.id] ?: tool.defaultCreditCost
                            Card(
                                modifier = Modifier
                                    .width(196.dp)
                                    .clickable { onOpenTool(tool) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = studentCategoryIcon(tool.category),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "$cost cr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AerovantAmber,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = tool.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tool.category.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Overview Banner when a single category is selected
        if (selectedCategory != null) {
            item {
                val accent = studentCategoryAccent(selectedCategory)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = studentCategoryIcon(selectedCategory),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${selectedCategory.displayName} (${filteredTools.size} Tools)",
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = selectedCategory.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Results Count Header
        item {
            Text(
                text = "SHOWING ${filteredTools.size} STUDENT AI TOOLS",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Tool Cards
        items(filteredTools, key = { it.id }) { tool ->
            Box(
                modifier = Modifier.animateItem(
                    fadeInSpec = ToolMotionSpecs.GridFadeSpring,
                    fadeOutSpec = ToolMotionSpecs.GridFadeSpring,
                    placementSpec = ToolMotionSpecs.GridPlacementSpring
                )
            ) {
                StudentToolCard(
                    tool = tool,
                    creditCost = costOverrides[tool.id] ?: tool.defaultCreditCost,
                    isFavorite = tool.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(tool.id) },
                    onClick = { onOpenTool(tool) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun StudentToolCard(
    tool: StudentToolDefinition,
    creditCost: Int,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val accent = studentCategoryAccent(tool.category)
    val (statusBg, statusFg) = when (tool.status) {
        StudentToolStatus.WORKING -> AerovantEmerald.copy(alpha = 0.16f) to AerovantEmerald
        StudentToolStatus.CONFIGURATION_REQUIRED -> AerovantAmber.copy(alpha = 0.18f) to AerovantAmber
        StudentToolStatus.TEMPORARILY_UNAVAILABLE -> Color(0xFFEF4444).copy(alpha = 0.16f) to Color(0xFFEF4444)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val sharedId = "student_${tool.id}"

    Card(
        modifier = modifier
            .fillMaxWidth()
            .springPressScale(interactionSource)
            .sharedToolBounds(ToolSharedElementKey(sharedId, ToolSharedElementPart.CONTAINER))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) { onClick() }
            .testTag("student_tool_card_${tool.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = studentCategoryIcon(tool.category),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusBg,
                        modifier = Modifier.sharedToolBounds(
                            ToolSharedElementKey(sharedId, ToolSharedElementPart.CATEGORY_BADGE)
                        )
                    ) {
                        Text(
                            text = tool.status.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.sharedToolBounds(
                            ToolSharedElementKey(sharedId, ToolSharedElementPart.CREDIT_PILL)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = AerovantAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "$creditCost cr",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (tool.supportsImageInput) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AerovantCyan.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Photo supported",
                                    tint = AerovantCyan,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "Photo",
                                    color = AerovantCyan,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.sharedToolTitle(
                        ToolSharedElementKey(sharedId, ToolSharedElementPart.TITLE)
                    )
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove Favorite" else "Add Favorite",
                        tint = if (isFavorite) Color(0xFFEC4899) else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(AerovantElectricBlue.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Open ${tool.name}",
                        tint = AerovantElectricBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentFavoritesTab(
    favoriteTools: List<StudentToolDefinition>,
    costOverrides: Map<String, Int>,
    onToggleFavorite: (String) -> Unit,
    onOpenTool: (StudentToolDefinition) -> Unit,
    onExploreAll: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    if (favoriteTools.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.FavoriteBorder,
                    contentDescription = null,
                    tint = AerovantViolet,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No Favorite Study Tools Yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap the heart icon on any of the ${StudentToolRegistry.allTools.size} Student Zone tools to pin your daily study essentials here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onExploreAll,
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                ) {
                    Text("Browse All ${StudentToolRegistry.allTools.size} Tools", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 90.dp)
    ) {
        items(favoriteTools, key = { "fav_${it.id}" }) { tool ->
            StudentToolCard(
                tool = tool,
                creditCost = costOverrides[tool.id] ?: tool.defaultCreditCost,
                isFavorite = true,
                onToggleFavorite = { onToggleFavorite(tool.id) },
                onClick = { onOpenTool(tool) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun StudentHistoryTab(
    history: List<StudentHistoryEntry>,
    userWallet: UserWallet?,
    exportController: StudyExportController,
    onDeleteEntry: (String) -> Unit,
    onRelaunchTool: (String) -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val dateFormat = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()) }

    if (history.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = AerovantCyan,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Your Study History Is Empty",
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Every study guide, math walkthrough, quiz, or outline you generate will automatically sync here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(history, key = { it.id.ifBlank { "${it.toolId}_${it.createdAt}" } }) { entry ->
            var expanded by remember(entry.id) { mutableStateOf(false) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.toolName,
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${entry.category} • ${entry.language} • ${entry.creditsUsed} cr" +
                                    (entry.createdAt?.toDate()?.let { " • ${dateFormat.format(it)}" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantCyan,
                                fontSize = 10.sp
                            )
                        }
                        IconButton(onClick = { onDeleteEntry(entry.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete history item",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (entry.inputSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.inputSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = entry.output,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurface,
                        maxLines = if (expanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            OutlinedButton(
                                onClick = { copyTextToClipboard(context, entry.toolName, entry.output) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy", fontSize = 12.sp)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    exportController.requestExport(
                                        payload = StudyExportPayload(
                                            toolId = entry.toolId,
                                            title = entry.toolName,
                                            category = entry.category,
                                            language = entry.language,
                                            content = entry.output,
                                            userWallet = userWallet
                                        ),
                                        initialFormat = StudyExportFormat.PDF
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("history_export_pdf_${entry.id}")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PDF", fontSize = 12.sp)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    exportController.requestExport(
                                        payload = StudyExportPayload(
                                            toolId = entry.toolId,
                                            title = entry.toolName,
                                            category = entry.category,
                                            language = entry.language,
                                            content = entry.output,
                                            userWallet = userWallet
                                        ),
                                        initialFormat = StudyExportFormat.MARKDOWN
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("history_export_md_${entry.id}")
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = AerovantViolet, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(".md", fontSize = 12.sp)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { shareText(context, entry.toolName, entry.output) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", fontSize = 12.sp)
                            }
                        }
                        item {
                            Button(
                                onClick = { onRelaunchTool(entry.toolId) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                            ) {
                                Text("Run Again", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

@Composable
private fun StudentWorkspaceTab(
    items: List<WorkspaceItem>,
    userWallet: UserWallet?,
    pomodoroState: PomodoroUiState,
    latestMilestone: StudyMilestone?,
    viewModel: StudentZoneViewModel,
    exportController: StudyExportController,
    onDeleteItem: (String) -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "student_workspace_pomodoro") {
            PomodoroTimerCard(
                state = pomodoroState,
                onToggleStartPause = { viewModel.togglePomodoroStartPause() },
                onReset = { viewModel.resetPomodoro() },
                onSkipPhase = { viewModel.skipPomodoroPhase() },
                onSelectPhase = { viewModel.selectPomodoroPhase(it) },
                onUpdateIntervals = { focus, shortBreak, longBreak ->
                    viewModel.updatePomodoroIntervals(focus, shortBreak, longBreak)
                },
                onApplyPreset = { viewModel.applyPomodoroPreset(it) },
                onUpdateTaskLabel = { viewModel.updateFocusTaskLabel(it) },
                latestMilestone = latestMilestone,
                onDismissMilestone = { viewModel.dismissLatestMilestone() },
                onToggleSound = { viewModel.togglePomodoroSound() },
                onToggleHaptics = { viewModel.togglePomodoroHaptics() },
                onPreviewFeedback = { viewModel.previewPomodoroFeedback() },
                onSelectAmbientTrack = { viewModel.selectAmbientTrack(it) },
                onToggleAmbientPlayback = { viewModel.toggleAmbientPlayback() },
                onAmbientVolumeChange = { viewModel.setAmbientVolume(it) },
                onToggleAutoPlayAmbientOnFocus = { viewModel.toggleAutoPlayAmbientOnFocus() }
            )
        }

        if (items.isEmpty()) {
            item(key = "student_workspace_empty_notes") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = AerovantEmerald,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Saved Study Notes & Flashcards",
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Save your best flashcards, study sheets, essay outlines, and exam notes from any tool here, then export them as PDF or Markdown.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item(key = "student_workspace_notes_header") {
                Text(
                    text = "SAVED STUDY NOTES (${items.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
            items(items, key = { it.id.ifBlank { it.title } }) { note ->
            var expanded by remember(note.id) { mutableStateOf(false) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = note.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantEmerald,
                                fontSize = 10.sp
                            )
                        }
                        IconButton(onClick = { onDeleteItem(note.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete saved note",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = note.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurface,
                        maxLines = if (expanded) Int.MAX_VALUE else 5,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            OutlinedButton(
                                onClick = { copyTextToClipboard(context, note.title, note.content) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy", fontSize = 12.sp)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    exportController.requestExport(
                                        payload = StudyExportPayload(
                                            toolId = note.toolId,
                                            title = note.title,
                                            category = note.category,
                                            language = "English",
                                            content = note.content,
                                            userWallet = userWallet
                                        ),
                                        initialFormat = StudyExportFormat.PDF
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("workspace_export_pdf_${note.id}")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export PDF", fontSize = 12.sp)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    exportController.requestExport(
                                        payload = StudyExportPayload(
                                            toolId = note.toolId,
                                            title = note.title,
                                            category = note.category,
                                            language = "English",
                                            content = note.content,
                                            userWallet = userWallet
                                        ),
                                        initialFormat = StudyExportFormat.MARKDOWN
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("workspace_export_md_${note.id}")
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = AerovantViolet, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export .md", fontSize = 12.sp)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { shareText(context, note.title, note.content) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            }
        }
        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}

internal fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
}

internal fun shareText(context: Context, title: String, text: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Study Output"))
}
