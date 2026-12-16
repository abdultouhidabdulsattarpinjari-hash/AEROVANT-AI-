package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PendingSensitiveAction
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose

data class AdminChartBar(
    val label: String,
    val value: Float,
    val displayValue: String,
    val color: Color
)

@Composable
fun AdminSectionHeader(
    sectionNumber: Int,
    title: String,
    subtitle: String,
    badge: String? = null,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = sectionNumber.toString().padStart(2, '0'),
                        color = colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onBackground,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!badge.isNullOrBlank()) {
                val isDateBadge = badge.contains("December", ignoreCase = true) || badge.startsWith("Target:")
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    if (isDateBadge) {
                        Text(
                            text = badge,
                            color = colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    } else {
                        AnimatedRollingMetricText(
                            text = badge,
                            color = colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AdminKpiTile(
    label: String,
    value: String,
    accent: Color,
    sublabel: String = "",
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            AnimatedRollingMetricText(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            if (sublabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                AnimatedRollingMetricText(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Responsive Jetpack Compose Canvas bar chart adapting automatically to Dark & Light Material 3 themes.
 */
@Composable
fun AdminBarChartCard(
    title: String,
    subtitle: String,
    bars: List<AdminChartBar>,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val maxVal = (bars.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (bars.isEmpty()) {
                Text(
                    text = "No metrics recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            } else {
                var revealBars by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { revealBars = true }
                val barRevealProgress by animateFloatAsState(
                    targetValue = if (revealBars) 1f else 0f,
                    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
                    label = "admin_bar_chart_reveal"
                )

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                ) {
                    val count = bars.size
                    val slotW = size.width / count
                    val barW = (slotW * 0.54f).coerceIn(14.dp.toPx(), 48.dp.toPx())
                    val gridColor = colorScheme.outline.copy(alpha = 0.25f)

                    // 3 subtle horizontal gridlines
                    for (lineIdx in 0..2) {
                        val y = size.height * (lineIdx / 3f) + 6.dp.toPx()
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    bars.forEachIndexed { idx, bar ->
                        val ratio = ((bar.value / maxVal).coerceIn(0.05f, 1f)) * barRevealProgress
                        val barH = ((size.height - 10.dp.toPx()) * ratio).coerceAtLeast(2f)
                        val left = idx * slotW + (slotW - barW) * 0.5f
                        val top = size.height - barH
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(bar.color, bar.color.copy(alpha = 0.45f)),
                                startY = top,
                                endY = size.height
                            ),
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    bars.forEach { bar ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedRollingMetricText(
                                text = bar.displayValue,
                                color = bar.color,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = bar.label,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminHorizontalBreakdownCard(
    title: String,
    rows: List<AdminChartBar>,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val total = rows.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )

            var revealRows by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { revealRows = true }
            rows.forEach { row ->
                val pct = ((row.value / total) * 100f).toInt().coerceIn(0, 100)
                val targetRatio = (row.value / total).coerceIn(0.02f, 1f)
                val animRatio by animateFloatAsState(
                    targetValue = if (revealRows) targetRatio else 0.02f,
                    animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
                    label = "breakdown_row_${row.label}"
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = row.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                        AnimatedRollingMetricText(
                            text = "${row.displayValue} ($pct%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = row.color,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animRatio)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(row.color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSearchBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        placeholder = { Text(placeholder, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = colorScheme.primary)
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colorScheme.surface,
            unfocusedContainerColor = colorScheme.surface,
            focusedBorderColor = colorScheme.primary,
            unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.6f)
        )
    )
}

@Composable
fun AdminPaginationBar(
    currentPage: Int,
    totalItems: Int,
    pageSize: Int,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val totalPages = ((totalItems + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    val startIdx = if (totalItems == 0) 0 else safePage * pageSize + 1
    val endIdx = ((safePage + 1) * pageSize).coerceAtMost(totalItems)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colorScheme.surface)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Showing $startIdx–$endIdx of $totalItems",
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedButton(
                onClick = { onPageChange((safePage - 1).coerceAtLeast(0)) },
                enabled = safePage > 0,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("admin_pagination_prev"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous page", modifier = Modifier.size(18.dp))
                Text("Prev", fontSize = 11.sp)
            }
            Text(
                text = "${safePage + 1}/$totalPages",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            OutlinedButton(
                onClick = { onPageChange((safePage + 1).coerceAtMost(totalPages - 1)) },
                enabled = safePage < totalPages - 1,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("admin_pagination_next"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Next", fontSize = 11.sp)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next page", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun AdminConfirmActionDialog(
    action: PendingSensitiveAction,
    sessionValid: Boolean,
    isReauthenticating: Boolean,
    onReauthenticateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val needsReauth = action.requireFreshReauth && !sessionValid

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (needsReauth) Icons.Rounded.Lock else if (action.isDestructive) Icons.Rounded.WarningAmber else Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = if (needsReauth) AerovantAmber else if (action.isDestructive) AerovantRose else AerovantCyan
            )
        },
        title = {
            Text(
                text = if (needsReauth) "Re-Authentication Required" else action.title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = action.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (needsReauth) AerovantAmber.copy(alpha = 0.14f) else AerovantEmerald.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = if (needsReauth) {
                            "Your elevated Admin session expired. Re-verify with Google Sign-In before executing this sensitive backend operation."
                        } else {
                            "Server-side RBAC verified • This action will be permanently recorded in Admin Activity Logs."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (needsReauth) AerovantAmber else AerovantEmerald,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            if (needsReauth) {
                Button(
                    onClick = onReauthenticateNow,
                    enabled = !isReauthenticating,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_reauth_confirm_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantAmber, contentColor = Color(0xFF0A0E17))
                ) {
                    if (isReauthenticating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Re-Verify Session", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        onDismiss()
                        action.onConfirm()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_action_confirm_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (action.isDestructive) AerovantRose else colorScheme.primary
                    )
                ) {
                    Text(action.confirmLabel, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AdminRoleRestrictedCard(
    requiredRoleLabel: String,
    sectionTitle: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, AerovantRose.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = AerovantRose, modifier = Modifier.size(34.dp))
            Text(
                text = "$sectionTitle Requires $requiredRoleLabel",
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Role-based access control restricts this module. Only authorized $requiredRoleLabel accounts verified via server claims can modify these settings.",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
