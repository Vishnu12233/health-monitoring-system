package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.AppDatabase
import com.example.data.database.HealthRepository
import com.example.ui.screens.AiGuardianTab
import com.example.ui.screens.DashboardTab
import com.example.ui.screens.HealthSurveyTab
import com.example.ui.screens.WaterLogsTab
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.HealthViewModel
import com.example.ui.viewmodel.HealthViewModelFactory

enum class NavigationScreen {
    DASHBOARD,
    WATER_LOGS,
    HEALTH_SURVEY,
    AI_GUARDIAN
}

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Room database bootstrapping and MVVM injection
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = HealthRepository(
            database.waterTestLogDao(),
            database.symptomReportDao(),
            database.communityAlertDao(),
            database.aiRecommendationDao()
        )
        val viewModelFactory = HealthViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[HealthViewModel::class.java]

        setContent {
            MyApplicationTheme {
                var currentScreen by remember { mutableStateOf(NavigationScreen.DASHBOARD) }
                val activeAlerts by viewModel.allAlerts.collectAsStateWithLifecycle()
                val unreadAlertCount = activeAlerts.count { !it.isResolved }

                Scaffold(
                    modifier = Modifier.fillMaxSize().testTag("app_scaffold"),
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = "HydroGuard",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                titleContentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("app_top_bar")
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            modifier = Modifier.testTag("app_bottom_bar"),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            NavigationBarItem(
                                selected = currentScreen == NavigationScreen.DASHBOARD,
                                onClick = { currentScreen = NavigationScreen.DASHBOARD },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (unreadAlertCount > 0) {
                                                Badge { Text("$unreadAlertCount") }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Home, contentDescription = "Dashboard")
                                    }
                                },
                                label = { Text("Alerts") },
                                modifier = Modifier.testTag("nav_tab_dashboard")
                            )

                            NavigationBarItem(
                                selected = currentScreen == NavigationScreen.WATER_LOGS,
                                onClick = { currentScreen = NavigationScreen.WATER_LOGS },
                                icon = { Icon(Icons.Default.List, contentDescription = "Water Records") },
                                label = { Text("Water Logs") },
                                modifier = Modifier.testTag("nav_tab_water_logs")
                            )

                            NavigationBarItem(
                                selected = currentScreen == NavigationScreen.HEALTH_SURVEY,
                                onClick = { currentScreen = NavigationScreen.HEALTH_SURVEY },
                                icon = { Icon(Icons.Default.Edit, contentDescription = "Symptom Logging") },
                                label = { Text("Symptom Survey") },
                                modifier = Modifier.testTag("nav_tab_health_survey")
                            )

                            NavigationBarItem(
                                selected = currentScreen == NavigationScreen.AI_GUARDIAN,
                                onClick = { currentScreen = NavigationScreen.AI_GUARDIAN },
                                icon = { Icon(Icons.Default.Info, contentDescription = "AI Guardian") },
                                label = { Text("AI Guardian") },
                                modifier = Modifier.testTag("nav_tab_ai_guardian")
                            )
                        }
                    }
                ) { innerPadding ->
                    when (currentScreen) {
                        NavigationScreen.DASHBOARD -> {
                            DashboardTab(
                                viewModel = viewModel,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                        NavigationScreen.WATER_LOGS -> {
                            WaterLogsTab(
                                viewModel = viewModel,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                        NavigationScreen.HEALTH_SURVEY -> {
                            HealthSurveyTab(
                                viewModel = viewModel,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                        NavigationScreen.AI_GUARDIAN -> {
                            AiGuardianTab(
                                viewModel = viewModel,
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                }
            }
        }
    }
}
