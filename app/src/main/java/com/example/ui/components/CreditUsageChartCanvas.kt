package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyBorder
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantTextSecondary
import com.example.ui.theme.AerovantViolet
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
internal fun InteractiveUsageChartWithTooltip(
    points: List<DailyUsagePoint>,
    metricMode: UsageMetricMode,
    selectedIndex: Int,
    sweepFraction: Float,
    riseFraction: Float,
    showTooltip: Boolean,
    onSelectIndex: (Int) -> Unit,
    onTooltipToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeIndex = selectedIndex.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val activePoint = points.getOrNull(safeIndex)
    val targetCursorFraction = if (points.size > 1) {
        safeIndex.toFloat() / (points.size - 1).toFloat()
    } else {
        0.5f
    }

    val animatedCursorFraction by animateFloatAsState(
        targetValue = targetCursorFraction,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chart_cursor_fraction"
    )

    val pulseTransition = rememberInfiniteTransition(label = "chart_dot_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chart_dot_pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chart_dot_pulse_alpha"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("usage_interactive_chart_container")
    ) {
        val density = LocalDensity.current
        val horizontalChartPadding = 12.dp
        val verticalChartPadding = 14.dp

        InteractiveAreaUsageChart(
            points = points,
            metricMode = metricMode,
            selectedIndex = safeIndex,
            animatedCursorFraction = animatedCursorFraction,
            sweepFraction = sweepFraction,
            riseFraction = riseFraction,
            pulseScale = pulseScale,
            pulseAlpha = pulseAlpha,
            onSelectIndex = onSelectIndex,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalChartPadding, vertical = verticalChartPadding)
        )

        if (activePoint != null) {
            val maxWidthPx = with(density) { maxWidth.toPx() }
            val padHPx = with(density) { horizontalChartPadding.toPx() }
            val innerWidthPx = (maxWidthPx - padHPx * 2f).coerceAtLeast(1f)
            val tooltipWidthDp = (maxWidth * 0.56f).coerceIn(150.dp, 184.dp)
            val tooltipWidthPx = with(density) { tooltipWidthDp.toPx() }
            val gapPx = with(density) { 10.dp.toPx() }
            val edgeMarginPx = with(density) { 6.dp.toPx() }

            val cursorXPx = padHPx + innerWidthPx * animatedCursorFraction
            val placeLeft = animatedCursorFraction > 0.52f
            val rawTargetTooltipX = if (placeLeft) {
                cursorXPx - tooltipWidthPx - gapPx
            } else {
                cursorXPx + gapPx
            }
            val clampedTargetTooltipX = rawTargetTooltipX.coerceIn(
                edgeMarginPx,
                (maxWidthPx - tooltipWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            )

            val animatedTooltipX by animateFloatAsState(
                targetValue = clampedTargetTooltipX,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "chart_tooltip_x"
            )
            val topOffsetPx = with(density) { 8.dp.toPx() }.roundToInt()

            AnimatedVisibility(
                visible = showTooltip && sweepFraction > 0.28f,
                enter = fadeIn(tween(durationMillis = 220)) + scaleIn(
                    initialScale = 0.90f,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                ),
                exit = fadeOut(tween(durationMillis = 150)) + scaleOut(targetScale = 0.94f),
                modifier = Modifier.offset {
                    IntOffset(
                        x = animatedTooltipX.roundToInt(),
                        y = topOffsetPx
                    )
                }
            ) {
                FloatingUsageTooltip(
                    point = activePoint,
                    metricMode = metricMode,
                    onClick = onTooltipToggle,
                    modifier = Modifier.width(tooltipWidthDp)
                )
            }
        }
    }
}

