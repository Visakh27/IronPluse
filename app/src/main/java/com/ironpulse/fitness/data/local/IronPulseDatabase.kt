package com.ironpulse.fitness.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ironpulse.fitness.data.local.dao.BodyMeasurementDao
import com.ironpulse.fitness.data.local.dao.ExerciseDao
import com.ironpulse.fitness.data.local.dao.RoutineDao
import com.ironpulse.fitness.data.local.dao.WorkoutDao
import com.ironpulse.fitness.data.local.entity.BodyMeasurementEntity
import com.ironpulse.fitness.data.local.entity.ExerciseEntity
import com.ironpulse.fitness.data.local.entity.RoutineEntity
import com.ironpulse.fitness.data.local.entity.RoutineExerciseEntity
import com.ironpulse.fitness.data.local.entity.WorkoutExerciseEntity
import com.ironpulse.fitness.data.local.entity.WorkoutSessionEntity
import com.ironpulse.fitness.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        BodyMeasurementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class IronPulseDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao

    companion object {
        @Volatile
        private var INSTANCE: IronPulseDatabase? = null

        fun getInstance(context: Context): IronPulseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): IronPulseDatabase {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                context,
                IronPulseDatabase::class.java,
                "ironpulse.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        scope.launch {
                            INSTANCE?.let { seedIfEmpty(it) }
                        }
                    }
                })
                .build()
        }

        suspend fun seedIfEmpty(database: IronPulseDatabase) {
            val exerciseDao = database.exerciseDao()
            if (exerciseDao.countExercises() > 0) return

            val insertedIds = exerciseDao.insertAll(ExerciseSeedData.exercises)
            val idByName = ExerciseSeedData.exercises
                .mapIndexed { index, entity -> entity.name to insertedIds[index] }
                .toMap()

            val routineDao = database.routineDao()
            ExerciseSeedData.starterRoutines.forEachIndexed { rIndex, spec ->
                val routineId = routineDao.insertRoutine(
                    RoutineEntity(
                        name = spec.name,
                        notes = spec.notes,
                        sortOrder = rIndex
                    )
                )
                val routineExercises = spec.exerciseNames.mapIndexedNotNull { eIndex, (name, sets, repRange) ->
                    val exerciseId = idByName[name] ?: return@mapIndexedNotNull null
                    RoutineExerciseEntity(
                        routineId = routineId,
                        exerciseId = exerciseId,
                        sortOrder = eIndex,
                        targetSets = sets,
                        targetRepsMin = repRange.first,
                        targetRepsMax = repRange.second,
                        restSeconds = if (sets >= 4) 120 else 90
                    )
                }
                routineDao.insertRoutineExercises(routineExercises)
            }
        }
    }
}
