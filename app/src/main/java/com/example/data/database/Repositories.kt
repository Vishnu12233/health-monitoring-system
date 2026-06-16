package com.example.data.database

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class HealthRepository(
    private val waterLogDao: WaterTestLogDao,
    private val symptomDao: SymptomReportDao,
    private val alertDao: CommunityAlertDao,
    private val aiDao: AIRecommendationDao
) {
    val allLogs: Flow<List<WaterTestLog>> = waterLogDao.getAllLogs()
    val allReports: Flow<List<SymptomReport>> = symptomDao.getAllReports()
    val allAlerts: Flow<List<CommunityAlert>> = alertDao.getAllAlerts()
    val allAIRecommendations: Flow<List<AIRecommendation>> = aiDao.getAllRecommendations()

    // Logs water test. Automatically flags risk triggers.
    suspend fun insertWaterLog(log: WaterTestLog) {
        waterLogDao.insertLog(log)

        // Early warning alert generation based on guidelines
        if (log.eColiDetected) {
            val alert = CommunityAlert(
                title = "Pathogen Detected in ${log.locationSector}",
                description = "E. Coli bacterial contamination has been reported during water testing at ${log.locationSector}. Avoid drinking tap water in this sector without boiling.",
                riskLevel = "CRITICAL",
                affectedWards = log.locationSector
            )
            alertDao.insertAlert(alert)
        } else if (log.pH < 6.0f || log.pH > 9.0f || log.turbidity > 8.0f || log.chlorineLevel < 0.1f) {
            val alert = CommunityAlert(
                title = "Water Parameter Irregularity: ${log.locationSector}",
                description = "Water test parameters show abnormal levels (pH: ${log.pH}, Turbidity: ${log.turbidity} NTU, Chlorine: ${log.chlorineLevel} ppm). Remediating treatment is recommended.",
                riskLevel = "MEDIUM",
                affectedWards = log.locationSector
            )
            alertDao.insertAlert(alert)
        }
    }

    // Citizen reports symptoms. If symptom spikes are detected in a Ward, generate early alarm.
    suspend fun insertSymptomReport(report: SymptomReport) {
        symptomDao.insertReport(report)

        // Query historical reports to check for localized spike
        val recentReports = symptomDao.getAllReports().firstOrNull() ?: emptyList()
        // Filter last 24 hours of reports in the same ward
        val oneDayAgo = System.currentTimeMillis() - (24 * 60 * 60 * 1000)
        val sameWardReports = recentReports.filter {
            it.wardName == report.wardName && it.timestamp > oneDayAgo
        }

        // Count severe gastrointestinal symptom occurrences in this ward
        var diarrheaCount = 0
        var feverCount = 0
        var vomitCount = 0
        for (r in sameWardReports) {
            if (r.hasDiarrhea) diarrheaCount++
            if (r.hasFever) feverCount++
            if (r.hasVomiting) vomitCount++
        }

        // Trigger warning if symptoms threshold exceeded
        if (diarrheaCount >= 3 || (diarrheaCount >= 2 && vomitCount >= 2)) {
            val alert = CommunityAlert(
                title = "Symptomatic Outbreak Alarm: ${report.wardName}",
                description = "There is an active spike of stomach symptoms (Diarrhea: $diarrheaCount, Vomiting: $vomitCount) reported in the last 24 hours in ${report.wardName}. This suggests potential waterborne source contamination.",
                riskLevel = "HIGH",
                affectedWards = report.wardName
            )
            alertDao.insertAlert(alert)
        }
    }

    suspend fun insertAlert(alert: CommunityAlert) {
        alertDao.insertAlert(alert)
    }

    suspend fun resolveAlert(alertId: Int) {
        alertDao.resolveAlertById(alertId)
    }

    suspend fun deleteAlert(alertId: Int) {
        alertDao.deleteAlertById(alertId)
    }

    suspend fun deleteWaterLog(logId: Int) {
        waterLogDao.deleteLogById(logId)
    }

    suspend fun deleteSymptomReport(reportId: Int) {
        symptomDao.deleteReportById(reportId)
    }

    suspend fun insertAIRecommendation(reco: AIRecommendation) {
        aiDao.insertRecommendation(reco)
    }

    // Prepopulate starting sample alerts/data so that on first launch, the user sees a functional dashboard immediately!
    suspend fun prepopulateInitialData() {
        val existingAlerts = alertDao.getAllAlerts().firstOrNull() ?: emptyList()
        if (existingAlerts.isEmpty()) {
            // Add some realistic community health reports and test results
            alertDao.insertAlert(
                CommunityAlert(
                    title = "Excess Turbidity Alert",
                    description = "Recent flooding has raised turbidity levels in Sector 4 raw water up to 9.2 NTU. Local water treatment filters are operating at capacity.",
                    riskLevel = "MEDIUM",
                    affectedWards = "Sector 4",
                    timestamp = System.currentTimeMillis() - 7200000 // 2 hours ago
                )
            )
            alertDao.insertAlert(
                CommunityAlert(
                    title = "Suspected Cholera Vigilance",
                    description = "Dwellers near East River Ward are advised to boil municipal water. Heavy rainfalls caused temporary open sewage overflows near public well water channels.",
                    riskLevel = "HIGH",
                    affectedWards = "East River Ward",
                    timestamp = System.currentTimeMillis() - 14400000 // 4 hours ago
                )
            )

            // Insert initial default water log
            waterLogDao.insertLog(
                WaterTestLog(
                    locationSector = "Main Filtration Plant",
                    testerName = "Lead Sanitarian",
                    pH = 7.2f,
                    turbidity = 1.2f,
                    chlorineLevel = 1.5f,
                    tds = 220f,
                    eColiDetected = false,
                    notes = "Post-chlorination output is secure and compliant with standard WHO Guidelines.",
                    status = "SAFE",
                    timestamp = System.currentTimeMillis() - 18000000
                )
            )

            waterLogDao.insertLog(
                WaterTestLog(
                    locationSector = "East River Ward Pump #2",
                    testerName = "Volunteer Biologist",
                    pH = 6.2f,
                    turbidity = 6.4f,
                    chlorineLevel = 0.05f,
                    tds = 480f,
                    eColiDetected = true,
                    notes = "Positive rapid coliform strip. Retested with high risk indicator values.",
                    status = "DANGER",
                    timestamp = System.currentTimeMillis() - 15000000
                )
            )

            // Prepopulate some initial symptom reports
            symptomDao.insertReport(
                SymptomReport(
                    wardName = "East River Ward",
                    reporterName = "Anonymous Citizen",
                    hasDiarrhea = true,
                    hasFever = true,
                    hasVomiting = false,
                    hasCramps = true,
                    waterSource = "East River Well",
                    timestamp = System.currentTimeMillis() - 10000000
                )
            )
            symptomDao.insertReport(
                SymptomReport(
                    wardName = "East River Ward",
                    reporterName = "Citizen B",
                    hasDiarrhea = true,
                    hasFever = false,
                    hasVomiting = true,
                    hasCramps = true,
                    waterSource = "East River Well",
                    timestamp = System.currentTimeMillis() - 8000000
                )
            )
        }
    }
}
