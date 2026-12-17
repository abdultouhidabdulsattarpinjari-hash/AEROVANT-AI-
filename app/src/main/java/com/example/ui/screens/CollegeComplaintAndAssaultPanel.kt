package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CollegeRightsRegistry
import com.example.model.CollegeRightsToolDefinition
import com.example.model.ComplaintAuthority
import com.example.model.StudentAgeGroup
import com.example.model.UserWallet
import com.example.ui.components.StudyExportController
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet
import com.example.ui.viewmodel.CollegeRightsAiState
import com.example.ui.viewmodel.CollegeRightsViewModel
import com.example.util.StudyExportFormat
import com.example.util.StudyExportPayload

@Composable
fun CollegeRightsDetailPanel(
    tool: CollegeRightsToolDefinition,
    userWallet: UserWallet?,
    viewModel: CollegeRightsViewModel,
    exportController: StudyExportController,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val aiState by viewModel.aiState.collectAsState()
    val checkedEvidence by viewModel.checkedEvidenceSteps.collectAsState()

    var selectedAuthority by remember(tool.id) { mutableStateOf(tool.defaultAuthority) }
    var ageGroup by remember(tool.id) { mutableStateOf(StudentAgeGroup.UNSPECIFIED) }
    var injuredOrThreatened by remember(tool.id) {
        mutableStateOf(tool.id == "rights_teacher_physical_assault" || tool.id == "rights_emergency_police")
    }
    var studentName by remember(tool.id) { mutableStateOf("") }
    var institutionName by remember(tool.id) { mutableStateOf("") }
    var incidentDateLocation by remember(tool.id) { mutableStateOf("") }
    var incidentSummary by remember(tool.id) { mutableStateOf("") }
    var evidenceNotes by remember(tool.id) { mutableStateOf("") }
    var editableDraft by remember(tool.id) {
        mutableStateOf(
            viewModel.generateLocalTemplate(
                tool = tool,
                authority = tool.defaultAuthority,
                ageGroup = StudentAgeGroup.UNSPECIFIED,
                studentName = "",
                institutionName = "",
                incidentDateLocation = "",
                incidentSummary = "",
                evidenceNotes = ""
            )
        )
    }

    val isAssaultOrEmergency = tool.id == "rights_teacher_physical_assault" ||
        tool.id == "rights_emergency_police" ||
        injuredOrThreatened

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Surface(color = colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("college_rights_detail_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Student Rights Tools",
                        tint = colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "Confidential • Verified India Sources (${CollegeRightsRegistry.VERIFIED_SOURCES_DATE})",
                        fontSize = 11.sp,
                        color = AerovantCyan
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AerovantAmber.copy(alpha = 0.1f)),
                    border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.4f))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Lock, contentDescription = "Privacy & Legal Notice", tint = AerovantAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${CollegeRightsRegistry.LEGAL_INFORMATION_DISCLAIMER} Drafts remain private on your device unless you export/share them.",
                            fontSize = 11.sp,
                            color = colorScheme.onSurface,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            if (isAssaultOrEmergency) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AerovantRose.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, AerovantRose.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalHospital, contentDescription = "Immediate safety & medical help", tint = AerovantRose, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Immediate Safety & Medical Attention",
                                    fontWeight = FontWeight.Bold,
                                    color = AerovantRose,
                                    fontSize = 14.sp
                                )
                            }
                            Text(
                                text = "1. Move to a safe location immediately with a trusted peer or parent.\n2. If slapped, hit, or injured, seek medical examination right away and ask the doctor for official injury / Medico-Legal (MLC) documentation.\n3. Dial 112 (Emergency), 1098 (if under 18), or 181 (Women Helpline) if danger is active.",
                                fontSize = 12.sp,
                                color = colorScheme.onSurface,
                                lineHeight = 18.sp
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CollegeRightsRegistry.emergencyHelplines.take(4)) { helpline ->
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${helpline.number}")))
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, tint = AerovantRose, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${helpline.number} (${helpline.name.substringBefore(" ")})", fontSize = 11.sp, color = AerovantRose)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (tool.requiresAgeGroupCheck) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Student Age Category (Affects Legal Safeguards) *",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(StudentAgeGroup.MINOR_UNDER_18, StudentAgeGroup.ADULT_18_PLUS).forEach { group ->
                                    FilterChip(
                                        selected = ageGroup == group,
                                        onClick = { ageGroup = group },
                                        modifier = Modifier.testTag("rights_age_${group.id}"),
                                        label = { Text(group.label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AerovantElectricBlue,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Text(
                                text = ageGroup.guidanceNote,
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Key Verified Guidance", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorScheme.onSurface)
                        tool.guidanceHighlights.forEach { bullet ->
                            Text("• $bullet", fontSize = 12.sp, color = colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Physical injury or urgent threat involved?", fontSize = 12.sp, color = colorScheme.onSurface)
                            Switch(checked = injuredOrThreatened, onCheckedChange = { injuredOrThreatened = it })
                        }
                    }
                }
            }

            item {
                Text("Evidence Preservation Checklist", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorScheme.onSurface)
            }

            itemsIndexed(CollegeRightsRegistry.physicalAssaultEvidenceChecklist) { index, step ->
                val checked = index in checkedEvidence
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, if (checked) AerovantEmerald.copy(alpha = 0.5f) else colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.toggleEvidenceStep(index) }
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { viewModel.toggleEvidenceStep(index) },
                            colors = CheckboxDefaults.colors(checkedColor = AerovantEmerald)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(step, fontSize = 12.sp, color = colorScheme.onSurface, lineHeight = 17.sp)
                    }
                }
            }

            item {
                Text("Complaint Authority Target (7 Authorities)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ComplaintAuthority.entries) { authority ->
                        FilterChip(
                            selected = selectedAuthority == authority,
                            onClick = {
                                selectedAuthority = authority
                                editableDraft = viewModel.generateLocalTemplate(
                                    tool, authority, ageGroup, studentName, institutionName,
                                    incidentDateLocation, incidentSummary, evidenceNotes
                                )
                            },
                            modifier = Modifier.testTag("rights_authority_${authority.id}"),
                            label = { Text(authority.displayName, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AerovantViolet,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Text(
                    text = selectedAuthority.portalHint,
                    fontSize = 11.sp,
                    color = AerovantCyan,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("Student Name / Roll No. (Optional — kept private)", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AerovantCyan)
                    )
                    OutlinedTextField(
                        value = institutionName,
                        onValueChange = { institutionName = it },
                        label = { Text("College / University Name", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AerovantCyan)
                    )
                    OutlinedTextField(
                        value = incidentDateLocation,
                        onValueChange = { incidentDateLocation = it },
                        label = { Text("Date, Time & Exact Location", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AerovantCyan)
                    )
                    OutlinedTextField(
                        value = incidentSummary,
                        onValueChange = { incidentSummary = it },
                        label = { Text("Factual Incident Summary (Only true facts)", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth().testTag("rights_incident_summary_input"),
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AerovantCyan)
                    )
                    OutlinedTextField(
                        value = evidenceNotes,
                        onValueChange = { evidenceNotes = it },
                        label = { Text("Evidence & Witnesses Available (if any)", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AerovantCyan)
                    )
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            editableDraft = viewModel.generateLocalTemplate(
                                tool, selectedAuthority, ageGroup, studentName, institutionName,
                                incidentDateLocation, incidentSummary, evidenceNotes
                            )
                            Toast.makeText(context, "Updated factual complaint draft", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("rights_build_offline_draft")
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Offline Draft", fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            viewModel.generateAiLegalGuidanceAndDraft(
                                tool = tool,
                                authority = selectedAuthority,
                                ageGroup = ageGroup,
                                injuredOrThreatened = injuredOrThreatened,
                                studentName = studentName,
                                institutionName = institutionName,
                                incidentDateLocation = incidentDateLocation,
                                incidentSummary = incidentSummary,
                                evidenceNotes = evidenceNotes,
                                userWallet = userWallet,
                                onDraftReady = { generated -> editableDraft = generated }
                            )
                        },
                        enabled = aiState !is CollegeRightsAiState.Loading,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("rights_generate_ai_guide"),
                        colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                    ) {
                        if (aiState is CollegeRightsAiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Drafting...", fontSize = 12.sp, color = Color.White)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AI Guide (${tool.creditCost} Cr)", fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
            }

            if (aiState is CollegeRightsAiState.Error) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AerovantRose.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AerovantRose.copy(alpha = 0.45f))
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = "Error", tint = AerovantRose, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text((aiState as CollegeRightsAiState.Error).message, fontSize = 12.sp, color = colorScheme.onSurface)
                        }
                    }
                }
            }

            item {
                Text("Editable Private Complaint / Guidance Draft", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = editableDraft,
                    onValueChange = { editableDraft = it },
                    modifier = Modifier.fillMaxWidth().testTag("rights_editable_draft_box"),
                    minLines = 10,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AerovantCyan,
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface
                    )
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Student Complaint Draft", editableDraft))
                            Toast.makeText(context, "Draft copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            exportController.requestExport(
                                payload = StudyExportPayload(
                                    toolId = tool.id,
                                    title = "${tool.name} (${selectedAuthority.displayName})",
                                    category = "College Student Rights & Safety AI",
                                    language = "English",
                                    content = editableDraft,
                                    userWallet = userWallet
                                ),
                                initialFormat = StudyExportFormat.PDF
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            exportController.requestExport(
                                payload = StudyExportPayload(
                                    toolId = tool.id,
                                    title = "${tool.name} (${selectedAuthority.displayName})",
                                    category = "College Student Rights & Safety AI",
                                    language = "English",
                                    content = editableDraft,
                                    userWallet = userWallet
                                ),
                                initialFormat = StudyExportFormat.MARKDOWN
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Doc", fontSize = 12.sp)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Confidential Grievance Draft — ${selectedAuthority.displayName}")
                            putExtra(Intent.EXTRA_TEXT, editableDraft)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Private Draft"))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send Privately to Trusted Parent / Lawyer / Authority", fontSize = 12.sp)
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = AerovantEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Official Verified India Portals (Checked: ${CollegeRightsRegistry.VERIFIED_SOURCES_DATE})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = AerovantEmerald
                            )
                        }
                        CollegeRightsRegistry.verifiedSources.forEach { src ->
                            Text("• ${src.authorityName}: ${src.url}", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