@Composable
private fun FloatingUsageTooltip(
    point: DailyUsagePoint,
    metricMode: UsageMetricMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val runLabel = "${point.runCount} ${if (point.runCount == 1) "run" else "runs"}"
    val accessibilitySummary = buildString {
        append("${point.shortLabel}, $runLabel, ")
        append("${point.creditsSpent} credits spent, ")
        append("${CreditUsageAnalytics.formatCompactNumber(point.estimatedTokens)} estimated tokens")
        if (point.creditsEarned > 0L) {
            append(", ${point.creditsEarned} credits earned")
        }
    }

    Surface(
        modifier = modifier
            .testTag("chart_floating_tooltip")
            .semantics { contentDescription = accessibilitySummary }
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = AerovantNavyCard.copy(alpha = 0.96f),
        shadowElevation = 8.dp,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(AerovantCyan.copy(alpha = 0.65f), AerovantViolet.copy(alpha = 0.65f))
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = point.shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = AerovantTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AerovantNavySurface
                ) {
                    Text(
                        text = runLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = AerovantTextSecondary,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.75.dp,
                color = AerovantNavyBorder.copy(alpha = 0.8f)
            )

            if (metricMode != UsageMetricMode.TOKENS) {
                TooltipMetricRow(
                    label = "Credits",
                    value = "${point.creditsSpent} cr",
                    accentColor = AerovantCyan
                )
            }
            if (metricMode != UsageMetricMode.CREDITS) {
                TooltipMetricRow(
                    label = "Tokens",
                    value = CreditUsageAnalytics.formatCompactNumber(point.estimatedTokens),
                    accentColor = AerovantViolet
                )
            }
            if (point.creditsEarned > 0L) {
                TooltipMetricRow(
                    label = "Earned",
                    value = "+${point.creditsEarned} cr",
                    accentColor = AerovantEmerald
                )
            }
        }
    }
}

