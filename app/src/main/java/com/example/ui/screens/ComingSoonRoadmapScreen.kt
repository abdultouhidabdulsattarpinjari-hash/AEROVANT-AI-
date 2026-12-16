package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone
import com.example.model.AiProviderRegistry
import com.example.model.ComingSoonCatalog
import com.example.model.ComingSoonCategory
import com.example.model.OfficialLaunchSchedule2027
import com.example.model.PlatformAdminConfig
import com.example.model.ToolLifecycleStatus
import com.example.ui.components.AnimatedRollingMetricText
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantViolet

/**
 * 120 New Coming Soon Tools (12 Categories × 10 Tools) & Official 2027 Product Launch Schedule.
 * Target Public Google Play Store Launch: 2 December 2027.
 * Strictly marks unbuilt tools as COMING SOON (never false "Working" status).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComingSoonRoadmapScreen(
    platformConfig: PlatformAdminConfig,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf<ComingSoonCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showProvidersTab by remember { mutableStateOf(false) }

    val filteredTools = remember(selectedCategory, searchQuery) {
        val base = if (selectedCategory == null) {
            ComingSoonCatalog.allTools
        } else {
            ComingSoonCatalog.byCategory(selectedCategory!!)
        }
        val q = searchQuery.trim()
        if (q.isBlank()) base else base.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.summary.contains(q, ignoreCase = true) ||
                it.category.displayName.contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = AerovantDeepNavy,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "2027 Launch Roadmap & Coming Soon",
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            "120 Upcoming Tools • Target Launch: ${platformConfig.officialLaunchDate}",
                            color = AerovantCyan,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("roadmap_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AerovantTextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AerovantNavyCard)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("coming_soon_roadmap_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Official 2 December 2027 Hero Schedule Card with Live Animated Launch Countdown
            item {
                val launchTargetMillis = remember {
                    Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        set(2027, Calendar.DECEMBER, 2, 0, 0, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }
                var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(1000L)
                        nowMillis = System.currentTimeMillis()
                    }
                }
                val diffMs = (launchTargetMillis - nowMillis).coerceAtLeast(0L)
                val days = (diffMs / (1000L * 60L * 60L * 24L)).toString()
                val hours = ((diffMs / (1000L * 60L * 60L)) % 24L).toString().padStart(2, '0')
                val minutes = ((diffMs / (1000L * 60L)) % 60L).toString().padStart(2, '0')
                val seconds = ((diffMs / 1000L) % 60L).toString().padStart(2, '0')

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(AerovantElectricBlue, AerovantViolet)))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "OFFICIAL PUBLIC PLAY STORE LAUNCH",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = platformConfig.officialLaunchDate.ifBlank { OfficialLaunchSchedule2027.OFFICIAL_PUBLIC_LAUNCH_DATE },
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hero_launch_countdown_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroCountdownUnitTile(
                                value = days,
                                label = "Days",
                                modifier = Modifier.weight(1f)
                            )
                            HeroCountdownUnitTile(
                                value = hours,
                                label = "Hours",
                                modifier = Modifier.weight(1f)
                            )
                            HeroCountdownUnitTile(
                                value = minutes,
                                label = "Minutes",
                                modifier = Modifier.weight(1f)
                            )
                            HeroCountdownUnitTile(
                                value = seconds,
                                label = "Seconds",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = platformConfig.comingSoonAnnouncement,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Launch Year: ${platformConfig.officialLaunchYear} • Beta Target: ${platformConfig.betaReleaseDate} • Subject to Google Play review & approval.",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // 7-Step 2027 Development Timeline
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "2027 Development Timeline",
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        OfficialLaunchSchedule2027.timeline.forEach { phase ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${phase.step}. ${phase.window}",
                                    color = if (phase.step == 7) AerovantCyan else AerovantElectricBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(0.42f)
                                )
                                Text(
                                    phase.milestone,
                                    color = AerovantTextPrimary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(0.58f)
                                )
                            }
                        }
                    }
                }
            }

            // Toggle between 120 Coming Soon Tools vs 10 AI Providers Capability Matrix
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showProvidersTab,
                        onClick = { showProvidersTab = false },
                        label = { AnimatedRollingMetricText(text = "120 Coming Soon Tools") }
                    )
                    FilterChip(
                        selected = showProvidersTab,
                        onClick = { showProvidersTab = true },
                        label = { AnimatedRollingMetricText(text = "10 AI Provider Adapters") }
                    )
                }
            }

            if (showProvidersTab) {
                items(AiProviderRegistry.allProviders, key = { it.id }) { provider ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(provider.displayName, color = AerovantTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Surface(
                                    color = AerovantElectricBlue.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        provider.capabilities.joinToString(" • ") { it.name },
                                        color = AerovantCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(provider.routingRole, color = AerovantTextPrimary, fontSize = 12.sp)
                            Text(
                                "Server Secret: ${provider.serverEnvKeyName} • ${provider.notes}",
                                color = AerovantTextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            } else {
                // Search & 12-Category Filter
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search 120 planned 2027 tools...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coming_soon_search_input")
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { AnimatedRollingMetricText(text = "All 120") }
                        )
                        ComingSoonCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { AnimatedRollingMetricText(text = "${cat.displayName} (10)") }
                            )
                        }
                    }
                }

                items(filteredTools, key = { it.id }) { tool ->
                    val status = ComingSoonCatalog.effectiveStatus(tool, platformConfig.toolStatusOverrides)
                    val badgeColor = when (status) {
                        ToolLifecycleStatus.WORKING -> Color(0xFF10B981)
                        ToolLifecycleStatus.BETA -> AerovantCyan
                        ToolLifecycleStatus.COMING_SOON -> Color(0xFFF59E0B)
                        ToolLifecycleStatus.MAINTENANCE -> Color(0xFFEF4444)
                        ToolLifecycleStatus.DISABLED -> AerovantTextMuted
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AerovantNavySurface, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    tool.name,
                                    color = AerovantTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = badgeColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (status == ToolLifecycleStatus.WORKING) Icons.Default.Verified else Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = badgeColor,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "${status.label.uppercase()} • ${tool.plannedLaunchYear}",
                                            color = badgeColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(tool.summary, color = AerovantTextMuted, fontSize = 12.sp)
                            Text(
                                "${tool.category.displayName} • Requires ${tool.requiredCapability.label} API",
                                color = AerovantCyan.copy(alpha = 0.85f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCountdownUnitTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.24f),
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
            .testTag("hero_countdown_${label.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clipToBounds()
            ) {
                value.forEachIndexed { idx, digitChar ->
                    AnimatedContent(
                        targetState = digitChar,
                        transitionSpec = {
                            (slideInVertically(
                                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                            ) { fullHeight -> (fullHeight * 0.65f).toInt() } +
                                fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))) togetherWith
                                (slideOutVertically(
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                ) { fullHeight -> -(fullHeight * 0.65f).toInt() } +
                                    fadeOut(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))) using
                                SizeTransform(clip = true)
                        },
                        label = "hero_countdown_${label}_digit_$idx"
                    ) { ch ->
                        Text(
                            text = ch.toString(),
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

