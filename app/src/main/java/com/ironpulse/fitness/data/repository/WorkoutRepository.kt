package com.ironpulse.fitness.data.repository

import androidx.room.withTransaction
import com.ironpulse.fitness.data.local.IronPulseDatabase
import com.ironpulse.fitness.data.local.entity.BodyMeasurementEntity
import com.ironpulse.fitness.data.local.entity.ExerciseEntity
import com.ironpulse.fitness.data.local.entity.HistoricalSetRecord
import com.ironpulse.fitness.data.local.entity.RoutineEntity
import com.ironpulse.fitness.data.local.entity.RoutineExerciseEntity
import com.ironpulse.fitness.data.local.entity.RoutineWithExercises
import com.ironpulse.fitness.data.local.entity.SetType
import com.ironpulse.fitness.data.local.entity.WorkoutExerciseEntity
import com.ironpulse.fitness.data.local.entity.WorkoutSessionEntity
import com.ironpulse.fitness.data.local.entity.WorkoutSessionWithDetails
import com.ironpulse.fitness.data.local.entity.WorkoutSetEntity
import com.ironpulse.fitness.domain.BackupPayload
import com.ironpulse.fitness.domain.BackupSerializer
import com.ironpulse.fitness.domain.OneRmCalculator
import com.ironpulse.fitness.domain.PrDetector
import kotlinx.coroutines.flow.Flow

data class ExerciseProgressPoint(
    val epochMs: Long,
    val bestOneRmKg: Double,
    val maxWeightKg: Double,
    val totalVolumeKg: Double
)

data class PersonalRecordSummary(
    val exerciseId: Long,
    val exerciseName: String,
    val muscleGroup: String,
    val bestWeightKg: Double,
    val bestRepsAtMax: Int,
    val bestOneRmKg: Double,
    val achievedAtEpochMs: Long
)

class WorkoutRepository(private val db: IronPulseDatabase) {
    private val exerciseDao = db.exerciseDao()
    private val routineDao = db.routineDao()
    private val workoutDao = db.workoutDao()
    private val bodyDao = db.bodyMeasurementDao()

    val exercises: Flow<List<ExerciseEntity>> = exerciseDao.observeAllExercises()
    val routines: Flow<List<RoutineWithExercises>> = routineDao.observeRoutinesWithExercises()
    val completedSessions: Flow<List<WorkoutSessionWithDetails>> = workoutDao.observeCompletedSessions()
    val activeSession: Flow<WorkoutSessionWithDetails?> = workoutDao.observeActiveSession()
    val bodyMeasurements: Flow<List<BodyMeasurementEntity>> = bodyDao.observeAll()

    fun observeSession(sessionId: Long): Flow<WorkoutSessionWithDetails?> =
        workoutDao.observeSessionById(sessionId)

    suspend fun addCustomExercise(
        name: String,
        muscleGroup: String,
        equipment: String,
        category: String
    ): Long {
        return exerciseDao.insert(
            ExerciseEntity(
                name = name.trim(),
                muscleGroup = muscleGroup.trim(),
                equipment = equipment.trim(),
                category = category,
                isCustom = true
            )
        )
    }

    suspend fun createOrUpdateRoutine(
        routineId: Long?,
        name: String,
        notes: String,
        exerciseIds: List<Long>
    ): Long {
        return db.withTransaction {
            val id = if (routineId == null || routineId == 0L) {
                val count = routineDao.getAllRoutines().size
                routineDao.insertRoutine(RoutineEntity(name = name.trim(), notes = notes.trim(), sortOrder = count))
            } else {
                val existing = routineDao.getRoutineWithExercises(routineId)?.routine
                routineDao.updateRoutine(
                    RoutineEntity(
                        id = routineId,
                        name = name.trim(),
                        notes = notes.trim(),
                        sortOrder = existing?.sortOrder ?: 0
                    )
                )
                routineDao.clearRoutineExercises(routineId)
                routineId
            }

            val items = exerciseIds.mapIndexed { idx, exId ->
                RoutineExerciseEntity(
                    routineId = id,
                    exerciseId = exId,
                    sortOrder = idx,
                    targetSets = 3,
                    targetRepsMin = 8,
                    targetRepsMax = 12,
                    restSeconds = 90
                )
            }
            routineDao.insertRoutineExercises(items)
            id
        }
    }

    suspend fun deleteRoutine(routine: RoutineEntity) {
        routineDao.deleteRoutine(routine)
    }