@Composable
private fun TooltipMetricRow(
    label: String,
    value: String,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AerovantTextMuted,
                fontSize = 10.sp
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = accentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun InteractiveAreaUsageChart(
    points: List<DailyUsagePoint>,
    metricMode: UsageMetricMode,
    selectedIndex: Int,
    animatedCursorFraction: Float,
    sweepFraction: Float,
    riseFraction: Float,
    pulseScale: Float,
    pulseAlpha: Float,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxCredits = max(1L, points.maxOfOrNull { it.creditsSpent } ?: 1L)
    val maxTokens = max(1L, points.maxOfOrNull { it.estimatedTokens } ?: 1L)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }

    Canvas(
        modifier = modifier
            .testTag("usage_area_canvas")
            .pointerInput(points) {
                detectTapGestures { offset ->
                    if (points.size > 1 && size.width > 0) {
                        val step = size.width.toFloat() / (points.size - 1)
                        val idx = (offset.x / step).roundToInt().coerceIn(0, points.lastIndex)
                        onSelectIndex(idx)
                    } else if (points.size == 1) {
                        onSelectIndex(0)
                    }
                }
            }
            .pointerInput(points) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (points.size > 1 && size.width > 0) {
                        val step = size.width.toFloat() / (points.size - 1)
                        val idx = (change.position.x / step).roundToInt().coerceIn(0, points.lastIndex)
                        onSelectIndex(idx)
                    }
                }
            }
    ) {
        if (points.isEmpty()) return@Canvas

        val padTop = 10.dp.toPx()
        val padBottom = 10.dp.toPx()
        val chartHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
        val chartWidth = size.width.coerceAtLeast(1f)
        val stepX = if (points.size > 1) chartWidth / (points.size - 1) else chartWidth
        val clampedSweep = sweepFraction.coerceIn(0f, 1f)
        val clampedRise = riseFraction.coerceIn(0f, 1f)

        // 1. Recharts-style dashed horizontal Cartesian gridlines
        val gridLines = 4
        for (i in 0..gridLines) {
            val y = padTop + (chartHeight * i / gridLines)
            drawLine(
                color = AerovantNavyBorder.copy(alpha = 0.7f),
                start = Offset(0f, y),
                end = Offset(chartWidth, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )
        }

        fun buildOffsets(valueSelector: (DailyUsagePoint) -> Float): List<Offset> =
            points.mapIndexed { idx, point ->
                val x = if (points.size > 1) idx * stepX else chartWidth / 2f
                val normalized = (valueSelector(point) * clampedRise).coerceIn(0f, 1f)
                val y = padTop + chartHeight * (1f - normalized)
                Offset(x, y)
            }

        fun buildSmoothLinePath(offsets: List<Offset>): Path {
            val path = Path()
            if (offsets.isEmpty()) return path
            path.moveTo(offsets.first().x, offsets.first().y)
            for (i in 0 until offsets.lastIndex) {
                val p0 = offsets[i]
                val p1 = offsets[i + 1]
                val midX = (p0.x + p1.x) / 2f
                path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
            return path
        }

        val creditOffsets = buildOffsets { it.creditsSpent.toFloat() / maxCredits.toFloat() }
        val tokenOffsets = buildOffsets { it.estimatedTokens.toFloat() / maxTokens.toFloat() }

        // 2. Smooth left-to-right Recharts entrance sweep + vertical rise
        clipRect(
            left = 0f,
            top = 0f,
            right = (chartWidth * clampedSweep).coerceAtLeast(0f),
            bottom = size.height
        ) {
            // Secondary Violet Series (Tokens)
            if (metricMode == UsageMetricMode.TOKENS || metricMode == UsageMetricMode.COMBINED) {
                val tokenLine = buildSmoothLinePath(tokenOffsets)
                val tokenArea = Path().apply {
                    addPath(tokenLine)
                    lineTo(tokenOffsets.last().x, padTop + chartHeight)
                    lineTo(tokenOffsets.first().x, padTop + chartHeight)
                    close()
                }
                drawPath(
                    path = tokenArea,
                    brush = Brush.verticalGradient(
                        colors = listOf(AerovantViolet.copy(alpha = 0.30f), Color.Transparent),
                        startY = padTop,
                        endY = padTop + chartHeight
                    )
                )
                drawPath(
                    path = tokenLine,
                    color = AerovantViolet,
                    style = Stroke(
                        width = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                if (points.size <= 14) {
                    tokenOffsets.forEach { pt ->
                        drawCircle(
                            color = AerovantViolet.copy(alpha = 0.75f),
                            radius = 2.4.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            // Primary Cyan Series (Credits)
            if (metricMode == UsageMetricMode.CREDITS || metricMode == UsageMetricMode.COMBINED) {
                val creditLine = buildSmoothLinePath(creditOffsets)
                val creditArea = Path().apply {
                    addPath(creditLine)
                    lineTo(creditOffsets.last().x, padTop + chartHeight)
                    lineTo(creditOffsets.first().x, padTop + chartHeight)
                    close()
                }
                drawPath(
                    path = creditArea,
                    brush = Brush.verticalGradient(
                        colors = listOf(AerovantCyan.copy(alpha = 0.36f), Color.Transparent),
                        startY = padTop,
                        endY = padTop + chartHeight
                    )
                )
                drawPath(
                    path = creditLine,
                    color = AerovantCyan,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                if (points.size <= 14) {
                    creditOffsets.forEach { pt ->
                        drawCircle(
                            color = AerovantCyan.copy(alpha = 0.85f),
                            radius = 2.6.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }
        }

        // 3. Smoothly Gliding Interactive Crosshair & Pulsing Active Data Points
        if (clampedSweep > 0.15f) {
            val safeIdx = selectedIndex.coerceIn(0, points.lastIndex)
            val cursorX = if (points.size > 1) {
                chartWidth * animatedCursorFraction.coerceIn(0f, 1f)
            } else {
                chartWidth / 2f
            }
            val indicatorAlpha = ((clampedSweep - 0.15f) / 0.35f).coerceIn(0f, 1f)

            drawLine(
                color = AerovantTextPrimary.copy(alpha = 0.42f * indicatorAlpha),
                start = Offset(cursorX, padTop),
                end = Offset(cursorX, padTop + chartHeight),
                strokeWidth = 1.3.dp.toPx(),
                pathEffect = dashEffect
            )

            if (metricMode == UsageMetricMode.TOKENS || metricMode == UsageMetricMode.COMBINED) {
                val pt = Offset(cursorX, tokenOffsets[safeIdx].y)
                drawCircle(
                    color = AerovantViolet.copy(alpha = pulseAlpha * indicatorAlpha),
                    radius = 10.dp.toPx() * pulseScale,
                    center = pt
                )
                drawCircle(
                    color = AerovantViolet.copy(alpha = indicatorAlpha),
                    radius = 4.4.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = Color.White.copy(alpha = indicatorAlpha),
                    radius = 2.dp.toPx(),
                    center = pt
                )
            }

            if (metricMode == UsageMetricMode.CREDITS || metricMode == UsageMetricMode.COMBINED) {
                val pt = Offset(cursorX, creditOffsets[safeIdx].y)
                drawCircle(
                    color = AerovantCyan.copy(alpha = pulseAlpha * indicatorAlpha),
                    radius = 11.dp.toPx() * pulseScale,
                    center = pt
                )
                drawCircle(
                    color = AerovantCyan.copy(alpha = indicatorAlpha),
                    radius = 4.8.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = Color.White.copy(alpha = indicatorAlpha),
                    radius = 2.2.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}
