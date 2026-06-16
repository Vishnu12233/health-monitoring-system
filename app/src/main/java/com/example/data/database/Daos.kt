package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterTestLogDao {
    @Query("SELECT * FROM water_test_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<WaterTestLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WaterTestLog): Long

    @Query("DELETE FROM water_test_logs WHERE id = :id")
    suspend fun deleteLogById(id: Int)
}

@Dao
interface SymptomReportDao {
    @Query("SELECT * FROM symptom_reports ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<SymptomReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: SymptomReport): Long

    @Query("DELETE FROM symptom_reports WHERE id = :id")
    suspend fun deleteReportById(id: Int)
}

@Dao
interface CommunityAlertDao {
    @Query("SELECT * FROM community_alerts ORDER BY timestamp DESC")
    fun getAllAlerts(): Flow<List<CommunityAlert>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: CommunityAlert): Long

    @Query("UPDATE community_alerts SET isResolved = 1 WHERE id = :id")
    suspend fun resolveAlertById(id: Int)

    @Query("DELETE FROM community_alerts WHERE id = :id")
    suspend fun deleteAlertById(id: Int)
}

@Dao
interface AIRecommendationDao {
    @Query("SELECT * FROM ai_recommendations ORDER BY timestamp DESC")
    fun getAllRecommendations(): Flow<List<AIRecommendation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecommendation(reco: AIRecommendation): Long
}
