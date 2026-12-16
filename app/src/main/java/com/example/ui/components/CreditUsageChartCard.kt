package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CreditTransaction
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class UsageTimeRange(val label: String, val days: Int) {
    DAYS_7("7D", 7),
    DAYS_14("14D", 14),
    DAYS_30("30D", 30)
}

enum class UsageMetricMode(val label: String) {
    COMBINED("Both"),
    CREDITS("Credits"),
    TOKENS("Tokens")
}

data class DailyUsagePoint(
    val dateKey: String,
    val shortLabel: String,
    val creditsSpent: Long,
    val creditsEarned: Long,
    val estimatedTokens: Long,
    val runCount: Int
)

data class UsageCategorySlice(
    val label: String,
    val creditsSpent: Long,
    val estimatedTokens: Long,
    val shareFraction: Float,
    val accentColor: Color
)

object CreditUsageAnalytics {
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun estimateTokensForTransaction(tx: CreditTransaction): Long {
        if (tx.type != "TOOL_EXECUTION" && tx.amount >= 0L) return 0L
        val spentCredits = abs(tx.amount)
        val tokensPerCredit = when {
            tx.toolId.contains("video", ignoreCase = true) -> 450L
            tx.toolId.contains("flux", ignoreCase = true) ||
                tx.toolId.contains("thumbnail", ignoreCase = true) ||
                tx.toolId.contains("logo", ignoreCase = true) -> 320L
            else -> 600L
        }
        return spentCredits * tokensPerCredit
    }

    fun categorizeTool(toolId: String): String = when {
        toolId.contains("video", ignoreCase = true) -> "Video Studio (Wan)"
        toolId.contains("flux", ignoreCase = true) ||
            toolId.contains("thumbnail", ignoreCase = true) ||
            toolId.contains("logo", ignoreCase = true) -> "4K Visual Studio (FLUX)"
        else -> "AI Scripts & Tools (Gemini)"
    }

    fun buildDailyUsageSeries(
        transactions: List<CreditTransaction>,
        range: UsageTimeRange,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DailyUsagePoint> {
        val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFormat = SimpleDateFormat("MMM d", Locale.US)

        val endCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val dayKeys = (range.days - 1 downTo 0).map { daysAgo ->
            val date = Date(endCal.timeInMillis - daysAgo * DAY_MS)
            dayKeyFormat.format(date) to labelFormat.format(date)
        }

        val spentByDay = mutableMapOf<String, Long>()
        val earnedByDay = mutableMapOf<String, Long>()
        val tokensByDay = mutableMapOf<String, Long>()
        val runsByDay = mutableMapOf<String, Int>()

        val validKeys = dayKeys.map { it.first }.toSet()

        transactions.forEach { tx ->
            val tsMillis = tx.createdAt?.toDate()?.time ?: nowMillis
            val key = dayKeyFormat.format(Date(tsMillis))
            if (key in validKeys) {
                if (tx.amount < 0L || tx.type == "TOOL_EXECUTION") {
                    val spent = abs(tx.amount)
                    spentByDay[key] = (spentByDay[key] ?: 0L) + spent
                    tokensByDay[key] = (tokensByDay[key] ?: 0L) + estimateTokensForTransaction(tx)
                    runsByDay[key] = (runsByDay[key] ?: 0) + 1
                } else if (tx.amount > 0L) {
                    earnedByDay[key] = (earnedByDay[key] ?: 0L) + tx.amount
                }
            }
        }

        return dayKeys.map { (key, label) ->
            DailyUsagePoint(
                dateKey = key,
                shortLabel = label,
                creditsSpent = spentByDay[key] ?: 0L,
                creditsEarned = earnedByDay[key] ?: 0L,
                estimatedTokens = tokensByDay[key] ?: 0L,
                runCount = runsByDay[key] ?: 0
            )
        }
    }

    fun buildUsageBreakdown(
        transactions: List<CreditTransaction>,
        range: UsageTimeRange,
        nowMillis: Long = System.currentTimeMillis()
    ): List<UsageCategorySlice> {
        val cutoffMillis = nowMillis - range.days * DAY_MS
        val executionTxs = transactions.filter { tx ->
            val ts = tx.createdAt?.toDate()?.time ?: nowMillis
            (tx.amount < 0L || tx.type == "TOOL_EXECUTION") && ts >= cutoffMillis
        }

        if (executionTxs.isEmpty()) return emptyList()

        val grouped = executionTxs.groupBy { categorizeTool(it.toolId) }
        val totalCredits = executionTxs.sumOf { abs(it.amount) }.coerceAtLeast(1L)

        val colorMap = mapOf(
            "Video Studio (Wan)" to AerovantCyan,
            "4K Visual Studio (FLUX)" to AerovantViolet,
            "AI Scripts & Tools (Gemini)" to AerovantAmber
        )

        return grouped.entries
            .map { (label, txs) ->
                val credits = txs.sumOf { abs(it.amount) }
                val tokens = txs.sumOf { estimateTokensForTransaction(it) }
                UsageCategorySlice(
                    label = label,
                    creditsSpent = credits,
                    estimatedTokens = tokens,
                    shareFraction = credits.toFloat() / totalCredits.toFloat(),
                    accentColor = colorMap[label] ?: AerovantElectricBlue
                )
            }
            .sortedByDescending { it.creditsSpent }
    }

    fun formatCompactNumber(value: Long): String = when {
        value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
        value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
        else -> value.toString()
    }
}

@Composable
fun CreditUsageChartCard(
    transactions: List<CreditTransaction>,
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf(UsageTimeRange.DAYS_7) }
    var selectedMetric by remember { mutableStateOf(UsageMetricMode.COMBINED) }

