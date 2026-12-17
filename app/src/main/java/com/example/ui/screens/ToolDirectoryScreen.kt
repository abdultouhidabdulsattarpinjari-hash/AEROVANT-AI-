package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudentToolRegistry
import com.example.data.ToolRegistry
import com.example.model.StudentToolDefinition
import com.example.model.ToolCategory
import com.example.model.ToolDefinition
import com.example.model.ToolStatus
import com.example.model.UserWallet
import com.example.ui.components.AdMobBannerStrip
import com.example.ui.components.AnimatedRollingMetricText
import com.example.ui.components.AnimatedRollingNumberText
import com.example.ui.components.UnityBannerStrip
import com.example.ui.components.ToolMotionSpecs
import com.example.ui.components.ToolSharedElementKey
import com.example.ui.components.ToolSharedElementPart
import com.example.ui.components.sharedToolBounds
import com.example.ui.components.sharedToolTitle
import com.example.ui.components.springPressScale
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

@Composable
fun ToolDirectoryScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: ToolCategory?,
    onSelectCategory: (ToolCategory?) -> Unit,
    onOpenTool: (ToolDefinition) -> Unit,
    onOpenStudentTool: (StudentToolDefinition) -> Unit = {},
    onOpenStudentZone: () -> Unit = {},
    onOpenSecuritySuite: () -> Unit = {},
    onOpenCollegeRights: () -> Unit = {},
    onOpenVideoEditor: () -> Unit = {},
    studentCostOverrides: Map<String, Int> = emptyMap(),
    showBannerAds: Boolean = true,
    onRemoveAds: () -> Unit = {},
    userWallet: UserWallet? = null,
    onQuickWatchRewardedAd: (() -> Unit)? = null
) {
    var showStudentOnly by remember { mutableStateOf(false) }
    var isGridMode by remember { mutableStateOf(true) }
    val coreToolCount = remember { ToolRegistry.allTools.size }
    val studentToolCount = remember { StudentToolRegistry.allTools.size }
    val totalToolCount = coreToolCount + studentToolCount

    val filteredTools = remember(searchQuery, selectedCategory, showStudentOnly) {
        if (showStudentOnly) {
            emptyList()
        } else {
            val base = if (searchQuery.isNotBlank()) {
                ToolRegistry.searchTools(searchQuery)
            } else {
                val priorityIds = listOf(
                    "studio_cinematic_woman_video",
                    "studio_video_editor",
                    "studio_flux_realistic_image"
                )
                ToolRegistry.allTools.sortedWith(
                    compareBy<ToolDefinition> {
                        val idx = priorityIds.indexOf(it.id)
                        if (idx >= 0) idx else if (it.category == ToolCategory.STUDIOS) 10 else 20
                    }
                )
            }

            if (selectedCategory != null) {
                base.filter { it.category == selectedCategory }
            } else {
                base
            }
        }
    }

    val filteredStudentTools = remember(searchQuery, selectedCategory, showStudentOnly) {
        if (selectedCategory != null && !showStudentOnly) {
            emptyList()
        } else if (searchQuery.isNotBlank()) {
            StudentToolRegistry.searchTools(searchQuery)
        } else {
            StudentToolRegistry.allTools
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AerovantDeepNavy)
    ) {
        // Search & Filters Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI TOOL DIRECTORY",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onQuickWatchRewardedAd != null) {
                        Surface(
                            onClick = onQuickWatchRewardedAd,
                            shape = RoundedCornerShape(8.dp),
                            color = AerovantEmerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("directory_watch_ad_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircle,
                                    contentDescription = "Watch rewarded ad for free credits",
                                    tint = AerovantEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                AnimatedRollingMetricText(
                                    text = if (userWallet != null && !userWallet.isOwner) {
                                        "${userWallet.creditsBalance} Cr • +15"
                                    } else {
                                        "+15 Cr Ad"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AerovantEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AerovantNavySurface,
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(listOf(AerovantCyan, AerovantViolet))
                        )
                    ) {
                        AnimatedRollingNumberText(
                            value = filteredTools.size + filteredStudentTools.size,
                            suffix = " Tools",
                            style = MaterialTheme.typography.labelMedium,
                            color = AerovantCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        onClick = { isGridMode = !isGridMode },
                        shape = RoundedCornerShape(8.dp),
                        color = AerovantNavyCard,
                        border = BorderStroke(1.dp, AerovantNavyBorder),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("directory_view_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isGridMode) Icons.Default.ViewAgenda else Icons.Default.GridView,
                                contentDescription = if (isGridMode) "Switch to list view" else "Switch to grid view",
                                tint = AerovantCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("directory_search_input"),
                placeholder = { Text("Search all $totalToolCount tools (Video, Student Zone, Math, MCQ...)", color = AerovantTextMuted) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = AerovantCyan)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = AerovantTextMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AerovantNavyCard,
                    unfocusedContainerColor = AerovantNavyCard,
                    focusedBorderColor = AerovantCyan,
                    unfocusedBorderColor = AerovantNavyBorder,
                    focusedTextColor = AerovantTextPrimary,
                    unfocusedTextColor = AerovantTextPrimary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Category Chips (with spring selection feedback)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    SpringCategoryChip(
                        selected = (selectedCategory == null && !showStudentOnly),
                        label = "All ($totalToolCount)",
                        selectedColor = AerovantElectricBlue,
                        onClick = {
                            showStudentOnly = false
                            onSelectCategory(null)
                        }
                    )
                }
                item {
                    SpringCategoryChip(
                        selected = showStudentOnly,
                        label = "Student Zone ($studentToolCount)",
                        selectedColor = AerovantViolet,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = if (showStudentOnly) Color.White else AerovantViolet,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = {
                            showStudentOnly = !showStudentOnly
                            if (showStudentOnly) onSelectCategory(null)
                        }
                    )
                }
                item {
                    SpringCategoryChip(
                        selected = false,
                        label = "Security AI (100)",
                        selectedColor = AerovantEmerald,
                        onClick = onOpenSecuritySuite
                    )
                }
                item {
                    SpringCategoryChip(
                        selected = false,
                        label = "Rights AI (20)",
                        selectedColor = AerovantViolet,
                        onClick = onOpenCollegeRights
                    )
                }
                item {
                    SpringCategoryChip(
                        selected = false,
                        label = "Video Editor",
                        selectedColor = AerovantCyan,
                        onClick = onOpenVideoEditor
                    )
                }
                items(ToolCategory.entries, key = { it.name }) { category ->
                    val count = ToolRegistry.getToolsByCategory(category).size
                    SpringCategoryChip(
                        selected = (!showStudentOnly && selectedCategory == category),
                        label = "${category.displayName} ($count)",
                        selectedColor = AerovantElectricBlue,
                        onClick = {
                            showStudentOnly = false
                            onSelectCategory(if (selectedCategory == category) null else category)
                        }
                    )
                }
            }
        }

        // Animated Navigation Grid <-> List Transition with Spring Physics
        AnimatedContent(
            targetState = isGridMode,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = {
                (fadeIn(spring(stiffness = 440f)) + scaleIn(
                    initialScale = 0.96f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f)
                )) togetherWith (fadeOut(spring(stiffness = 440f)) + scaleOut(
                    targetScale = 0.96f,
                    animationSpec = spring(stiffness = 420f)
                ))
            },
            label = "directory_layout_mode_transition"
        ) { gridMode ->
            if (gridMode) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("tool_navigation_grid"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showStudentOnly) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "student_banner_grid") {
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = ToolMotionSpecs.GridFadeSpring,
                                    fadeOutSpec = ToolMotionSpecs.GridFadeSpring,
                                    placementSpec = ToolMotionSpecs.GridPlacementSpring
                                )
                            ) {
                                StudentZoneBannerCard(onOpenStudentZone = onOpenStudentZone)
                            }
                        }
                    }

                    items(filteredTools, key = { it.id }) { tool ->
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = ToolMotionSpecs.GridFadeSpring,
                                fadeOutSpec = ToolMotionSpecs.GridFadeSpring,
                                placementSpec = ToolMotionSpecs.GridPlacementSpring
                            )
                        ) {
                            ToolGridCard(
                                tool = tool,
                                onClick = { onOpenTool(tool) }
                            )
                        }
                    }

                    if (filteredStudentTools.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "student_header_grid") {
                            Text(
                                text = "STUDENT ZONE (${filteredStudentTools.size} TOOLS)",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantViolet,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(filteredStudentTools, key = { "dir_grid_${it.id}" }) { studentTool ->
                            val cost = studentCostOverrides[studentTool.id] ?: studentTool.defaultCreditCost
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = ToolMotionSpecs.GridFadeSpring,
                                    fadeOutSpec = ToolMotionSpecs.GridFadeSpring,
                                    placementSpec = ToolMotionSpecs.GridPlacementSpring
                                )
                            ) {
                                StudentGridCard(
                                    tool = studentTool,
                                    creditCost = cost,
                                    onClick = { onOpenStudentTool(studentTool) }
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("tool_navigation_list"),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showStudentOnly) {
                        item(key = "student_banner_list") {
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = ToolMotionSpecs.GridFadeSpring,
                                    fadeOutSpec = ToolMotionSpecs.GridFadeSpring,
                                    placementSpec = ToolMotionSpecs.GridPlacementSpring
                                )
                            ) {
                                StudentZoneBannerCard(onOpenStudentZone = onOpenStudentZone)
                            }
                        }
                    }

                    items(filteredTools, key = { it.id }) { tool ->
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = ToolMotionSpecs.GridFadeSpring,
                                fadeOutSpec = ToolMotionSpecs.GridFadeSpring,
                                placementSpec = ToolMotionSpecs.GridPlacementSpring
                            )
                        ) {
                            ToolListItemCard(
                                tool = tool,
                                onClick = { onOpenTool(tool) }
                            )
                        }
                    }

                    if (filteredStudentTools.isNotEmpty()) {
                        item(key = "student_header_list") {
                            Text(
                                text = "STUDENT ZONE (${filteredStudentTools.size} TOOLS)",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantViolet,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(filteredStudentTools, key = { "dir_${it.id}" }) { studentTool ->
                            val cost = studentCostOverrides[studentTool.id] ?: studentTool.defaultCreditCost
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = ToolMotionSpecs.GridFadeSpring,
                                    fadeOutSpec = ToolMotionSpecs.GridFadeSpring,
                                    placementSpec = ToolMotionSpecs.GridPlacementSpring
                                )
                            ) {
                                StudentGlobalSearchCard(
                                    tool = studentTool,
                                    creditCost = cost,
                                    onClick = { onOpenStudentTool(studentTool) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showBannerAds) {
            UnityBannerStrip(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                onRemoveAdsClick = onRemoveAds
            )
        }
    }
}

@Composable
private fun SpringCategoryChip(
    selected: Boolean,
    label: String,
    selectedColor: Color,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chip_spring_scale"
    )

    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = leadingIcon,
        label = { AnimatedRollingMetricText(text = label) },
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = selectedColor,
            selectedLabelColor = Color.White,
            containerColor = AerovantNavyCard,
            labelColor = AerovantTextSecondary
        )
    )
}

