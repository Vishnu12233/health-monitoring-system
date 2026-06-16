package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.SymptomReport
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AlertOrange
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SafeGreen
import com.example.ui.viewmodel.HealthViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HealthSurveyTab(
    viewModel: HealthViewModel,
    modifier: Modifier = Modifier
) {
    val reports by viewModel.allReports.collectAsStateWithLifecycle()

    var wardName by remember { mutableStateOf("") }
    var reporterName by remember { mutableStateOf("") }
    var hasDiarrhea by remember { mutableStateOf(false) }
    var hasFever by remember { mutableStateOf(false) }
    var hasVomiting by remember { mutableStateOf(false) }
    var hasCramps by remember { mutableStateOf(false) }
    var waterSource by remember { mutableStateOf("Tap Water") }

    var expandedWaterSourceDropdown by remember { mutableStateOf(false) }
    val waterSourcesList = listOf("Tap Water", "Public Well", "Borehole Wells", "River / Stream", "Private Tanker")

    var showFormSuccessSnackbar by remember { mutableStateOf(false) }
    var hasFormError by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("health_survey_column"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Crowdsourced Health Survey",
                subtitle = "Report symptoms anonymously to signal epidemic risks early"
            )
        }

        // Active survey report form card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("symptom_survey_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Citizen Symptom Logging Form",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Ward selection
                    OutlinedTextField(
                        value = wardName,
                        onValueChange = { wardName = it; hasFormError = false },
                        label = { Text("Affected Ward / Neighborhood *") },
                        placeholder = { Text("e.g. East River Ward") },
                        modifier = Modifier.fillMaxWidth().testTag("survey_ward_input"),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Optional reporter name
                    OutlinedTextField(
                        value = reporterName,
                        onValueChange = { reporterName = it },
                        label = { Text("Reporter Name (Optional)") },
                        placeholder = { Text("e.g. Citizen Smith") },
                        modifier = Modifier.fillMaxWidth().testTag("survey_reporter_input"),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Select active gastrointestinal symptoms:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.61f)
                    )

                    // Symptoms grid
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            SymptomCheckbox(label = "Diarrhea", checked = hasDiarrhea, onCheckedChange = { hasDiarrhea = it }, tag = "survey_diarrhea_cb")
                            SymptomCheckbox(label = "Vomiting", checked = hasVomiting, onCheckedChange = { hasVomiting = it }, tag = "survey_vomit_cb")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            SymptomCheckbox(label = "Acute Fever", checked = hasFever, onCheckedChange = { hasFever = it }, tag = "survey_fever_cb")
                            SymptomCheckbox(label = "Stomach Cramps", checked = hasCramps, onCheckedChange = { hasCramps = it }, tag = "survey_cramps_cb")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Water source dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { expandedWaterSourceDropdown = true },
                            modifier = Modifier.fillMaxWidth().testTag("dropdown_water_source"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Primary Water Source: $waterSource", style = MaterialTheme.typography.bodyMedium)
                        }
                        DropdownMenu(
                            expanded = expandedWaterSourceDropdown,
                            onDismissRequest = { expandedWaterSourceDropdown = false },
                            modifier = Modifier.testTag("water_source_dropdown_menu")
                        ) {
                            waterSourcesList.forEach { source ->
                                DropdownMenuItem(
                                    text = { Text(source) },
                                    onClick = {
                                        waterSource = source
                                        expandedWaterSourceDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (hasFormError) {
                        Text(
                            text = "Please write a Ward / Neighborhood location before submitting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerRed,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        )
                    }

                    Button(
                        onClick = {
                            if (wardName.isBlank()) {
                                hasFormError = true
                            } else {
                                viewModel.insertSymptomReport(
                                    wardName,
                                    reporterName,
                                    hasDiarrhea,
                                    hasFever,
                                    hasVomiting,
                                    hasCramps,
                                    waterSource
                                )
                                // Clear inputs
                                wardName = ""
                                reporterName = ""
                                hasDiarrhea = false
                                hasFever = false
                                hasVomiting = false
                                hasCramps = false
                                waterSource = "Tap Water"
                                showFormSuccessSnackbar = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("survey_submit_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Log Report")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Securely Log Symptoms")
                    }
                }
            }
        }

        // Animated Success feedback
        if (showFormSuccessSnackbar) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SafeGreen.copy(alpha = 0.15f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Check, contentDescription = "Logged", tint = SafeGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Symptom signals logged. AI trackers analyzed triggers.", style = MaterialTheme.typography.bodySmall, color = SafeGreen)
                        }
                        IconButton(onClick = { showFormSuccessSnackbar = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Mute", tint = SafeGreen, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Live anonymous report feeds
        item {
            Text(
                text = "Recent Community Incident Feed",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (reports.isEmpty()) {
            item {
                Text(
                    text = "No symptoms recorded. Community index looks clean.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                )
            }
        } else {
            items(reports, key = { it.id }) { report ->
                CitizenReportCard(
                    report = report,
                    onDelete = { viewModel.deleteSymptomReport(report.id) }
                )
            }
        }
    }
}

@Composable
fun SymptomCheckbox(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun CitizenReportCard(
    report: SymptomReport,
    onDelete: () -> Unit
) {
    val dateString = remember(report.timestamp) {
        val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
        sdf.format(Date(report.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("citizen_report_card_${report.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "INCIDENT AT: ${report.wardName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Source: ${report.waterSource} • By: ${report.reporterName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }

                Text(
                    text = dateString,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Badges row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (report.hasDiarrhea) SymptomBadge("Diarrhea")
                if (report.hasVomiting) SymptomBadge("Vomiting")
                if (report.hasFever) SymptomBadge("Fever")
                if (report.hasCramps) SymptomBadge("Stomach Cramps")

                if (!report.hasDiarrhea && !report.hasVomiting && !report.hasFever && !report.hasCramps) {
                    Text(
                        text = "No severe symptoms flagged. Status check.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove Incident",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SymptomBadge(label: String) {
    Box(
        modifier = Modifier
            .background(DangerRed.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = DangerRed,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}
