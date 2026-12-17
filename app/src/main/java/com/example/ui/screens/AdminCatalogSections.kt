package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SecurityToolRegistry
import com.example.data.StudentToolRegistry
import com.example.data.ToolRegistry
import com.example.model.AdminRole
import com.example.model.AerovantThemeCatalog
import com.example.model.AerovantThemeCollection
import com.example.model.AiProviderRegistry
import com.example.model.AppIconCatalog
import com.example.model.ComingSoonCatalog
import com.example.model.PendingSensitiveAction
import com.example.model.PlatformAdminConfig
import com.example.model.ToolLifecycleStatus
import com.example.model.UserWallet
import com.example.ui.components.AdminBarChartCard
import com.example.ui.components.AdminChartBar
import com.example.ui.components.AdminKpiTile
import com.example.ui.components.AdminPaginationBar
import com.example.ui.components.AdminRoleRestrictedCard
import com.example.ui.components.AdminSearchBox
import com.example.ui.components.AdminSectionHeader
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet
import com.example.util.AerovantTelemetry

private const val CATALOG_PAGE_SIZE = 10

// =========================================================================
// SECTION 8: AI TOOLS MANAGEMENT
// =========================================================================
@Composable
fun AdminSectionAiTools(
    platformConfig: PlatformAdminConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onToggleCoreTool: (toolId: String, toolName: String, disable: Boolean) -> Unit,
    onToggleSecurityTool: (toolId: String, toolName: String, disable: Boolean) -> Unit = { _, _, _ -> }
) {
    val colorScheme = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }
    var showSecuritySuite by remember { mutableStateOf(false) }

    val allCoreTools = remember { ToolRegistry.allTools }
    val allSecurityTools = remember { SecurityToolRegistry.allTools }
    val disabledCoreSet = remember(platformConfig.disabledCoreToolIds) { platformConfig.disabledCoreToolIds.toSet() }
    val disabledSecSet = remember(platformConfig.disabledSecurityToolIds) { platformConfig.disabledSecurityToolIds.toSet() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 8,
            title = "AI Tools Management",
            subtitle = "Enable, disable, or audit ${allCoreTools.size} Core & ${allSecurityTools.size} Security AI tools with live Firestore overrides.",
            badge = if (showSecuritySuite) "${allSecurityTools.size - disabledSecSet.size} Sec Live" else "${allCoreTools.size - disabledCoreSet.size} Core Live"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showSecuritySuite,
                onClick = { showSecuritySuite = false; page = 0 },
                label = { Text("Core AI (${allCoreTools.size})", fontSize = 12.sp) }
            )
            FilterChip(
                selected = showSecuritySuite,
                onClick = { showSecuritySuite = true; page = 0 },
                label = { Text("Security AI (${allSecurityTools.size})", fontSize = 12.sp) }
            )
        }

        if (!showSecuritySuite) {
            val filtered = remember(allCoreTools, search) {
                val q = search.trim()
                if (q.isBlank()) allCoreTools else allCoreTools.filter { it.name.contains(q, true) || it.category.displayName.contains(q, true) }
            }
            val paged = remember(filtered, page) {
                val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / CATALOG_PAGE_SIZE)
                filtered.drop(safePage * CATALOG_PAGE_SIZE).take(CATALOG_PAGE_SIZE)
            }
            AdminSearchBox(value = search, onValueChange = { search = it; page = 0 }, placeholder = "Search core AI tools...", testTag = "admin_core_tools_search")
            AdminPaginationBar(currentPage = page, totalItems = filtered.size, pageSize = CATALOG_PAGE_SIZE, onPageChange = { page = it })

            paged.forEach { tool ->
                val isEnabled = tool.id !in disabledCoreSet
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tool.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                            Text("${tool.category.displayName} • ${tool.creditCost} Credits • ${if (isEnabled) "LIVE" else "DISABLED"}", color = if (isEnabled) AerovantEmerald else AerovantRose, fontSize = 11.sp)
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { enableNow ->
                                onRequestConfirm(
                                    PendingSensitiveAction(
                                        title = if (enableNow) "Enable AI Tool" else "Disable AI Tool",
                                        description = "${if (enableNow) "Re-enable" else "Disable"} '${tool.name}' across the application?",
                                        confirmLabel = if (enableNow) "Enable" else "Disable",
                                        isDestructive = !enableNow,
                                        onConfirm = { onToggleCoreTool(tool.id, tool.name, !enableNow) }
                                    )
                                )
                            }
                        )
                    }
                }
            }
        } else {
            val filteredSec = remember(allSecurityTools, search) {
                val q = search.trim()
                if (q.isBlank()) allSecurityTools else allSecurityTools.filter { it.name.contains(q, true) || it.category.displayName.contains(q, true) }
            }
            val pagedSec = remember(filteredSec, page) {
                val safePage = page.coerceIn(0, ((filteredSec.size - 1).coerceAtLeast(0)) / CATALOG_PAGE_SIZE)
                filteredSec.drop(safePage * CATALOG_PAGE_SIZE).take(CATALOG_PAGE_SIZE)
            }
            AdminSearchBox(value = search, onValueChange = { search = it; page = 0 }, placeholder = "Search 100 Security AI tools...", testTag = "admin_security_tools_search")
            AdminPaginationBar(currentPage = page, totalItems = filteredSec.size, pageSize = CATALOG_PAGE_SIZE, onPageChange = { page = it })

            pagedSec.forEach { tool ->
                val isEnabled = tool.id !in disabledSecSet
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tool.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                            Text("${tool.category.shortLabel} • ${tool.executionMode.label} • ${if (isEnabled) "LIVE" else "DISABLED"}", color = if (isEnabled) AerovantEmerald else AerovantRose, fontSize = 11.sp)
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { enableNow ->
                                onRequestConfirm(
                                    PendingSensitiveAction(
                                        title = if (enableNow) "Enable Security Tool" else "Disable Security Tool",
                                        description = "${if (enableNow) "Enable" else "Disable"} '${tool.name}' in Security AI Suite?",
                                        confirmLabel = if (enableNow) "Enable" else "Disable",
                                        isDestructive = !enableNow,
                                        onConfirm = { onToggleSecurityTool(tool.id, tool.name, !enableNow) }
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION 9: COMING SOON TOOLS MANAGEMENT (120 Tools)
// =========================================================================
@Composable
fun AdminSectionComingSoonTools(
    platformConfig: PlatformAdminConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onUpdateToolStatus: (toolId: String, toolName: String, ToolLifecycleStatus) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }
    val allRoadmap = remember { ComingSoonCatalog.allTools }

    val filtered = remember(allRoadmap, search) {
        val q = search.trim()
        if (q.isBlank()) allRoadmap else allRoadmap.filter { it.name.contains(q, true) || it.category.displayName.contains(q, true) }
    }
    val paged = remember(filtered, page) {
        val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / CATALOG_PAGE_SIZE)
        filtered.drop(safePage * CATALOG_PAGE_SIZE).take(CATALOG_PAGE_SIZE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 9,
            title = "Coming Soon Tools Management",
            subtitle = "Control 2027 roadmap lifecycle statuses for all ${allRoadmap.size} planned tools.",
            badge = "${allRoadmap.size} Planned"
        )
        AdminSearchBox(value = search, onValueChange = { search = it; page = 0 }, placeholder = "Search 120 Coming Soon tools...", testTag = "admin_coming_soon_search")
        AdminPaginationBar(currentPage = page, totalItems = filtered.size, pageSize = CATALOG_PAGE_SIZE, onPageChange = { page = it })

        paged.forEach { tool ->
            val currentStatus = ToolLifecycleStatus.fromId(platformConfig.toolStatusOverrides[tool.id] ?: tool.status.id)
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tool.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Text(currentStatus.label, color = AerovantAmber, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Text("${tool.category.displayName} • Target Year: ${tool.plannedLaunchYear}", color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ToolLifecycleStatus.COMING_SOON,
                            ToolLifecycleStatus.BETA,
                            ToolLifecycleStatus.WORKING,
                            ToolLifecycleStatus.MAINTENANCE,
                            ToolLifecycleStatus.DISABLED
                        ).forEach { status ->
                            FilterChip(
                                selected = currentStatus == status,
                                onClick = {
                                    onRequestConfirm(
                                        PendingSensitiveAction(
                                            title = "Update Roadmap Status",
                                            description = "Change '${tool.name}' status from ${currentStatus.label} to ${status.label}?",
                                            confirmLabel = "Set ${status.label}",
                                            onConfirm = { onUpdateToolStatus(tool.id, tool.name, status) }
                                        )
                                    )
                                },
                                label = { Text(status.label, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION 10: STUDENT ZONE MANAGEMENT (55 Tools)
// =========================================================================
@Composable
fun AdminSectionStudentZone(
    platformConfig: PlatformAdminConfig,
    studentCostOverrides: Map<String, Int>,
    onUpdateStudentToolCost: (toolId: String, newCost: Int) -> Unit,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onToggleStudentTool: (toolId: String, toolName: String, disable: Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }
    val allStudentTools = remember { StudentToolRegistry.allTools }
    val disabledSet = remember(platformConfig.disabledStudentToolIds) { platformConfig.disabledStudentToolIds.toSet() }

    val filtered = remember(search) {
        if (search.isBlank()) allStudentTools else StudentToolRegistry.searchTools(search)
    }
    val paged = remember(filtered, page) {
        val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / CATALOG_PAGE_SIZE)
        filtered.drop(safePage * CATALOG_PAGE_SIZE).take(CATALOG_PAGE_SIZE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 10,
            title = "Student Zone Management",
            subtitle = "Configure credit pricing and availability for all ${allStudentTools.size} Student Zone AI tools.",
            badge = "${allStudentTools.size - disabledSet.size}/${allStudentTools.size} Active"
        )
        AdminSearchBox(value = search, onValueChange = { search = it; page = 0 }, placeholder = "Search ${allStudentTools.size} Student Zone tools...", testTag = "admin_student_zone_search")
        AdminPaginationBar(currentPage = page, totalItems = filtered.size, pageSize = CATALOG_PAGE_SIZE, onPageChange = { page = it })

        paged.forEach { tool ->
            val currentCost = studentCostOverrides[tool.id] ?: tool.defaultCreditCost
            val isEnabled = tool.id !in disabledSet
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tool.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                        Text("${tool.category.shortLabel} • Cost: $currentCost Cr", color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onUpdateStudentToolCost(tool.id, (currentCost - 1).coerceAtLeast(0)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease credit cost", tint = AerovantAmber, modifier = Modifier.size(18.dp))
                        }
                        Text("$currentCost", fontWeight = FontWeight.Bold, color = colorScheme.onSurface, fontSize = 12.sp)
                        IconButton(
                            onClick = { onUpdateStudentToolCost(tool.id, (currentCost + 1).coerceAtMost(50)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase credit cost", tint = AerovantEmerald, modifier = Modifier.size(18.dp))
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { enableNow ->
                                onRequestConfirm(
                                    PendingSensitiveAction(
                                        title = if (enableNow) "Enable Student Tool" else "Disable Student Tool",
                                        description = "${if (enableNow) "Enable" else "Disable"} '${tool.name}' in Student Zone?",
                                        confirmLabel = if (enableNow) "Enable" else "Disable",
                                        isDestructive = !enableNow,
                                        onConfirm = { onToggleStudentTool(tool.id, tool.name, !enableNow) }
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION 11: THEME STORE MANAGEMENT (108+ Themes)
// =========================================================================
@Composable
fun AdminSectionThemeStore(
    platformConfig: PlatformAdminConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onToggleTheme: (themeId: String, themeName: String, disable: Boolean) -> Unit,
    onToggleCustomStudio: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var collectionFilter by remember { mutableStateOf<AerovantThemeCollection?>(null) }
    var page by remember { mutableIntStateOf(0) }
    val allThemes = remember { AerovantThemeCatalog.allThemes }
    val disabledSet = remember(platformConfig.disabledThemeIds) { platformConfig.disabledThemeIds.toSet() }

    val filtered = remember(allThemes, search, collectionFilter) {
        val q = search.trim()
        allThemes.filter { t ->
            val matchCol = collectionFilter == null || t.collection == collectionFilter
            val matchQ = q.isBlank() || t.displayName.contains(q, true) || t.collection.displayName.contains(q, true)
            matchCol && matchQ
        }
    }
    val paged = remember(filtered, page) {
        val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / CATALOG_PAGE_SIZE)
        filtered.drop(safePage * CATALOG_PAGE_SIZE).take(CATALOG_PAGE_SIZE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 11,
            title = "Theme Store Management",
            subtitle = "Manage all ${allThemes.size} themes across collections and Ultra Custom Theme Studio availability.",
            badge = "${allThemes.size - disabledSet.size} Published"
        )

        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.4f))) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ultra Custom Theme Studio", fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                    Text("Enable live custom theme creation for Ultra, Ultra Pro & Owner accounts.", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = platformConfig.customThemeStudioEnabled,
                    onCheckedChange = { enableNow ->
                        onRequestConfirm(
                            PendingSensitiveAction(
                                title = "Update Custom Theme Studio",
                                description = "${if (enableNow) "Enable" else "Disable"} Ultra Custom Theme Studio globally?",
                                confirmLabel = if (enableNow) "Enable" else "Disable",
                                onConfirm = { onToggleCustomStudio(enableNow) }
                            )
                        )
                    }
                )
            }
        }

        AdminSearchBox(value = search, onValueChange = { search = it; page = 0 }, placeholder = "Search 108+ themes...", testTag = "admin_themes_search")

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = collectionFilter == null, onClick = { collectionFilter = null; page = 0 }, label = { Text("All", fontSize = 10.sp) })
            AerovantThemeCollection.entries.forEach { col ->
                FilterChip(
                    selected = collectionFilter == col,
                    onClick = { collectionFilter = col; page = 0 },
                    label = { Text(col.displayName, fontSize = 10.sp) }
                )
            }
        }

        AdminPaginationBar(currentPage = page, totalItems = filtered.size, pageSize = CATALOG_PAGE_SIZE, onPageChange = { page = it })

        paged.forEach { theme ->
            val isEnabled = theme.id !in disabledSet
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(theme.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                        val tierLabel = when {
                            theme.isCustom -> "Ultra Custom"
                            theme.isPremium -> "Premium"
                            else -> "Free"
                        }
                        Text("${theme.collection.displayName} • $tierLabel", color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { enableNow ->
                            onRequestConfirm(
                                PendingSensitiveAction(
                                    title = if (enableNow) "Publish Theme" else "Hide Theme",
                                    description = "${if (enableNow) "Publish" else "Hide"} '${theme.displayName}' in the Theme Store?",
                                    confirmLabel = if (enableNow) "Publish" else "Hide",
                                    onConfirm = { onToggleTheme(theme.id, theme.displayName, !enableNow) }
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

// =========================================================================
// SECTION 12: APP ICON STORE MANAGEMENT (50 Icons)
// =========================================================================
@Composable
fun AdminSectionIconStore(
    platformConfig: PlatformAdminConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onToggleIcon: (iconId: String, iconName: String, disable: Boolean) -> Unit,
    onToggleIconStoreGlobal: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }
    val allIcons = remember { AppIconCatalog.allIcons }
    val disabledSet = remember(platformConfig.disabledIconIds) { platformConfig.disabledIconIds.toSet() }

    val filtered = remember(allIcons, search) {
        val q = search.trim()
        if (q.isBlank()) allIcons else allIcons.filter { it.name.contains(q, true) || it.category.displayName.contains(q, true) }
    }
    val paged = remember(filtered, page) {
        val safePage = page.coerceIn(0, ((filtered.size - 1).coerceAtLeast(0)) / CATALOG_PAGE_SIZE)
        filtered.drop(safePage * CATALOG_PAGE_SIZE).take(CATALOG_PAGE_SIZE)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 12,
            title = "App Icon Store Management",
            subtitle = "Manage all 50 premium app icons (₹9–₹50), custom icon design & global Icon Store visibility.",
            badge = "${allIcons.size - disabledSet.size}/50 Live"
        )

        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.4f))) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("App Icon Store Active", fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                    Text("Enable or pause Icon Store purchases and preview catalog globally.", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = platformConfig.iconStoreEnabled,
                    onCheckedChange = { enableNow ->
                        onRequestConfirm(
                            PendingSensitiveAction(
                                title = "Update App Icon Store Availability",
                                description = "${if (enableNow) "Enable" else "Pause"} the App Icon Store for all users?",
                                confirmLabel = if (enableNow) "Enable Store" else "Pause Store",
                                onConfirm = { onToggleIconStoreGlobal(enableNow) }
                            )
                        )
                    }
                )
            }
        }

        AdminSearchBox(value = search, onValueChange = { search = it; page = 0 }, placeholder = "Search 50 app icons...", testTag = "admin_icons_search")
        AdminPaginationBar(currentPage = page, totalItems = filtered.size, pageSize = CATALOG_PAGE_SIZE, onPageChange = { page = it })

        paged.forEach { icon ->
            val isEnabled = icon.id !in disabledSet
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("#${icon.number} ${icon.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                        Text("${icon.category.displayName} • Price: ₹${icon.priceInr}", color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { enableNow ->
                            onRequestConfirm(
                                PendingSensitiveAction(
                                    title = if (enableNow) "Enable App Icon" else "Disable App Icon",
                                    description = "${if (enableNow) "Publish" else "Hide"} '${icon.name}' (₹${icon.priceInr}) in Icon Store?",
                                    confirmLabel = if (enableNow) "Enable" else "Hide",
                                    onConfirm = { onToggleIcon(icon.id, icon.name, !enableNow) }
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

// =========================================================================
// SECTION 13: AI API PROVIDER MANAGEMENT (Owner Master Exclusive)
// =========================================================================
@Composable
fun AdminSectionAiProviders(
    adminRole: AdminRole,
    platformConfig: PlatformAdminConfig,
    onRequestConfirm: (PendingSensitiveAction) -> Unit,
    onToggleProvider: (providerId: String, providerName: String, disable: Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    if (!adminRole.canManageRolesAndOwnerSettings()) {
        AdminRoleRestrictedCard(requiredRoleLabel = "Owner Master", sectionTitle = "AI API Provider Management")
        return
    }
    val disabledSet = remember(platformConfig.disabledProviderIds) { platformConfig.disabledProviderIds.toSet() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AdminSectionHeader(
            sectionNumber = 13,
            title = "AI API Provider Management",
            subtitle = "Manage server-side routing across all 10 AI providers. API keys stay strictly in backend Secret Manager.",
            badge = "${AiProviderRegistry.allProviders.size - disabledSet.size}/10 Enabled"
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AerovantEmerald.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.4f))
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = AerovantEmerald)
                Text(
                    text = "Zero-Secret APK Guarantee: All provider API keys are stored exclusively in server-side Cloud Functions Secret Manager. Never embedded in client APK.",
                    style = MaterialTheme.typography.labelSmall,
                    color = AerovantEmerald
                )
            }
        }

        AiProviderRegistry.allProviders.forEach { provider ->
            val isEnabled = provider.id !in disabledSet
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(provider.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                        Text(
                            text = "Capabilities: ${provider.capabilities.joinToString { it.label }}",
                            color = colorScheme.primary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "Env Secret: ${provider.serverEnvKeyName} (Server-Only)",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { enableNow ->
                            onRequestConfirm(
                                PendingSensitiveAction(
                                    title = if (enableNow) "Enable AI Provider" else "Disable AI Provider",
                                    description = "${if (enableNow) "Enable" else "Disable"} backend routing for ${provider.displayName}?",
                                    confirmLabel = if (enableNow) "Enable" else "Disable",
                                    isDestructive = !enableNow,
                                    onConfirm = { onToggleProvider(provider.id, provider.displayName, !enableNow) }
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

// =========================================================================
// SECTION 14: API USAGE & COST ANALYTICS
// =========================================================================
@Composable
fun AdminSectionApiUsageAndCost(
    users: List<UserWallet>,
    platformConfig: PlatformAdminConfig
) {
    val colorScheme = MaterialTheme.colorScheme
    val telemetryEvents = remember { AerovantTelemetry.recentEvents() }
    val totalCreditsSpent = remember(users) { users.sumOf { it.lifetimeCreditsSpent.toLong() } }
    val totalCreditsEarned = remember(users) { users.sumOf { it.lifetimeCreditsEarned.toLong() } }
    val enabledProviders = AiProviderRegistry.allProviders.size - platformConfig.disabledProviderIds.size
    val apiErrors = remember(telemetryEvents) { telemetryEvents.count { it.type.contains("ERROR", true) || it.type.contains("API", true) } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AdminSectionHeader(
            sectionNumber = 14,
            title = "API Usage & Cost Analytics",
            subtitle = "Aggregate credit consumption, active provider routing coverage, and runtime error telemetry.",
            badge = "$enabledProviders Providers"
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminKpiTile("Credits Spent", "$totalCreditsSpent", AerovantViolet, "Lifetime AI usage", Modifier.weight(1f))
            AdminKpiTile("Credits Earned", "$totalCreditsEarned", AerovantEmerald, "Rewards & plans", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AdminKpiTile("Active Routes", "$enabledProviders/10", AerovantCyan, "Server Secret Mgr", Modifier.weight(1f))
            AdminKpiTile("Session Errors", "$apiErrors", if (apiErrors == 0) AerovantEmerald else AerovantRose, "Telemetry monitor", Modifier.weight(1f))
        }

        AdminBarChartCard(
            title = "Credit Economy & Usage Balance",
            subtitle = "Live Firestore aggregate across ${users.size} user wallets",
            bars = listOf(
                AdminChartBar("Earned", totalCreditsEarned.toFloat(), "$totalCreditsEarned", AerovantEmerald),
                AdminChartBar("Spent", totalCreditsSpent.toFloat(), "$totalCreditsSpent", AerovantViolet),
                AdminChartBar("Balance", users.filter { !it.isOwner }.sumOf { it.creditsBalance.toLong() }.toFloat(), "${users.filter { !it.isOwner }.sumOf { it.creditsBalance.toLong() }}", AerovantCyan)
            )
        )

        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = colorScheme.surface), border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("RUNTIME TELEMETRY STREAM (${telemetryEvents.size})", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary, fontWeight = FontWeight.Bold)
                if (telemetryEvents.isEmpty()) {
                    Text("Zero API or runtime errors recorded in the current session.", color = AerovantEmerald, fontSize = 12.sp)
                } else {
                    telemetryEvents.take(12).forEach { ev ->
                        Text("[${ev.type}] ${ev.tag}: ${ev.message}", color = colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