@Composable
private fun StudentZoneBannerCard(onOpenStudentZone: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .springPressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) { onOpenStudentZone() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantViolet.copy(alpha = 0.16f)),
        border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Open Full Student Zone Dashboard", color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Favorites, Study History, Workspace & 6 Category Filters", color = AerovantTextSecondary, fontSize = 11.sp)
            }
            Text("Open →", color = AerovantCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
fun ToolGridCard(
    tool: ToolDefinition,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val accent = when (tool.category) {
        ToolCategory.STUDIOS -> AerovantCyan
        ToolCategory.SOCIAL_MEDIA -> AerovantElectricBlue
        ToolCategory.YOUTUBE -> Color(0xFFF43F5E)
        ToolCategory.BUSINESS -> AerovantAmber
        ToolCategory.PERSONAL -> AerovantEmerald
        ToolCategory.ADVANCED -> AerovantViolet
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(174.dp)
            .springPressScale(interactionSource)
            .sharedToolBounds(ToolSharedElementKey(tool.id, ToolSharedElementPart.CONTAINER))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) { onClick() }
            .testTag("tool_grid_card_${tool.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AerovantNavySurface,
                    modifier = Modifier.sharedToolBounds(
                        ToolSharedElementKey(tool.id, ToolSharedElementPart.CATEGORY_BADGE)
                    )
                ) {
                    Text(
                        text = tool.category.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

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
                        text = "${tool.creditCost}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Column {
                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.sharedToolTitle(
                        ToolSharedElementKey(tool.id, ToolSharedElementPart.TITLE)
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AerovantTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (statusBg, statusColor) = when (tool.status) {
                    ToolStatus.WORKING -> AerovantEmerald.copy(alpha = 0.18f) to AerovantEmerald
                    ToolStatus.BETA -> AerovantAmber.copy(alpha = 0.18f) to AerovantAmber
                    ToolStatus.MAINTENANCE -> Color(0xFFEF4444).copy(alpha = 0.18f) to Color(0xFFEF4444)
                    ToolStatus.DISABLED -> Color.Gray.copy(alpha = 0.18f) to Color.Gray
                }
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = statusBg
                ) {
                    Text(
                        text = tool.status.name,
                        color = statusColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f))
                        .border(1.dp, accent.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Launch ${tool.name}",
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentGridCard(
    tool: StudentToolDefinition,
    creditCost: Int,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val sharedId = "student_${tool.id}"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(174.dp)
            .springPressScale(interactionSource)
            .sharedToolBounds(ToolSharedElementKey(sharedId, ToolSharedElementPart.CONTAINER))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AerovantViolet.copy(alpha = 0.2f),
                    modifier = Modifier.sharedToolBounds(
                        ToolSharedElementKey(sharedId, ToolSharedElementPart.CATEGORY_BADGE)
                    )
                ) {
                    Text(
                        text = tool.category.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantViolet,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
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
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "$creditCost",
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Column {
                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.sharedToolTitle(
                        ToolSharedElementKey(sharedId, ToolSharedElementPart.TITLE)
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AerovantTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = AerovantEmerald.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = tool.status.displayLabel,
                        color = AerovantEmerald,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(AerovantViolet.copy(alpha = 0.2f))
                        .border(1.dp, AerovantViolet.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Run ${tool.name}",
                        tint = AerovantViolet,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentGlobalSearchCard(
    tool: StudentToolDefinition,
    creditCost: Int,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val sharedId = "student_${tool.id}"
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .springPressScale(interactionSource)
            .sharedToolBounds(ToolSharedElementKey(sharedId, ToolSharedElementPart.CONTAINER))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AerovantViolet.copy(alpha = 0.2f),
                        modifier = Modifier.sharedToolBounds(
                            ToolSharedElementKey(sharedId, ToolSharedElementPart.CATEGORY_BADGE)
                        )
                    ) {
                        Text(
                            text = "Student • ${tool.category.shortLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantViolet,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AerovantEmerald.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = tool.status.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantEmerald,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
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
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$creditCost credits",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantTextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.sharedToolTitle(
                        ToolSharedElementKey(sharedId, ToolSharedElementPart.TITLE)
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AerovantTextSecondary,
                    maxLines = 2,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(AerovantViolet.copy(alpha = 0.2f))
                    .border(1.dp, AerovantViolet.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Run ${tool.name}",
                    tint = AerovantViolet,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun ToolListItemCard(
    tool: ToolDefinition,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .springPressScale(interactionSource)
            .sharedToolBounds(ToolSharedElementKey(tool.id, ToolSharedElementPart.CONTAINER))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(1.dp, AerovantNavyBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Category Badge
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AerovantNavySurface,
                        modifier = Modifier.sharedToolBounds(
                            ToolSharedElementKey(tool.id, ToolSharedElementPart.CATEGORY_BADGE)
                        )
                    ) {
                        Text(
                            text = tool.category.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantCyan,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Status Badge
                    val (statusBg, statusColor) = when (tool.status) {
                        ToolStatus.WORKING -> AerovantEmerald.copy(alpha = 0.2f) to AerovantEmerald
                        ToolStatus.BETA -> AerovantAmber.copy(alpha = 0.2f) to AerovantAmber
                        ToolStatus.MAINTENANCE -> Color(0xFFEF4444).copy(alpha = 0.2f) to Color(0xFFEF4444)
                        ToolStatus.DISABLED -> Color.Gray.copy(alpha = 0.2f) to Color.Gray
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = tool.status.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    // Credit Cost Badge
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
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${tool.creditCost} credits",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantTextMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.sharedToolTitle(
                        ToolSharedElementKey(tool.id, ToolSharedElementPart.TITLE)
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = AerovantTextSecondary,
                    maxLines = 2,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Run action pill
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(AerovantElectricBlue.copy(alpha = 0.2f))
                    .border(1.dp, AerovantElectricBlue.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Run Tool",
                    tint = AerovantElectricBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
