package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantViolet
import com.example.util.StudyDocumentExporter
import com.example.util.StudyExportFormat
import com.example.util.StudyExportPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
class StudyExportController(
    private val onOpenExport: (StudyExportPayload, StudyExportFormat) -> Unit
) {
    fun requestExport(
        payload: StudyExportPayload,
        initialFormat: StudyExportFormat
    ) {
        onOpenExport(payload, initialFormat)
    }
}

@Composable
fun rememberStudyExportController(): StudyExportController {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    var activePayload by remember { mutableStateOf<StudyExportPayload?>(null) }
    var activeFormat by remember { mutableStateOf(StudyExportFormat.PDF) }
    var isExporting by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(StudyExportFormat.PDF.mimeType)
    ) { uri ->
        val payload = activePayload
        if (uri != null && payload != null) {
            isExporting = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    StudyDocumentExporter.writePdfToUri(context, uri, payload)
                }
                isExporting = false
                activePayload = null
                res.onSuccess {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    Toast.makeText(context, "Saved PDF study file!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Failed to save PDF file.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val saveMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(StudyExportFormat.MARKDOWN.mimeType)
    ) { uri ->
        val payload = activePayload
        if (uri != null && payload != null) {
            isExporting = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    StudyDocumentExporter.writeMarkdownToUri(context, uri, payload)
                }
                isExporting = false
                activePayload = null
                res.onSuccess {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    Toast.makeText(context, "Saved Markdown (.md) study file!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Failed to save Markdown file.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val controller = remember {
        StudyExportController { payload, initialFormat ->
            activePayload = payload
            activeFormat = initialFormat
        }
    }

    val payload = activePayload
    if (payload != null) {
        val hasWatermark = StudyDocumentExporter.shouldApplyWatermark(payload.userWallet)
        AlertDialog(
            onDismissRequest = { if (!isExporting) activePayload = null },
            containerColor = colorScheme.surface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (activeFormat == StudyExportFormat.PDF) {
                                Icons.Default.PictureAsPdf
                            } else {
                                Icons.Default.Description
                            },
                            contentDescription = null,
                            tint = if (activeFormat == StudyExportFormat.PDF) AerovantCyan else AerovantViolet,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export Study File",
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = { if (!isExporting) activePayload = null },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close export dialog",
                            tint = colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = payload.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudyExportFormat.entries.forEach { format ->
                            FilterChip(
                                selected = activeFormat == format,
                                onClick = { if (!isExporting) activeFormat = format },
                                modifier = Modifier.testTag("export_format_${format.extension}"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (format == StudyExportFormat.PDF) {
                                            Icons.Default.PictureAsPdf
                                        } else {
                                            Icons.Default.Description
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(format.displayName, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AerovantElectricBlue,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White,
                                    containerColor = colorScheme.surfaceVariant,
                                    labelColor = colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }

                    if (isExporting) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = AerovantCyan,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Preparing ${activeFormat.displayName}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val suggested = StudyDocumentExporter.suggestedFileName(payload, activeFormat)
                                    if (activeFormat == StudyExportFormat.PDF) {
                                        savePdfLauncher.launch(suggested)
                                    } else {
                                        saveMarkdownLauncher.launch(suggested)
                                    }
                                }
                                .testTag("export_save_device_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Save to device",
                                    tint = AerovantCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Save ${activeFormat.displayName} to Device",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Save cleanly to Downloads, Documents, or Drive",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    isExporting = true
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            StudyDocumentExporter.shareExportFile(context, payload, activeFormat)
                                        }
                                        isExporting = false
                                        activePayload = null
                                        res.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.message ?: "Unable to export file.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                                .testTag("export_share_file_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share or open file",
                                    tint = AerovantViolet,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Share / Open ${activeFormat.displayName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Open in PDF viewer, WhatsApp, Notion, or Anki",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (hasWatermark) {
                            "Free Plan export includes an Aerovant Student Zone footer."
                        } else {
                            "Watermark-free Pro / Owner export ready."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasWatermark) AerovantAmber else AerovantEmerald,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {}
        )
    }

    return controller
}
