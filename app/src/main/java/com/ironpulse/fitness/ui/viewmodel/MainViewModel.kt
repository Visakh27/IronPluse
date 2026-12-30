package com.ironpulse.fitness.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ironpulse.fitness.IronPulseApp
import com.ironpulse.fitness.data.local.entity.BodyMeasurementEntity
import com.ironpulse.fitness.data.local.entity.ExerciseEntity
import com.ironpulse.fitness.data.local.entity.HistoricalSetRecord
import com.ironpulse.fitness.data.local.entity.RoutineEntity
import com.ironpulse.fitness.data.local.entity.RoutineWithExercises
import com.ironpulse.fitness.data.local.entity.WorkoutExerciseEntity
import com.ironpulse.fitness.data.local.entity.WorkoutSessionWithDetails
import com.ironpulse.fitness.data.local.entity.WorkoutSetEntity
import com.ironpulse.fitness.data.preferences.ThemeMode
import com.ironpulse.fitness.data.preferences.UserPreferences
import com.ironpulse.fitness.data.preferences.WeightUnit
import com.ironpulse.fitness.data.repository.ExerciseProgressPoint
import com.ironpulse.fitness.data.repository.PersonalRecordSummary
import com.ironpulse.fitness.health.HealthConnectStatus
import com.ironpulse.fitness.health.HealthSnapshot
import com.ironpulse.fitness.service.RestTimerService
import com.ironpulse.fitness.service.RestTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HealthUiState(
    val availability: HealthConnectStatus = HealthConnectStatus.UNAVAILABLE,
    val hasAllPermissions: Boolean = false,
    val grantedCount: Int = 0,
    val totalCount: Int = 8,
    val isLoading: Boolean = false,
    val snapshot: HealthSnapshot? = null,
    val errorMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as IronPulseApp).container
    private val workoutRepo = container.workoutRepository
    private val prefsRepo = container.preferencesRepository
    val healthManager = container.healthConnectManager

    val userPreferences: StateFlow<UserPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val exercises: StateFlow<List<ExerciseEntity>> = workoutRepo.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routines: StateFlow<List<RoutineWithExercises>> = workoutRepo.routines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedSessions: StateFlow<List<WorkoutSessionWithDetails>> = workoutRepo.completedSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<WorkoutSessionWithDetails?> = workoutRepo.activeSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val bodyMeasurements: StateFlow<List<BodyMeasurementEntity>> = workoutRepo.bodyMeasurements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val restTimerState: StateFlow<RestTimerState> = RestTimerService.timerState

    private val _healthState = MutableStateFlow(HealthUiState())
    val healthState: StateFlow<HealthUiState> = _healthState.asStateFlow()

    private val _selectedExerciseId = MutableStateFlow<Long?>(null)
    val selectedExerciseId: StateFlow<Long?> = _selectedExerciseId.asStateFlow()

    private val _exerciseProgress = MutableStateFlow<List<ExerciseProgressPoint>>(emptyList())
    val exerciseProgress: StateFlow<List<ExerciseProgressPoint>> = _exerciseProgress.asStateFlow()

    private val _personalRecords = MutableStateFlow<List<PersonalRecordSummary>>(emptyList())
    val personalRecords: StateFlow<List<PersonalRecordSummary>> = _personalRecords.asStateFlow()

    private val _previousSetsCache = MutableStateFlow<Map<Long, List<HistoricalSetRecord>>>(emptyMap())
    val previousSetsCache: StateFlow<Map<Long, List<HistoricalSetRecord>>> = _previousSetsCache.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        refreshHealthStatusAndData()
        refreshPersonalRecords()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    // --- Health Connect (Read-only) ---
    fun refreshHealthStatusAndData() {
        viewModelScope.launch {
            val status = healthManager.getAvailabilityStatus()
            val grantedCount = if (status == HealthConnectStatus.AVAILABLE) {
                healthManager.getGrantedPermissionCount()
            } else 0
            val total = healthManager.readPermissions.size
            val hasAll = grantedCount >= total && total > 0

            _healthState.value = _healthState.value.copy(
                availability = status,
                hasAllPermissions = hasAll,
                grantedCount = grantedCount,
                totalCount = total,
                errorMessage = null
            )

            if (status == HealthConnectStatus.AVAILABLE && grantedCount > 0) {
                _healthState.value = _healthState.value.copy(isLoading = true)
                val result = healthManager.readTodaySnapshot()
                result.onSuccess { snapshot ->
                    _healthState.value = _healthState.value.copy(
                        isLoading = false,
                        snapshot = snapshot,
                        errorMessage = null
                    )
                    prefsRepo.setLastHealthSyncEpochMs(snapshot.fetchedAtEpochMs)
                }.onFailure { err ->
                    _healthState.value = _healthState.value.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Unable to read Health Connect data."
                    )
                }
            }
        }
    }

    // --- Workouts & Active Session ---
    fun startEmptyWorkout(onStarted: () -> Unit = {}) {
        viewModelScope.launch {
            workoutRepo.startEmptyWorkout()
            onStarted()
        }
    }

    fun startRoutine(routineId: Long, onStarted: () -> Unit = {}) {
        viewModelScope.launch {
            workoutRepo.startWorkoutFromRoutine(routineId)
            onStarted()
        }
    }

    fun loadPreviousSetsForSession(session: WorkoutSessionWithDetails?) {
        if (session == null) return
        viewModelScope.launch {
            val map = mutableMapOf<Long, List<HistoricalSetRecord>>()
            session.exercises.forEach { ex ->
                map[ex.exercise.id] = workoutRepo.getLastSessionSetsForExercise(
                    exerciseId = ex.exercise.id,
                    excludeSessionId = session.session.id
                )
            }
            _previousSetsCache.value = map
        }
    }

    fun addExerciseToActiveSession(exerciseId: Long) {
        viewModelScope.launch {
            val session = activeSession.value ?: return@launch
            workoutRepo.addExerciseToSession(session.session.id, exerciseId)
        }
    }

    fun removeExerciseFromSession(workoutExercise: WorkoutExerciseEntity) {
        viewModelScope.launch {
            workoutRepo.removeExerciseFromSession(workoutExercise)
        }
    }

    fun addSet(workoutExerciseId: Long) {
        viewModelScope.launch {
            workoutRepo.addSetToWorkoutExercise(workoutExerciseId)
        }
    }

    fun updateSet(set: WorkoutSetEntity, exerciseId: Long, sessionId: Long, wasCompletedBefore: Boolean) {
        viewModelScope.launch {
            workoutRepo.updateSet(set, exerciseId, sessionId)
            if (set.isCompleted && !wasCompletedBefore && userPreferences.value.autoStartRestTimer) {
                RestTimerService.start(
                    getApplication(),
                    userPreferences.value.defaultRestSeconds,
                    userPreferences.value.vibrateOnTimerEnd
                )
            }
        }
    }

    fun deleteSet(set: WorkoutSetEntity) {
        viewModelScope.launch {
            workoutRepo.deleteSet(set)
        }
    }

    fun updateSessionTitle(sessionId: Long, title: String) {
        viewModelScope.launch {
            workoutRepo.updateSessionTitle(sessionId, title)
        }
    }

    fun finishActiveWorkout(onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            val session = activeSession.value ?: return@launch
            workoutRepo.finishSession(session.session.id)
            RestTimerService.stop(getApplication())
            refreshPersonalRecords()
            _selectedExerciseId.value?.let { selectExerciseForProgress(it) }
            _statusMessage.value = "Workout saved!"
            onFinished()
        }
    }

    fun discardActiveWorkout(onDiscarded: () -> Unit = {}) {
        viewModelScope.launch {
            val session = activeSession.value ?: return@launch
            workoutRepo.discardSession(session.session.id)
            RestTimerService.stop(getApplication())
            onDiscarded()
        }
    }

    fun deleteCompletedSession(sessionId: Long) {
        viewModelScope.launch {
            workoutRepo.discardSession(sessionId)
            refreshPersonalRecords()
            _statusMessage.value = "Workout deleted"
        }
    }

    // --- Rest Timer ---
    fun startRestTimer(seconds: Int = userPreferences.value.defaultRestSeconds) {
        RestTimerService.start(getApplication(), seconds, userPreferences.value.vibrateOnTimerEnd)
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        RestTimerService.addTime(getApplication(), deltaSeconds)
    }

    fun stopRestTimer() {
        RestTimerService.stop(getApplication())
    }

    // --- Routines & Exercises ---
    fun createCustomExercise(name: String, muscleGroup: String, equipment: String, category: String) {
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            workoutRepo.addCustomExercise(name, muscleGroup, equipment, category)
            _statusMessage.value = "Added $name"
        }
    }

    fun saveRoutine(routineId: Long?, name: String, notes: String, exerciseIds: List<Long>) {
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            workoutRepo.createOrUpdateRoutine(routineId, name, notes, exerciseIds)
            _statusMessage.value = if (routineId == null) "Routine created" else "Routine updated"
        }
    }

    fun deleteRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            workoutRepo.deleteRoutine(routine)
            _statusMessage.value = "Routine deleted"
        }
    }

    // --- Progress & Body Measurements ---
    fun selectExerciseForProgress(exerciseId: Long) {
        _selectedExerciseId.value = exerciseId
        viewModelScope.launch {
            _exerciseProgress.value = workoutRepo.getExerciseProgress(exerciseId)
        }
    }

    fun refreshPersonalRecords() {
        viewModelScope.launch {
            _personalRecords.value = workoutRepo.getPersonalRecords()
        }
    }

    fun addBodyMeasurement(weightKg: Double?, bodyFatPct: Double?, notes: String = "") {
        viewModelScope.launch {
            workoutRepo.addBodyMeasurement(weightKg, bodyFatPct, notes)
            _statusMessage.value = "Measurement logged"
        }
    }

    fun deleteBodyMeasurement(item: BodyMeasurementEntity) {
        viewModelScope.launch {
            workoutRepo.deleteBodyMeasurement(item)
        }
    }

    // --- Preferences ---
    fun setWeightUnit(unit: WeightUnit) {
        viewModelScope.launch { prefsRepo.setWeightUnit(unit) }
    }

    fun setDefaultRestSeconds(seconds: Int) {
        viewModelScope.launch { prefsRepo.setDefaultRestSeconds(seconds) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setAutoStartRestTimer(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoStartRestTimer(enabled) }
    }

    fun setVibrateOnTimerEnd(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setVibrateOnTimerEnd(enabled) }
    }

    // --- Backup ---
    suspend fun buildJsonBackup(): String = workoutRepo.exportJson()

    suspend fun buildCsvBackup(): String = workoutRepo.exportCsv(completedSessions.value)

    fun restoreJsonBackup(raw: String) {
        viewModelScope.launch {
            runCatching {
                workoutRepo.importJson(raw)
                refreshPersonalRecords()
            }.onSuccess {
                _statusMessage.value = "Backup restored"
            }.onFailure { err ->
                _statusMessage.value = "Import failed: ${err.message}"
            }
        }
    }

    // --- Stats helpers ---
    fun computeWorkoutsThisWeek(sessions: List<WorkoutSessionWithDetails>): Int {
        val zone = ZoneId.systemDefault()
        val weekStart = LocalDate.now(zone).minusDays(6).atStartOfDay(zone).toInstant()
        return sessions.count { Instant.ofEpochMilli(it.session.startedAtEpochMs) >= weekStart }
    }

    fun computeWeeklyVolumeKg(sessions: List<WorkoutSessionWithDetails>): Double {
        val zone = ZoneId.systemDefault()
        val weekStart = LocalDate.now(zone).minusDays(6).atStartOfDay(zone).toInstant()
        return sessions
            .filter { Instant.ofEpochMilli(it.session.startedAtEpochMs) >= weekStart }
            .sumOf { session ->
                session.exercises.sumOf { ex ->
                    ex.sets.filter { it.isCompleted && it.weightKg > 0 && it.reps > 0 }
                        .sumOf { it.weightKg * it.reps }
                }
            }
    }
}
