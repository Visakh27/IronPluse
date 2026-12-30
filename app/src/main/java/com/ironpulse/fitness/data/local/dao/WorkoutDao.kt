package com.ironpulse.fitness.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ironpulse.fitness.data.local.entity.HistoricalSetRecord
import com.ironpulse.fitness.data.local.entity.WorkoutExerciseEntity
import com.ironpulse.fitness.data.local.entity.WorkoutSessionEntity
import com.ironpulse.fitness.data.local.entity.WorkoutSessionWithDetails
import com.ironpulse.fitness.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE finishedAtEpochMs IS NOT NULL ORDER BY startedAtEpochMs DESC")
    fun observeCompletedSessions(): Flow<List<WorkoutSessionWithDetails>>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE finishedAtEpochMs IS NULL ORDER BY startedAtEpochMs DESC LIMIT 1")
    fun observeActiveSession(): Flow<WorkoutSessionWithDetails?>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE finishedAtEpochMs IS NULL ORDER BY startedAtEpochMs DESC LIMIT 1")
    suspend fun getActiveSession(): WorkoutSessionWithDetails?

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId")
    fun observeSessionById(sessionId: Long): Flow<WorkoutSessionWithDetails?>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId")
    suspend fun getSessionById(sessionId: Long): WorkoutSessionWithDetails?

    @Query("SELECT * FROM workout_sessions ORDER BY startedAtEpochMs ASC")
    suspend fun getAllSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_exercises ORDER BY sessionId ASC, sortOrder ASC")
    suspend fun getAllWorkoutExercises(): List<WorkoutExerciseEntity>

    @Query("SELECT * FROM workout_sets ORDER BY workoutExerciseId ASC, setNumber ASC")
    suspend fun getAllWorkoutSets(): List<WorkoutSetEntity>

    @Query(
        """
        SELECT s.id AS sessionId,
               s.startedAtEpochMs AS startedAtEpochMs,
               ws.weightKg AS weightKg,
               ws.reps AS reps,
               ws.setType AS setType,
               ws.isCompleted AS isCompleted,
               ws.isPr AS isPr
        FROM workout_sets ws
        INNER JOIN workout_exercises we ON ws.workoutExerciseId = we.id
        INNER JOIN workout_sessions s ON we.sessionId = s.id
        WHERE we.exerciseId = :exerciseId
          AND s.finishedAtEpochMs IS NOT NULL
          AND ws.isCompleted = 1
        ORDER BY s.startedAtEpochMs ASC, ws.setNumber ASC
        """
    )
    suspend fun getCompletedSetsForExercise(exerciseId: Long): List<HistoricalSetRecord>

    @Query(
        """
        SELECT s.id AS sessionId,
               s.startedAtEpochMs AS startedAtEpochMs,
               ws.weightKg AS weightKg,
               ws.reps AS reps,
               ws.setType AS setType,
               ws.isCompleted AS isCompleted,
               ws.isPr AS isPr
        FROM workout_sets ws
        INNER JOIN workout_exercises we ON ws.workoutExerciseId = we.id
        INNER JOIN workout_sessions s ON we.sessionId = s.id
        WHERE we.exerciseId = :exerciseId
          AND s.finishedAtEpochMs IS NOT NULL
          AND ws.isCompleted = 1
          AND s.id != :excludeSessionId
        ORDER BY s.startedAtEpochMs DESC, ws.setNumber ASC
        """
    )
    suspend fun getPreviousSetsForExercise(
        exerciseId: Long,
        excludeSessionId: Long
    ): List<HistoricalSetRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Delete
    suspend fun deleteSession(session: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutExercise(exercise: WorkoutExerciseEntity): Long

    @Update
    suspend fun updateWorkoutExercise(exercise: WorkoutExerciseEntity)

    @Delete
    suspend fun deleteWorkoutExercise(exercise: WorkoutExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Delete
    suspend fun deleteSet(set: WorkoutSetEntity)

    @Query("SELECT * FROM workout_sets WHERE workoutExerciseId = :workoutExerciseId ORDER BY setNumber ASC")
    suspend fun getSetsForWorkoutExercise(workoutExerciseId: Long): List<WorkoutSetEntity>

    @Query("SELECT COUNT(*) FROM workout_exercises WHERE sessionId = :sessionId")
    suspend fun countExercisesInSession(sessionId: Long): Int
}