    val dailySeries = remember(transactions, selectedRange) {
        CreditUsageAnalytics.buildDailyUsageSeries(transactions, selectedRange)
    }
    val breakdownSlices = remember(transactions, selectedRange) {
        CreditUsageAnalytics.buildUsageBreakdown(transactions, selectedRange)
    }

    val totalCreditsSpent = remember(dailySeries) { dailySeries.sumOf { it.creditsSpent } }
    val totalTokensUsed = remember(dailySeries) { dailySeries.sumOf { it.estimatedTokens } }
    val totalRuns = remember(dailySeries) { dailySeries.sumOf { it.runCount } }
    val hasUsageData = totalCreditsSpent > 0L || totalTokensUsed > 0L

    var selectedIndex by remember(dailySeries) {
        val lastActiveIdx = dailySeries.indexOfLast { it.creditsSpent > 0L || it.creditsEarned > 0L }
        mutableIntStateOf(if (lastActiveIdx >= 0) lastActiveIdx else (dailySeries.size - 1).coerceAtLeast(0))
    }
    var showFloatingTooltip by remember(dailySeries) { mutableStateOf(true) }

    // Smooth card entrance animation
    var cardEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { cardEntered = true }

    val cardAlpha by animateFloatAsState(
        targetValue = if (cardEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "usage_card_alpha"
    )
    val cardOffsetY by animateFloatAsState(
        targetValue = if (cardEntered) 0f else 28f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessLow),
        label = "usage_card_slide"
    )

    // Real Recharts-style curve sweep + vertical rise animations
    val sweepAnim = remember { Animatable(0f) }
    val riseAnim = remember { Animatable(0f) }

