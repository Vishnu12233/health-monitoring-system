package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.WaterTestLog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusChip
import com.example.ui.theme.AlertOrange
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SafeGreen
import com.example.ui.viewmodel.HealthViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WaterLogsTab(
    viewModel: HealthViewModel,
    modifier: Modifier = Modifier
) {
    val logs by viewModel.allLogs.collectAsStateWithLifecycle()
    var isAddDialogShowing by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("water_logs_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "Water Surveillance Logs",
                        subtitle = "Analyze sector water safety records offline"
                    )
                }
            }

            if (logs.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "No data",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Water Logs Recorded",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                        Text(
                            text = "Record dynamic pH, turbidity and chlorine variables by selecting '+' below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    WaterLogCard(
                        log = log,
                        onDelete = { viewModel.deleteWaterLog(log.id) }
                    )
                }
            }

            // Margin for FAB overlay
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }

        // Beautiful bottom-right Floating Action Button to prompt input
        FloatingActionButton(
            onClick = { isAddDialogShowing = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .testTag("add_log_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Add, contentDescription = "Log Water Quality")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Log Test")
            }
        }
    }

    if (isAddDialogShowing) {
        WaterLogFormDialog(
            onDismiss = { isAddDialogShowing = false },
            onSubmit = { sector, tester, ph, turbidity, chlorine, tds, eColi, notes ->
                viewModel.insertWaterLog(sector, tester, ph, turbidity, chlorine, tds, eColi, notes)
                isAddDialogShowing = false
            }
        )
    }
}

@Composable
fun WaterLogCard(
    log: WaterTestLog,
    onDelete: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    val dateString = remember(log.timestamp) {
        val sdf = SimpleDateFormat("MMM dd yyyy, HH:mm", Locale.getDefault())
        sdf.format(Date(log.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("water_log_card_${log.id}")
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.0f)) {
                    Text(
                        text = log.locationSector,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tester: ${log.testerName} • $dateString",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                StatusChip(status = log.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Summary row highlighting critical variables
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniMetric(label = "pH", value = String.format("%.1f", log.pH), isWarning = log.pH < 6.5f || log.pH > 8.5f)
                MiniMetric(label = "Turbidity", value = "${log.turbidity} NTU", isWarning = log.turbidity > 5.0f)
                MiniMetric(label = "Chlorine", value = "${log.chlorineLevel} ppm", isWarning = log.chlorineLevel < 0.2f)
                MiniMetric(label = "Coliforms", value = if (log.eColiDetected) "DETECTED" else "NEG", isWarning = log.eColiDetected)
            }

            // Detailed parameters expanding
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Detailed Chemical & Biological Specs",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    DetailValueRow(label = "Total Dissolved Solids (TDS)", value = "${log.tds} ppm (Ideal < 500)")
                    DetailValueRow(label = "pH Value", value = "${log.pH} (Ideal 6.5 - 8.5)")
                    DetailValueRow(label = "Turbidity Level", value = "${log.turbidity} NTU (Cloudiness, Ideal < 5.0)")
                    DetailValueRow(label = "Residual Free Chlorine", value = "${log.chlorineLevel} ppm (Infection resistance, Ideal 0.2 - 2.0)")
                    DetailValueRow(label = "E. Coli Pathogens Present", value = if (log.eColiDetected) "CRITICAL WARNING: Positive bacterial culture!" else "Negative (Safe bacterial index)")

                    if (log.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Additional Remarks: ${log.notes}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f), RoundedCornerShape(8.dp))
                                .padding(8.dp)
                                .fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Log Record",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniMetric(
    label: String,
    value: String,
    isWarning: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (isWarning) DangerRed else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun DetailValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterLogFormDialog(
    onDismiss: () -> Unit,
    onSubmit: (sector: String, tester: String, ph: Float, turbidity: Float, chlorine: Float, tds: Float, eColi: Boolean, notes: String) -> Unit
) {
    var sector by remember { mutableStateOf("") }
    var tester by remember { mutableStateOf("") }
    var ph by remember { mutableStateOf(7.0f) }
    var turbidity by remember { mutableStateOf(2.0f) }
    var chlorine by remember { mutableStateOf(1.0f) }
    var tds by remember { mutableStateOf(250.0f) }
    var eColiDetected by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    var hasFormError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("water_log_form"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            LazyColumn(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Log Water Testing Report",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close Dialogue")
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = sector,
                        onValueChange = { sector = it; hasFormError = false },
                        label = { Text("Sector / Ward Location *") },
                        placeholder = { Text("e.g. Sector-4 Wells") },
                        modifier = Modifier.fillMaxWidth().testTag("form_sector_input"),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = tester,
                        onValueChange = { tester = it; hasFormError = false },
                        label = { Text("Inspector/Tester Name *") },
                        placeholder = { Text("e.g. Inspector Roy") },
                        modifier = Modifier.fillMaxWidth().testTag("form_tester_input"),
                        singleLine = true
                    )
                }

                // Slider parameters
                item {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("pH Level: " + String.format("%.1f", ph), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("Ideal: 6.5 - 8.5", style = MaterialTheme.typography.bodySmall, color = SafeGreen)
                        }
                        Slider(
                            value = ph,
                            onValueChange = { ph = it },
                            valueRange = 4.0f..10.0f,
                            modifier = Modifier.testTag("form_ph_slider")
                        )
                    }
                }

                item {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Turbidity: " + String.format("%.1f NTU", turbidity), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("Ideal: < 5.0 NTU", style = MaterialTheme.typography.bodySmall, color = SafeGreen)
                        }
                        Slider(
                            value = turbidity,
                            onValueChange = { turbidity = it },
                            valueRange = 0.0f..15.0f,
                            modifier = Modifier.testTag("form_turbidity_slider")
                        )
                    }
                }

                item {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Chlorine Level: " + String.format("%.2f ppm", chlorine), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("Ideal: 0.2 - 2.0 ppm", style = MaterialTheme.typography.bodySmall, color = SafeGreen)
                        }
                        Slider(
                            value = chlorine,
                            onValueChange = { chlorine = it },
                            valueRange = 0.0f..4.0f,
                            modifier = Modifier.testTag("form_chlorine_slider")
                        )
                    }
                }

                item {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("TDS (Solids): ${tds.toInt()} ppm", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("Ideal: < 500 ppm", style = MaterialTheme.typography.bodySmall, color = SafeGreen)
                        }
                        Slider(
                            value = tds,
                            onValueChange = { tds = it },
                            valueRange = 50.0f..1000.0f,
                            modifier = Modifier.testTag("form_tds_slider")
                        )
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "E. Coli Positive Detected",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (eColiDetected) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Triggers localized pathogen alerts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            Switch(
                                checked = eColiDetected,
                                onCheckedChange = { eColiDetected = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = DangerRed),
                                modifier = Modifier.testTag("form_ecoli_switch")
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Sanitation Comments (Optional)") },
                        placeholder = { Text("Any structural pipelines issues, color or smells") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (hasFormError) {
                    item {
                        Text(
                            text = "Please fill out Sector and Inspector Name variables.",
                            color = DangerRed,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (sector.isBlank() || tester.isBlank()) {
                                    hasFormError = true
                                } else {
                                    onSubmit(sector, tester, ph, turbidity, chlorine, tds, eColiDetected, notes)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("form_submit_button")
                        ) {
                            Text("Submit Log")
                        }
                    }
                }
            }
        }
    }
}
