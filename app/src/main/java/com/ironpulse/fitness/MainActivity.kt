package com.ironpulse.fitness

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ironpulse.fitness.health.HealthConnectStatus
import com.ironpulse.fitness.ui.screens.ActiveWorkoutScreen
import com.ironpulse.fitness.ui.screens.DashboardScreen
import com.ironpulse.fitness.ui.screens.HistoryScreen
import com.ironpulse.fitness.ui.screens.ProgressScreen
import com.ironpulse.fitness.ui.screens.RoutinesScreen
import com.ironpulse.fitness.ui.screens.SettingsScreen
import com.ironpulse.fitness.ui.theme.IronPulseTheme
import com.ironpulse.fitness.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    WORKOUT("Workout", Icons.Rounded.FitnessCenter),
    HISTORY("History", Icons.Rounded.History),
    PROGRESS("Progress", Icons.Rounded.ShowChart),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: MainViewModel = viewModel()
            val prefs by vm.userPreferences.collectAsState()
            val exercises by vm.exercises.collectAsState()
            val routines by vm.routines.collectAsState()
            val completedSessions by vm.completedSessions.collectAsState()
            val activeSession by vm.activeSession.collectAsState()
            val bodyMeasurements by vm.bodyMeasurements.collectAsState()
            val healthState by vm.healthState.collectAsState()
            val restTimerState by vm.restTimerState.collectAsState()
            val selectedExerciseId by vm.selectedExerciseId.collectAsState()
            val exerciseProgress by vm.exerciseProgress.collectAsState()
            val personalRecords by vm.personalRecords.collectAsState()
            val previousSetsCache by vm.previousSetsCache.collectAsState()
            val statusMessage by vm.statusMessage.collectAsState()

            val scope = rememberCoroutineScope()
            val snackbarHostState = remember { SnackbarHostState() }
            var currentTab by remember { mutableStateOf(AppTab.HOME) }
            var showActiveWorkout by remember { mutableStateOf(false) }

            LaunchedEffect(activeSession) {
                vm.loadPreviousSetsForSession(activeSession)
            }

            LaunchedEffect(statusMessage) {
                statusMessage?.let {
                    snackbarHostState.showSnackbar(it)
                    vm.clearStatusMessage()
                }
            }

            // Notification permission for Android 13+ rest timer notification
            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            // Health Connect read-only permissions launcher
            val healthPermissionLauncher = rememberLauncherForActivityResult(
                contract = PermissionController.createRequestPermissionResultContract()
            ) {
                vm.refreshHealthStatusAndData()
            }

            val triggerHealthConnect: () -> Unit = {
                when (healthState.availability) {
                    HealthConnectStatus.AVAILABLE ->
                        healthPermissionLauncher.launch(vm.healthManager.readPermissions)
                    HealthConnectStatus.UPDATE_REQUIRED ->
                        vm.healthManager.openPlayStoreForHealthConnect()
                    HealthConnectStatus.UNAVAILABLE ->
                        vm.showMessage("Health Connect is unavailable on this device.")
                }
            }

            // Backup export/import via Storage Access Framework
            val exportJsonLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        runCatching {
                            val json = vm.buildJsonBackup()
                            contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                        }.onSuccess {
                            vm.showMessage("JSON backup saved")
                        }.onFailure {
                            vm.showMessage("Export failed: ${it.message}")
                        }
                    }
                }
            }

            val exportCsvLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("text/csv")
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        runCatching {
                            val csv = vm.buildCsvBackup()
                            contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
                        }.onSuccess {
                            vm.showMessage("CSV exported")
                        }.onFailure {
                            vm.showMessage("Export failed: ${it.message}")
                        }
                    }
                }
            }

            val importJsonLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        runCatching {
                            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        }.onSuccess { raw ->
                            if (!raw.isNullOrBlank()) vm.restoreJsonBackup(raw)
                        }.onFailure {
                            vm.showMessage("Could not read file")
                        }
                    }
                }
            }

            IronPulseTheme(themeMode = prefs.themeMode) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!showActiveWorkout) {
                            NavigationBar {
                                AppTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        if (showActiveWorkout && activeSession != null) {
                            ActiveWorkoutScreen(
                                session = activeSession,
                                exercises = exercises,
                                previousSetsCache = previousSetsCache,
                                restTimerState = restTimerState,
                                weightUnit = prefs.weightUnit,
                                onAddExercise = vm::addExerciseToActiveSession,
                                onCreateCustomExercise = vm::createCustomExercise,
                                onRemoveExercise = vm::removeExerciseFromSession,
                                onAddSet = vm::addSet,
                                onUpdateSet = vm::updateSet,
                                onDeleteSet = vm::deleteSet,
                                onStartRestTimer = { vm.startRestTimer() },
                                onAdjustRestTimer = vm::adjustRestTimer,
                                onStopRestTimer = vm::stopRestTimer,
                                onFinishWorkout = {
                                    vm.finishActiveWorkout { showActiveWorkout = false }
                                },
                                onDiscardWorkout = {
                                    vm.discardActiveWorkout { showActiveWorkout = false }
                                },
                                onBack = { showActiveWorkout = false }
                            )
                        } else {
                            when (currentTab) {
                                AppTab.HOME -> DashboardScreen(
                                    routines = routines,
                                    completedSessions = completedSessions,
                                    activeSession = activeSession,
                                    healthState = healthState,
                                    weightUnit = prefs.weightUnit,
                                    workoutsThisWeek = vm.computeWorkoutsThisWeek(completedSessions),
                                    weeklyVolumeKg = vm.computeWeeklyVolumeKg(completedSessions),
                                    onStartEmptyWorkout = {
                                        vm.startEmptyWorkout { showActiveWorkout = true }
                                    },
                                    onResumeWorkout = { showActiveWorkout = true },
                                    onStartRoutine = { id ->
                                        vm.startRoutine(id) { showActiveWorkout = true }
                                    },
                                    onConnectHealth = triggerHealthConnect,
                                    onOpenHealthSettings = { vm.healthManager.openHealthConnectSettings() },
                                    onRefreshHealth = { vm.refreshHealthStatusAndData() }
                                )

                                AppTab.WORKOUT -> RoutinesScreen(
                                    routines = routines,
                                    exercises = exercises,
                                    activeSession = activeSession,
                                    onStartEmptyWorkout = {
                                        vm.startEmptyWorkout { showActiveWorkout = true }
                                    },
                                    onResumeWorkout = { showActiveWorkout = true },
                                    onStartRoutine = { id ->
                                        vm.startRoutine(id) { showActiveWorkout = true }
                                    },
                                    onSaveRoutine = vm::saveRoutine,
                                    onDeleteRoutine = vm::deleteRoutine
                                )

                                AppTab.HISTORY -> HistoryScreen(
                                    sessions = completedSessions,
                                    weightUnit = prefs.weightUnit,
                                    onDeleteSession = vm::deleteCompletedSession
                                )

                                AppTab.PROGRESS -> ProgressScreen(
                                    exercises = exercises,
                                    selectedExerciseId = selectedExerciseId,
                                    exerciseProgress = exerciseProgress,
                                    personalRecords = personalRecords,
                                    bodyMeasurements = bodyMeasurements,
                                    weightUnit = prefs.weightUnit,
                                    onSelectExercise = vm::selectExerciseForProgress,
                                    onAddBodyMeasurement = vm::addBodyMeasurement
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    prefs = prefs,
                                    healthState = healthState,
                                    onSetWeightUnit = vm::setWeightUnit,
                                    onSetThemeMode = vm::setThemeMode,
                                    onSetDefaultRestSeconds = vm::setDefaultRestSeconds,
                                    onSetAutoStartRestTimer = vm::setAutoStartRestTimer,
                                    onSetVibrateOnTimerEnd = vm::setVibrateOnTimerEnd,
                                    onConnectHealth = triggerHealthConnect,
                                    onOpenHealthSettings = { vm.healthManager.openHealthConnectSettings() },
                                    onExportJson = { exportJsonLauncher.launch("ironpulse-backup.json") },
                                    onExportCsv = { exportCsvLauncher.launch("ironpulse-workouts.csv") },
                                    onImportJson = { importJsonLauncher.launch(arrayOf("application/json")) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
