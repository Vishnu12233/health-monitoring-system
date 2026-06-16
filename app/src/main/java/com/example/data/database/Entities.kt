package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "water_test_logs")
data class WaterTestLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val locationSector: String,
    val testerName: String,
    val pH: Float,            // ideal 6.5 - 8.5
    val turbidity: Float,     // ideal < 5 NTU
    val chlorineLevel: Float, // ideal 0.2 - 2.0 ppm
    val tds: Float,           // ideal < 500 ppm (Total Dissolved Solids)
    val eColiDetected: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = "",
    val status: String        // "SAFE", "MODERATE", "DANGER"
)

@Entity(tableName = "symptom_reports")
data class SymptomReport(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val wardName: String,
    val reporterName: String = "Anonymous Citizen",
    val hasDiarrhea: Boolean,
    val hasFever: Boolean,
    val hasVomiting: Boolean,
    val hasCramps: Boolean,
    val waterSource: String = "Tap Water",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "community_alerts")
data class CommunityAlert(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val riskLevel: String, // "LOW", "MEDIUM", "HIGH", "CRITICAL"
    val affectedWards: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isResolved: Boolean = false
)

@Entity(tableName = "ai_recommendations")
data class AIRecommendation(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val queryPrompt: String,
    val answerText: String,
    val timestamp: Long = System.currentTimeMillis()
)