    suspend fun startEmptyWorkout(title: String = "Quick Workout"): Long {
        val existing = workoutDao.getActiveSession()
        if (existing != null) return existing.session.id
        return workoutDao.insertSession(
            WorkoutSessionEntity(
                title = title,
                startedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun startWorkoutFromRoutine(routineId: Long): Long {
        val existing = workoutDao.getActiveSession()
        if (existing != null) return existing.session.id

        val routineWithEx = routineDao.getRoutineWithExercises(routineId) ?: return startEmptyWorkout()
        return db.withTransaction {
            val sessionId = workoutDao.insertSession(
                WorkoutSessionEntity(
                    routineId = routineId,
                    title = routineWithEx.routine.name,
                    startedAtEpochMs = System.currentTimeMillis()
                )
            )
            routineWithEx.exercises.sortedBy { it.routineExercise.sortOrder }.forEachIndexed { idx, item ->
                val weId = workoutDao.insertWorkoutExercise(
                    WorkoutExerciseEntity(
                        sessionId = sessionId,
                        exerciseId = item.exercise.id,
                        sortOrder = idx
                    )
                )
                val previous = getLastSessionSetsForExercise(item.exercise.id, sessionId)
                val sets = (1..item.routineExercise.targetSets).map { setNum ->
                    val prev = previous.getOrNull(setNum - 1)
                    WorkoutSetEntity(
                        workoutExerciseId = weId,
                        setNumber = setNum,
                        weightKg = prev?.weightKg ?: 0.0,
                        reps = prev?.reps ?: item.routineExercise.targetRepsMin,
                        setType = SetType.WORKING.name,
                        isCompleted = false
                    )
                }
                workoutDao.insertSets(sets)
            }
            sessionId
        }
    }

    suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long) {
        db.withTransaction {
            val order = workoutDao.countExercisesInSession(sessionId)
            val weId = workoutDao.insertWorkoutExercise(
                WorkoutExerciseEntity(
                    sessionId = sessionId,
                    exerciseId = exerciseId,
                    sortOrder = order
                )
            )
            val prev = getLastSessionSetsForExercise(exerciseId, sessionId).firstOrNull()
            workoutDao.insertSet(
                WorkoutSetEntity(
                    workoutExerciseId = weId,
                    setNumber = 1,
                    weightKg = prev?.weightKg ?: 0.0,
                    reps = prev?.reps ?: 8,
                    setType = SetType.WORKING.name,
                    isCompleted = false
                )
            )
        }
    }

    suspend fun removeExerciseFromSession(workoutExercise: WorkoutExerciseEntity) {
        workoutDao.deleteWorkoutExercise(workoutExercise)
    }

    suspend fun addSetToWorkoutExercise(workoutExerciseId: Long) {
        val existing = workoutDao.getSetsForWorkoutExercise(workoutExerciseId)
        val last = existing.lastOrNull()
        workoutDao.insertSet(
            WorkoutSetEntity(
                workoutExerciseId = workoutExerciseId,
                setNumber = (existing.maxOfOrNull { it.setNumber } ?: 0) + 1,
                weightKg = last?.weightKg ?: 0.0,
                reps = last?.reps ?: 8,
                setType = SetType.WORKING.name,
                isCompleted = false
            )
        )
    }

    suspend fun updateSet(set: WorkoutSetEntity, exerciseId: Long, sessionId: Long) {
        val isPr = if (set.isCompleted) {
            val history = workoutDao.getPreviousSetsForExercise(exerciseId, sessionId)
            PrDetector.isPersonalRecord(set.weightKg, set.reps, set.setType, history)
        } else {
            false
        }
        workoutDao.updateSet(set.copy(isPr = isPr))
    }

    suspend fun deleteSet(set: WorkoutSetEntity) {
        workoutDao.deleteSet(set)
    }

    suspend fun updateSessionTitle(sessionId: Long, title: String) {
        val session = workoutDao.getSessionById(sessionId)?.session ?: return
        workoutDao.updateSession(session.copy(title = title.trim().ifEmpty { session.title }))
    }

    suspend fun updateSessionNotes(sessionId: Long, notes: String) {
        val session = workoutDao.getSessionById(sessionId)?.session ?: return
        workoutDao.updateSession(session.copy(notes = notes))
    }

    suspend fun finishSession(sessionId: Long) {
        val session = workoutDao.getSessionById(sessionId)?.session ?: return
        workoutDao.updateSession(session.copy(finishedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun discardSession(sessionId: Long) {
        val session = workoutDao.getSessionById(sessionId)?.session ?: return
        workoutDao.deleteSession(session)
    }

    suspend fun getLastSessionSetsForExercise(
        exerciseId: Long,
        excludeSessionId: Long
    ): List<HistoricalSetRecord> {
        val allPrev = workoutDao.getPreviousSetsForExercise(exerciseId, excludeSessionId)
        val latestSessionId = allPrev.firstOrNull()?.sessionId ?: return emptyList()
        return allPrev.filter { it.sessionId == latestSessionId }
    }

    suspend fun getExerciseProgress(exerciseId: Long): List<ExerciseProgressPoint> {
        val records = workoutDao.getCompletedSetsForExercise(exerciseId)
            .filter { it.setType != SetType.WARMUP.name && it.weightKg > 0.0 && it.reps > 0 }

        return records
            .groupBy { it.sessionId }
            .mapNotNull { (_, sets) ->
                val epochMs = sets.firstOrNull()?.startedAtEpochMs ?: return@mapNotNull null
                val bestOneRm = sets.maxOf { OneRmCalculator.estimateOneRm(it.weightKg, it.reps) }
                val maxWeight = sets.maxOf { it.weightKg }
                val volume = sets.sumOf { it.weightKg * it.reps }
                ExerciseProgressPoint(epochMs, bestOneRm, maxWeight, volume)
            }
            .sortedBy { it.epochMs }
    }

    suspend fun getPersonalRecords(): List<PersonalRecordSummary> {
        val allExercises = exerciseDao.getAllExercises()
        return allExercises.mapNotNull { ex ->
            val sets = workoutDao.getCompletedSetsForExercise(ex.id)
                .filter { it.setType != SetType.WARMUP.name && it.weightKg > 0.0 && it.reps > 0 }
            if (sets.isEmpty()) return@mapNotNull null

            val bestOneRmSet = sets.maxBy { OneRmCalculator.estimateOneRm(it.weightKg, it.reps) }
            val bestWeightSet = sets.maxBy { it.weightKg }
            PersonalRecordSummary(
                exerciseId = ex.id,
                exerciseName = ex.name,
                muscleGroup = ex.muscleGroup,
                bestWeightKg = bestWeightSet.weightKg,
                bestRepsAtMax = bestWeightSet.reps,
                bestOneRmKg = OneRmCalculator.estimateOneRm(bestOneRmSet.weightKg, bestOneRmSet.reps),
                achievedAtEpochMs = bestOneRmSet.startedAtEpochMs
            )
        }.sortedByDescending { it.achievedAtEpochMs }
    }

    suspend fun addBodyMeasurement(weightKg: Double?, bodyFatPct: Double?, notes: String = "") {
        if (weightKg == null && bodyFatPct == null) return
        bodyDao.insert(
            BodyMeasurementEntity(
                recordedAtEpochMs = System.currentTimeMillis(),
                weightKg = weightKg,
                bodyFatPct = bodyFatPct,
                notes = notes.trim()
            )
        )
    }

    suspend fun deleteBodyMeasurement(item: BodyMeasurementEntity) {
        bodyDao.delete(item)
    }

    suspend fun exportJson(): String {
        return BackupSerializer.toJson(
            exercises = exerciseDao.getAllExercises(),
            routines = routineDao.getAllRoutines(),
            routineExercises = routineDao.getAllRoutineExercises(),
            sessions = workoutDao.getAllSessions(),
            workoutExercises = workoutDao.getAllWorkoutExercises(),
            sets = workoutDao.getAllWorkoutSets(),
            bodyMeasurements = bodyDao.getAll()
        )
    }

    suspend fun exportCsv(completed: List<WorkoutSessionWithDetails>): String {
        return BackupSerializer.toCsv(completed)
    }

    suspend fun importJson(raw: String) {
        val payload: BackupPayload = BackupSerializer.fromJson(raw)
        db.withTransaction {
            db.clearAllTables()
            payload.exercises.forEach {
                exerciseDao.insert(
                    ExerciseEntity(it.id, it.name, it.muscleGroup, it.equipment, it.category, it.isCustom)
                )
            }
            payload.routines.forEach {
                routineDao.insertRoutine(RoutineEntity(it.id, it.name, it.notes, it.sortOrder))
            }
            routineDao.insertRoutineExercises(
                payload.routineExercises.map {
                    RoutineExerciseEntity(
                        it.id, it.routineId, it.exerciseId, it.sortOrder,
                        it.targetSets, it.targetRepsMin, it.targetRepsMax, it.restSeconds
                    )
                }
            )
            payload.sessions.forEach {
                workoutDao.insertSession(
                    WorkoutSessionEntity(it.id, it.routineId, it.title, it.startedAtEpochMs, it.finishedAtEpochMs, it.notes)
                )
            }
            payload.workoutExercises.forEach {
                workoutDao.insertWorkoutExercise(
                    WorkoutExerciseEntity(it.id, it.sessionId, it.exerciseId, it.sortOrder, it.notes)
                )
            }
            workoutDao.insertSets(
                payload.sets.map {
                    WorkoutSetEntity(
                        it.id, it.workoutExerciseId, it.setNumber, it.weightKg, it.reps,
                        it.durationSeconds, it.distanceMeters, it.rpe, it.setType, it.isCompleted, it.isPr
                    )
                }
            )
            payload.bodyMeasurements.forEach {
                bodyDao.insert(BodyMeasurementEntity(it.id, it.recordedAtEpochMs, it.weightKg, it.bodyFatPct, it.notes))
            }
        }
    }
}
