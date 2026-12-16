package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DashboardCatalog
import com.example.model.DashboardToolCategory
import com.example.model.ToolCategory
import com.example.model.ToolDefinition
import com.example.ui.theme.AerovantAmber

fun iconForDashboardCategory(category: DashboardToolCategory): ImageVector = when (category) {
    DashboardToolCategory.PRODUCTIVITY -> Icons.Rounded.TaskAlt
    DashboardToolCategory.CREATOR -> Icons.Rounded.AutoAwesome
    DashboardToolCategory.BUSINESS -> Icons.Rounded.BusinessCenter
    DashboardToolCategory.STUDIO -> Icons.Rounded.MovieFilter
}

private fun iconForToolItem(tool: ToolDefinition): ImageVector = when (tool.category) {
    ToolCategory.YOUTUBE -> Icons.Rounded.SmartDisplay
    ToolCategory.SOCIAL_MEDIA -> Icons.Rounded.Share
    ToolCategory.BUSINESS -> Icons.Rounded.BusinessCenter
    ToolCategory.STUDIOS -> Icons.Rounded.Videocam
    ToolCategory.ADVANCED -> Icons.Rounded.Code
    ToolCategory.PERSONAL -> Icons.Rounded.TaskAlt
}

/**
 * Interactive 4-category Bento overview cards for Productivity, Creator, Business, and Studio.
 * Displays 2x2 on phones and 4-across on wider screens.
 */