    LaunchedEffect(selectedRange, selectedMetric, hasUsageData) {
        sweepAnim.snapTo(0f)
        riseAnim.snapTo(0f)
        if (hasUsageData) {
            coroutineScope {
                launch {
                    sweepAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    riseAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow)
                    )
                }
            }
        }
    }

    val activePoint = dailySeries.getOrNull(selectedIndex.coerceIn(0, (dailySeries.size - 1).coerceAtLeast(0)))

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = cardAlpha
                translationY = cardOffsetY
            }
            .testTag("studio_credit_usage_graph_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AerovantNavyCard),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(AerovantCyan.copy(alpha = 0.45f), AerovantViolet.copy(alpha = 0.45f))
            )
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = AerovantCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "STUDIO USAGE ANALYTICS",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantCyan,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Credit & Token Consumption",
                        style = MaterialTheme.typography.titleMedium,
                        color = AerovantTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Legend Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedMetric != UsageMetricMode.TOKENS) {
                        LegendDot(label = "Credits", color = AerovantCyan)
                    }
                    if (selectedMetric != UsageMetricMode.CREDITS) {
                        LegendDot(label = "Tokens", color = AerovantViolet)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Staggered KPI Summary Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UsageKpiTile(
                    label = "Credits Spent",
                    value = CreditUsageAnalytics.formatCompactNumber(totalCreditsSpent),
                    accent = AerovantCyan,
                    enterDelayMillis = 40L,
                    modifier = Modifier.weight(1f)
                )
                UsageKpiTile(
                    label = "Est. Tokens",
                    value = CreditUsageAnalytics.formatCompactNumber(totalTokensUsed),
                    accent = AerovantViolet,
                    enterDelayMillis = 110L,
                    modifier = Modifier.weight(1f)
                )
                UsageKpiTile(
                    label = "Studio Runs",
                    value = totalRuns.toString(),
                    accent = AerovantAmber,
                    enterDelayMillis = 180L,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Time Range & Metric Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UsageTimeRange.entries.forEach { range ->
                        FilterChip(
                            selected = (selectedRange == range),
                            onClick = {
                                selectedRange = range
                                showFloatingTooltip = true
                            },
                            modifier = Modifier.testTag("usage_range_${range.label.lowercase()}"),
                            label = { Text(range.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AerovantElectricBlue,
                                selectedLabelColor = Color.White,
                                containerColor = AerovantNavySurface,
                                labelColor = AerovantTextSecondary
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UsageMetricMode.entries.forEach { mode ->
                        FilterChip(
                            selected = (selectedMetric == mode),
                            onClick = {
                                selectedMetric = mode
                                showFloatingTooltip = true
                            },
                            modifier = Modifier.testTag("usage_metric_${mode.name.lowercase()}"),
                            label = { Text(mode.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AerovantViolet,
                                selectedLabelColor = Color.White,
                                containerColor = AerovantNavySurface,
                                labelColor = AerovantTextSecondary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Recharts-Inspired Smooth Area & Line Chart Surface with Floating Interactive Tooltip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AerovantNavySurface),
                contentAlignment = Alignment.Center
            ) {
                if (!hasUsageData) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = null,
                            tint = AerovantCyan.copy(alpha = 0.55f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No usage recorded in the last ${selectedRange.days} days",
                            style = MaterialTheme.typography.titleSmall,
                            color = AerovantTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Generate a cinematic video, FLUX.1 image, or Gemini script to visualize live credit & token trends here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AerovantTextMuted,
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp
                        )
                    }
                } else {
                    InteractiveUsageChartWithTooltip(
                        points = dailySeries,
                        metricMode = selectedMetric,
                        selectedIndex = selectedIndex,
                        sweepFraction = sweepAnim.value,
                        riseFraction = riseAnim.value,
                        showTooltip = showFloatingTooltip,
                        onSelectIndex = { idx ->
                            selectedIndex = idx
                            showFloatingTooltip = true
                        },
                        onTooltipToggle = {
                            showFloatingTooltip = !showFloatingTooltip
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // X-Axis Date Labels + Interactive Scrub Hint
            if (hasUsageData && dailySeries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                val labelIndices = remember(dailySeries) {
                    when {
                        dailySeries.size <= 7 -> dailySeries.indices.toList()
                        else -> listOf(0, dailySeries.size / 3, (dailySeries.size * 2) / 3, dailySeries.size - 1)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    labelIndices.forEach { idx ->
                        Text(
                            text = dailySeries[idx].shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == selectedIndex) AerovantCyan else AerovantTextMuted,
                            fontSize = 10.sp,
                            fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = AerovantTextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Tap or drag graph to inspect daily usage",
                            style = MaterialTheme.typography.labelSmall,
                            color = AerovantTextMuted,
                            fontSize = 10.sp
                        )
                    }

                    if (activePoint != null) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showFloatingTooltip = !showFloatingTooltip }
                                .testTag("chart_tooltip_toggle_chip"),
                            shape = RoundedCornerShape(8.dp),
                            color = AerovantNavySurface,
                            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = if (showFloatingTooltip) "${activePoint.shortLabel} • Hide tip" else "Show tip",
                                style = MaterialTheme.typography.labelSmall,
                                color = AerovantCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Animated Category Consumption Breakdown Bars
            if (breakdownSlices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "BREAKDOWN BY ENGINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = AerovantTextMuted,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                breakdownSlices.forEachIndexed { index, slice ->
                    AnimatedBreakdownRow(
                        slice = slice,
                        rangeKey = selectedRange,
                        staggerIndex = index
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedBreakdownRow(
    slice: UsageCategorySlice,
    rangeKey: UsageTimeRange,
    staggerIndex: Int
) {
    val fillAnim = remember { Animatable(0f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(rangeKey, slice.label, slice.shareFraction) {
        fillAnim.snapTo(0f)
        alphaAnim.snapTo(0f)
        delay(staggerIndex * 85L)
        coroutineScope {
            launch {
                alphaAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                )
            }
            launch {
                fillAnim.animateTo(
                    targetValue = slice.shareFraction.coerceIn(0.05f, 1f),
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessLow)
                )
            }
        }
    }

    val pct = (slice.shareFraction * 100f).roundToInt()
    Column(
        modifier = Modifier
            .padding(bottom = 10.dp)
            .graphicsLayer { alpha = alphaAnim.value }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(slice.accentColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = slice.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${slice.creditsSpent} cr • ${CreditUsageAnalytics.formatCompactNumber(slice.estimatedTokens)} tok ($pct%)",
                style = MaterialTheme.typography.labelSmall,
                color = AerovantTextSecondary,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(AerovantNavySurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillAnim.value.coerceIn(0.01f, 1f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(slice.accentColor, slice.accentColor.copy(alpha = 0.65f))
                        )
                    )
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AerovantTextSecondary,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun UsageKpiTile(
    label: String,
    value: String,
    accent: Color,
    enterDelayMillis: Long = 0L,
    modifier: Modifier = Modifier
) {
    val entranceAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (enterDelayMillis > 0L) delay(enterDelayMillis)
        entranceAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        )
    }

    Surface(
        modifier = modifier.graphicsLayer {
            alpha = entranceAnim.value
            translationY = (1f - entranceAnim.value) * 18f
        },
        shape = RoundedCornerShape(12.dp),
        color = AerovantNavySurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AerovantTextMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
