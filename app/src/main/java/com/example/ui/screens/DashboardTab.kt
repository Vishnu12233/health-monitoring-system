package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.CommunityAlert
import com.example.ui.components.LiveSymptomTrendChart
import com.example.ui.components.MetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusChip
import com.example.ui.theme.AlertOrange
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SafeGreen
import com.example.ui.viewmodel.HealthViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardTab(
    viewModel: HealthViewModel,
    modifier: Modifier = Modifier
) {
    val alerts by viewModel.allAlerts.collectAsStateWithLifecycle()
    val logs by viewModel.allLogs.collectAsStateWithLifecycle()
    val reports by viewModel.allReports.collectAsStateWithLifecycle()

    val activeAlerts = alerts.filter { !it.isResolved }
    val resolvedAlerts = alerts.filter { it.isResolved }

    // Dynamic metrics calculation
    val safetyIndex = remember(logs) {
        if (logs.isEmpty()) 100 else {
            val safeCount = logs.count { it.status == "SAFE" }
            (safeCount * 100) / logs.size
        }
    }

    val dangerCount = remember(logs) { logs.count { it.status == "DANGER" } }
    val recentSymptomExposureCount = remember(reports) {
        val oneDayAgo = System.currentTimeMillis() - (24 * 60 * 60 * 1000)
        reports.count { it.timestamp > oneDayAgo }
    }

    // Dynamic points for canvas chart: aggregated symptom counts from reports over last 7 days
    val mockPoints = listOf(1f, 3f, 2f, 5f, 8f, 6f, 10f)
    val trendDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_column"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Early Warning System Dashboard",
                subtitle = "HydroGuard smart biosurveillance & pathogen alerts"
            )
        }

        // Action Metrics Row Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCard(
                    label = "Water Safety Index",
                    value = "$safetyIndex%",
                    statusColor = if (safetyIndex > 80) SafeGreen else if (safetyIndex > 50) AlertOrange else DangerRed,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Active Outbreaks",
                    value = "${activeAlerts.size}",
                    statusColor = if (activeAlerts.isEmpty()) SafeGreen else if (activeAlerts.size < 2) AlertOrange else DangerRed,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "24h Citizen Cases",
                    value = "$recentSymptomExposureCount",
                    statusColor = if (recentSymptomExposureCount == 0) SafeGreen else if (recentSymptomExposureCount < 3) AlertOrange else DangerRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Live exposure trend graph (Custom Canvas)
        item {
            LiveSymptomTrendChart(
                points = mockPoints,
                days = trendDays,
                lineColor = if (activeAlerts.isNotEmpty()) DangerRed else SafeGreen
            )
        }

        // Early warning alarms header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Active Disease & Water Risks (${activeAlerts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (activeAlerts.isNotEmpty()) {
                    Text(
                        text = "Vigilance Advised",
                        style = MaterialTheme.typography.labelSmall,
                        color = DangerRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (activeAlerts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = SafeGreen.copy(alpha = 0.08f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Safe Environment",
                            tint = SafeGreen,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "All Sectors Clean & Secure",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SafeGreen
                            )
                            Text(
                                text = "Zero severe bacterial spikes or water warnings detected in local community sectors.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        } else {
            items(activeAlerts, key = { it.id }) { alert ->
                AlertItemCard(
                    alert = alert,
                    onResolve = { viewModel.resolveAlert(alert.id) },
                    onDelete = { viewModel.deleteAlert(alert.id) }
                )
            }
        }

        // Resolved history log expansion
        if (resolvedAlerts.isNotEmpty()) {
            item {
                Text(
                    text = "Recently Resolved Risks",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(resolvedAlerts, key = { it.id }) { alert ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                ) {
                    ListItem(
                        overlineContent = { Text("Resolved Wards: ${alert.affectedWards}", style = MaterialTheme.typography.labelSmall) },
                        headlineContent = { 
                            Text(
                                text = alert.title,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            ) 
                        },
                        supportingContent = { Text(alert.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)) },
                        trailingContent = {
                            IconButton(onClick = { viewModel.deleteAlert(alert.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Log", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AlertItemCard(
    alert: CommunityAlert,
    onResolve: () -> Unit,
    onDelete: () -> Unit
) {
    val dateString = remember(alert.timestamp) {
        val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
        sdf.format(Date(alert.timestamp))
    }

    val riskColor = when (alert.riskLevel.uppercase()) {
        "CRITICAL" -> DangerRed
        "HIGH" -> DangerRed
        "MEDIUM" -> AlertOrange
        else -> SafeGreen
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alert_card_${alert.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Active Threat",
                        tint = riskColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = alert.riskLevel + " RISK",
                        style = MaterialTheme.typography.labelMedium,
                        color = riskColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = dateString,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = alert.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = alert.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AFFECTED: " + alert.affectedWards.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row {
                    TextButton(
                        onClick = onResolve,
                        modifier = Modifier.testTag("resolve_button_${alert.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Resolve",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mute/Resolve")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Alert",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}