@Composable
fun DashboardCategoryBentoGrid(
    selectedCategory: DashboardToolCategory?,
    onSelectCategory: (DashboardToolCategory?) -> Unit,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val categories = DashboardToolCategory.entries
    val columns = if (isWideScreen) 4 else 2
    val rows = remember(columns) { categories.chunked(columns) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { rowCategories ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowCategories.forEach { category ->
                    val isSelected = selectedCategory == category
                    val count = remember(category) { DashboardCatalog.toolsForCategory(category).size }
                    DashboardCategoryBentoCard(
                        category = category,
                        toolCount = count,
                        isSelected = isSelected,
                        onClick = {
                            onSelectCategory(if (isSelected) null else category)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardCategoryBentoCard(
    category: DashboardToolCategory,
    toolCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val accent = Color(category.accentHex)
    val interactionSource = remember { MutableInteractionSource() }
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accent else colorScheme.outline.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "bento_border_${category.id}"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) accent.copy(alpha = 0.16f) else colorScheme.surface,
        animationSpec = tween(220),
        label = "bento_bg_${category.id}"
    )

    Card(
        modifier = modifier
            .heightIn(min = 104.dp)
            .springPressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .testTag("dashboard_category_card_${category.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.10f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForDashboardCategory(category),
                        contentDescription = "${category.displayName} category",
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) accent else accent.copy(alpha = 0.14f)
                ) {
                    AnimatedRollingNumberText(
                        value = toolCount,
                        color = if (isSelected) Color(0xFF060B17) else accent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = category.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = category.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Search field + category filter chip bar for the 88 AI Tools catalog on the Dashboard.
 */
@Composable
fun DashboardToolsSearchAndFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: DashboardToolCategory?,
    onSelectCategory: (DashboardToolCategory?) -> Unit,
    matchingCount: Int,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_tools_search_input"),
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                Text(
                    text = "Search all 88 AI tools (Video, YouTube, Business, Code...)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search 88 AI tools",
                    tint = colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_search_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colorScheme.surface,
                unfocusedContainerColor = colorScheme.surface,
                focusedBorderColor = colorScheme.primary,
                unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.6f),
                focusedTextColor = colorScheme.onSurface,
                unfocusedTextColor = colorScheme.onSurface
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item(key = "cat_all") {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("dashboard_cat_chip_all"),
                    label = {
                        AnimatedRollingMetricText(
                            text = "All (${DashboardCatalog.TOTAL_DASHBOARD_TOOLS})",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colorScheme.primary,
                        selectedLabelColor = colorScheme.onPrimary,
                        containerColor = colorScheme.surface,
                        labelColor = colorScheme.onSurfaceVariant
                    )
                )
            }

            items(DashboardToolCategory.entries, key = { it.id }) { category ->
                val count = remember(category) { DashboardCatalog.toolsForCategory(category).size }
                val accent = Color(category.accentHex)
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(if (isSelected) null else category) },
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("dashboard_cat_chip_${category.id}"),
                    leadingIcon = {
                        Icon(
                            imageVector = iconForDashboardCategory(category),
                            contentDescription = null,
                            tint = if (isSelected) Color(0xFF060B17) else accent,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        AnimatedRollingMetricText(
                            text = "${category.displayName} ($count)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent,
                        selectedLabelColor = Color(0xFF060B17),
                        containerColor = colorScheme.surface,
                        labelColor = colorScheme.onSurfaceVariant
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    selectedCategory != null -> "${selectedCategory.displayName.uppercase()} TOOLS"
                    searchQuery.isNotBlank() -> "MATCHING AI TOOLS"
                    else -> "ALL 88 AI TOOLS"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            AnimatedRollingNumberText(
                value = matchingCount,
                suffix = " showing",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Renders one virtualized multi-column row of Dashboard AI Tool cards inside the parent LazyColumn.
 */
@Composable
fun DashboardToolGridRow(
    tools: List<ToolDefinition>,
    columns: Int,
    onOpenTool: (ToolDefinition) -> Unit,
    modifier: Modifier = Modifier,
    rowIndex: Int = 0,
    animationScopeKey: String = "all"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        tools.forEachIndexed { colIndex, tool ->
            DashboardToolGridCard(
                tool = tool,
                rowIndex = rowIndex,
                columnIndex = colIndex,
                animationScopeKey = animationScopeKey,
                onClick = { onOpenTool(tool) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat((columns - tools.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DashboardToolGridCard(
    tool: ToolDefinition,
    rowIndex: Int,
    columnIndex: Int,
    animationScopeKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val dashboardCategory = remember(tool.id) { DashboardCatalog.categoryForTool(tool) }
    val accent = Color(dashboardCategory.accentHex)
    val interactionSource = remember { MutableInteractionSource() }
    val tiltState = rememberDirectoryCardTiltState()
    val isElevated = tiltState.isHovered || tiltState.isPointerDown

    val cardElevation by animateDpAsState(
        targetValue = if (tiltState.isHovered) 8.dp else 1.5.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "tool_card_elev_${tool.id}"
    )
    val borderStartColor by animateColorAsState(
        targetValue = if (isElevated) accent.copy(alpha = 0.90f) else accent.copy(alpha = 0.40f),
        animationSpec = tween(200),
        label = "tool_card_border_start_${tool.id}"
    )
    val borderEndColor by animateColorAsState(
        targetValue = if (isElevated) accent.copy(alpha = 0.38f) else colorScheme.outline.copy(alpha = 0.45f),
        animationSpec = tween(200),
        label = "tool_card_border_end_${tool.id}"
    )
    val arrowNudgeX by animateFloatAsState(
        targetValue = if (tiltState.isHovered) 4f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "tool_card_arrow_${tool.id}"
    )

    Card(
        modifier = modifier
            .heightIn(min = 148.dp)
            .directoryCardEntrance(
                itemKey = "${animationScopeKey}_${tool.id}",
                rowIndex = rowIndex,
                columnIndex = columnIndex
            )
            .interactiveCardHoverTilt(
                tiltState = tiltState,
                accentColor = accent,
                maxTiltDegrees = 7.5f,
                cornerRadiusDp = 16f
            )
            .sharedToolBounds(ToolSharedElementKey(tool.id, ToolSharedElementPart.CONTAINER))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .testTag("dashboard_tool_card_${tool.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            width = if (isElevated) 1.4.dp else 1.dp,
            brush = Brush.linearGradient(
                listOf(borderStartColor, borderEndColor)
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Icon + Credit Cost Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForToolItem(tool),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = colorScheme.surfaceVariant,
                    modifier = Modifier.sharedToolBounds(
                        ToolSharedElementKey(tool.id, ToolSharedElementPart.CREDIT_PILL)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = AerovantAmber,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${tool.creditCost}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tool Name
            Text(
                text = tool.name,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.sharedToolTitle(
                    ToolSharedElementKey(tool.id, ToolSharedElementPart.TITLE)
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Short Description
            Text(
                text = tool.description,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 14.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Footer: Category Badge + Launch Arrow
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier.sharedToolBounds(
                        ToolSharedElementKey(tool.id, ToolSharedElementPart.CATEGORY_BADGE)
                    )
                ) {
                    Text(
                        text = dashboardCategory.displayName,
                        color = accent,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isElevated) accent.copy(alpha = 0.24f)
                            else colorScheme.primary.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Launch ${tool.name}",
                        tint = if (isElevated) accent else colorScheme.primary,
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer { translationX = arrowNudgeX }
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardEmptySearchCard(
    query: String,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.SearchOff,
                contentDescription = "No tools found",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "No tools matched \"$query\"",
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Try searching for YouTube, Video, Business, Code, or reset the category filter.",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onResetFilters,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dashboard_reset_filters_button"),
                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary)
            ) {
                Text("Show All 88 AI Tools", fontWeight = FontWeight.Bold)
            }
        }
    }
}
