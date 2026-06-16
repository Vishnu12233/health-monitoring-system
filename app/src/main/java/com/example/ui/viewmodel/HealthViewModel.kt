package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.database.AIRecommendation
import com.example.data.database.AppDatabase
import com.example.data.database.CommunityAlert
import com.example.data.database.HealthRepository
import com.example.data.database.SymptomReport
import com.example.data.database.WaterTestLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HealthViewModel(private val repository: HealthRepository) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.prepopulateInitialData()
        }
    }

    val allLogs: StateFlow<List<WaterTestLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReports: StateFlow<List<SymptomReport>> = repository.allReports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAlerts: StateFlow<List<CommunityAlert>> = repository.allAlerts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAIRecommendations: StateFlow<List<AIRecommendation>> = repository.allAIRecommendations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isGeminiLoading = MutableStateFlow(false)
    val isGeminiLoading: StateFlow<Boolean> = _isGeminiLoading.asStateFlow()

    private val _geminiError = MutableStateFlow<String?>(null)
    val geminiError: StateFlow<String?> = _geminiError.asStateFlow()

    fun insertWaterLog(
        sector: String,
        tester: String,
        ph: Float,
        turbidity: Float,
        chlorine: Float,
        tds: Float,
        eColi: Boolean,
        notes: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val status = when {
                eColi -> "DANGER"
                ph < 6.5f || ph > 8.5f || turbidity > 5.0f || chlorine < 0.2f || tds > 500f -> "MODERATE"
                else -> "SAFE"
            }
            val log = WaterTestLog(
                locationSector = sector,
                testerName = tester,
                pH = ph,
                turbidity = turbidity,
                chlorineLevel = chlorine,
                tds = tds,
                eColiDetected = eColi,
                notes = notes,
                status = status
            )
            repository.insertWaterLog(log)
        }
    }

    fun insertSymptomReport(
        ward: String,
        reporter: String,
        diarrhea: Boolean,
        fever: Boolean,
        vomit: Boolean,
        cramps: Boolean,
        source: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val report = SymptomReport(
                wardName = ward,
                reporterName = reporter.ifBlank { "Anonymous Citizen" },
                hasDiarrhea = diarrhea,
                hasFever = fever,
                hasVomiting = vomit,
                hasCramps = cramps,
                waterSource = source
            )
            repository.insertSymptomReport(report)
        }
    }

    fun resolveAlert(alertId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resolveAlert(alertId)
        }
    }

    fun deleteAlert(alertId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAlert(alertId)
        }
    }

    fun deleteWaterLog(logId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteWaterLog(logId)
        }
    }

    fun deleteSymptomReport(reportId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSymptomReport(reportId)
        }
    }

    // Call Gemini API utilizing custom contextual telemetry
    fun askGemini(userQuery: String) {
        viewModelScope.launch {
            _isGeminiLoading.value = true
            _geminiError.value = null

            try {
                val systemInstructionText = """
                    You are HydroGuard AI, a Smart Community Health Epidemiologist specialized in water quality parameters and water-borne infectious pathogens (e.g., Cholera, Typhoid, Cryptosporidiosis, Dysentery). 
                    Your job is to analyze community reports, diagnose water health parameters, suggest precise physical and chemical remediation solutions (boiling, chlorination proportions), and flag outbreak warnings.
                    
                    When answering, address:
                    1. Water Parameter Diagnosis: Analyze values of pH (6.5-8.5 ideal), Turbidity (<5.0 NTU ideal), Chlorine (0.2-2.0 ppm ideal), TDS (<500 ppm ideal), and E. Coli presence.
                    2. Remediation Advice: Provide exact boiling guidelines or liquid bleach dispensing instructions (e.g., 2 drops of 6% chlorine bleach per liter for clear water, 4 drops for cloudy water).
                    3. Pathogen profiles & risk vectors based on symptoms.
                    4. Outline clean, easy-to-read bulleted instructions. Keep recommendations professional, urgent but reassuring.
                """.trimIndent()

                // Compile situational context to make Gemini incredibly smart
                val currentAlerts = allAlerts.value.filter { !it.isResolved }
                val currentLogs = allLogs.value.take(3)
                val currentReports = allReports.value.take(5)

                val contextBuilder = StringBuilder()
                contextBuilder.append("Current Real-Time Community Environment Context:\n")
                contextBuilder.append("- Unresolved Alerts Count: ${currentAlerts.size}\n")
                if (currentAlerts.isNotEmpty()) {
                    contextBuilder.append("- Active Warnings: " + currentAlerts.joinToString { "${it.title} in ${it.affectedWards} (${it.riskLevel})" } + "\n")
                }
                if (currentLogs.isNotEmpty()) {
                    contextBuilder.append("- Recent Water Tests: " + currentLogs.joinToString { "${it.locationSector} (pH: ${it.pH}, Turbidity: ${it.turbidity}, E. Coli: ${it.eColiDetected})" } + "\n")
                }
                if (currentReports.isNotEmpty()) {
                    contextBuilder.append("- Symptomatic Trends: " + currentReports.joinToString { "${it.wardName} (Diarrhea: ${it.hasDiarrhea}, Fever: ${it.hasFever})" } + "\n")
                }
                contextBuilder.append("\nUser Request: $userQuery")

                val fullPrompt = contextBuilder.toString()

                val responseText = withContext(Dispatchers.IO) {
                    val apiKey = BuildConfig.GEMINI_API_KEY
                    if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                        return@withContext "API Configuration Notice:\nNo valid Gemini API Key detected. Please secure HydroGuard with your personal key in the AI Studio Secrets panel.\n\nDemonstration Analysis:\nYour symptoms of severe cramps and diarrhea paired with elevated water turbidity indicate potential G. lamblia or Coliform contamination. Recommend filtering water and boiling at rolling point for at least 1 minute."
                    }

                    val request = GenerateContentRequest(
                        contents = listOf(
                            Content(parts = listOf(Part(text = fullPrompt)))
                        ),
                        systemInstruction = Content(parts = listOf(Part(text = systemInstructionText)))
                    )

                    val response = RetrofitClient.service.generateContent(apiKey, request)
                    response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                        ?: "No response generated. Please double-check network connection."
                }

                // Persist recommendation history in localized database
                withContext(Dispatchers.IO) {
                    repository.insertAIRecommendation(
                        AIRecommendation(
                            queryPrompt = userQuery,
                            answerText = responseText
                        )
                    )
                }

            } catch (e: Exception) {
                _geminiError.value = "Unable to connect: ${e.localizedMessage}"
            } finally {
                _isGeminiLoading.value = false
            }
        }
    }
}

class HealthViewModelFactory(private val repository: HealthRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HealthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HealthViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
