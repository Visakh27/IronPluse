package com.ironpulse.fitness.domain

import com.ironpulse.fitness.data.local.entity.BodyMeasurementEntity
import com.ironpulse.fitness.data.local.entity.ExerciseEntity
import com.ironpulse.fitness.data.local.entity.RoutineEntity
import com.ironpulse.fitness.data.local.entity.RoutineExerciseEntity
import com.ironpulse.fitness.data.local.entity.WorkoutExerciseEntity
import com.ironpulse.fitness.data.local.entity.WorkoutSessionEntity
import com.ironpulse.fitness.data.local.entity.WorkoutSessionWithDetails
import com.ironpulse.fitness.data.local.entity.WorkoutSetEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAtEpochMs: Long,
    val exercises: List<ExerciseDto>,
    val routines: List<RoutineDto>,
    val routineExercises: List<RoutineExerciseDto>,
    val sessions: List<WorkoutSessionDto>,
    val workoutExercises: List<WorkoutExerciseDto>,
    val sets: List<WorkoutSetDto>,
    val bodyMeasurements: List<BodyMeasurementDto>
)

@Serializable
data class ExerciseDto(
    val id: Long,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val category: String,
    val isCustom: Boolean
)

@Serializable
data class RoutineDto(
    val id: Long,
    val name: String,
    val notes: String,
    val sortOrder: Int
)

@Serializable
data class RoutineExerciseDto(
    val id: Long,
    val routineId: Long,
    val exerciseId: Long,
    val sortOrder: Int,
    val targetSets: Int,
    val targetRepsMin: Int,
    val targetRepsMax: Int,
    val restSeconds: Int
)

@Serializable
data class WorkoutSessionDto(
    val id: Long,
    val routineId: Long?,
    val title: String,
    val startedAtEpochMs: Long,
    val finishedAtEpochMs: Long?,
    val notes: String
)

@Serializable
data class WorkoutExerciseDto(
    val id: Long,
    val sessionId: Long,
    val exerciseId: Long,
    val sortOrder: Int,
    val notes: String
)

@Serializable
data class WorkoutSetDto(
    val id: Long,
    val workoutExerciseId: Long,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val durationSeconds: Int?,
    val distanceMeters: Double?,
    val rpe: Double?,
    val setType: String,
    val isCompleted: Boolean,
    val isPr: Boolean
)

@Serializable
data class BodyMeasurementDto(
    val id: Long,
    val recordedAtEpochMs: Long,
    val weightKg: Double?,
    val bodyFatPct: Double?,
    val notes: String
)

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun toJson(
        exercises: List<ExerciseEntity>,
        routines: List<RoutineEntity>,
        routineExercises: List<RoutineExerciseEntity>,
        sessions: List<WorkoutSessionEntity>,
        workoutExercises: List<WorkoutExerciseEntity>,
        sets: List<WorkoutSetEntity>,
        bodyMeasurements: List<BodyMeasurementEntity>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): String {
        val payload = BackupPayload(
            exportedAtEpochMs = nowEpochMs,
            exercises = exercises.map {
                ExerciseDto(it.id, it.name, it.muscleGroup, it.equipment, it.category, it.isCustom)
            },
            routines = routines.map { RoutineDto(it.id, it.name, it.notes, it.sortOrder) },
            routineExercises = routineExercises.map {
                RoutineExerciseDto(
                    it.id, it.routineId, it.exerciseId, it.sortOrder,
                    it.targetSets, it.targetRepsMin, it.targetRepsMax, it.restSeconds
                )
            },
            sessions = sessions.map {
                WorkoutSessionDto(it.id, it.routineId, it.title, it.startedAtEpochMs, it.finishedAtEpochMs, it.notes)
            },
            workoutExercises = workoutExercises.map {
                WorkoutExerciseDto(it.id, it.sessionId, it.exerciseId, it.sortOrder, it.notes)
            },
            sets = sets.map {
                WorkoutSetDto(
                    it.id, it.workoutExerciseId, it.setNumber, it.weightKg, it.reps,
                    it.durationSeconds, it.distanceMeters, it.rpe, it.setType, it.isCompleted, it.isPr
                )
            },
            bodyMeasurements = bodyMeasurements.map {
                BodyMeasurementDto(it.id, it.recordedAtEpochMs, it.weightKg, it.bodyFatPct, it.notes)
            }
        )
        return json.encodeToString(payload)
    }

    fun fromJson(raw: String): BackupPayload = json.decodeFromString(raw)

    fun toCsv(sessions: List<WorkoutSessionWithDetails>): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Date,Workout,Exercise,MuscleGroup,SetNumber,SetType,WeightKg,Reps,RPE,IsCompleted,IsPR")
        sessions.forEach { sessionDetail ->
            val dateStr = sdf.format(Date(sessionDetail.session.startedAtEpochMs))
            val title = escapeCsv(sessionDetail.session.title)
            sessionDetail.exercises.sortedBy { it.workoutExercise.sortOrder }.forEach { ex ->
                val exName = escapeCsv(ex.exercise.name)
                val muscle = escapeCsv(ex.exercise.muscleGroup)
                ex.sets.sortedBy { it.setNumber }.forEach { s ->
                    sb.appendLine(
                        "$dateStr,$title,$exName,$muscle,${s.setNumber},${s.setType},${s.weightKg},${s.reps},${s.rpe ?: ""},${s.isCompleted},${s.isPr}"
                    )
                }
            }
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
