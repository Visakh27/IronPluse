package com.ironpulse.fitness.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class HealthConnectStatus {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class DailyStepEntry(
    val date: LocalDate,
    val steps: Long
)

data class HealthExerciseItem(
    val title: String,
    val startedAtEpochMs: Long,
    val durationMinutes: Long,
    val sourcePackage: String
)

data class HealthSnapshot(
    val stepsToday: Long = 0L,
    val weeklySteps: List<DailyStepEntry> = emptyList(),
    val activeCaloriesToday: Double = 0.0,
    val totalCaloriesToday: Double = 0.0,
    val restingHeartRateBpm: Long? = null,
    val latestHeartRateBpm: Long? = null,
    val lastNightSleepMinutes: Long? = null,
    val latestWeightKg: Double? = null,
    val recentExercises: List<HealthExerciseItem> = emptyList(),
    val fetchedAtEpochMs: Long = System.currentTimeMillis()
)

class HealthConnectManager(private val context: Context) {

    /**
     * Strictly read-only permission set for Fitbit Air metrics synced via Google Health.
     */
    val readPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    )

    fun getAvailabilityStatus(): HealthConnectStatus {
        return when (HealthConnectClient.getSdkStatus(context, HEALTH_CONNECT_PROVIDER_PACKAGE)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectStatus.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus.UPDATE_REQUIRED
            else -> HealthConnectStatus.UNAVAILABLE
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        return if (getAvailabilityStatus() == HealthConnectStatus.AVAILABLE) {
            runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
        } else {
            null
        }
    }

    suspend fun hasAllPermissions(): Boolean = withContext(Dispatchers.IO) {
        val client = getClientOrNull() ?: return@withContext false
        runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(readPermissions)
        }.getOrDefault(false)
    }

    suspend fun getGrantedPermissionCount(): Int = withContext(Dispatchers.IO) {
        val client = getClientOrNull() ?: return@withContext 0
        runCatching {
            client.permissionController.getGrantedPermissions().intersect(readPermissions).size
        }.getOrDefault(0)
    }

    fun openHealthConnectSettings() {
        val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openPlayStoreForHealthConnect() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$HEALTH_CONNECT_PROVIDER_PACKAGE")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    suspend fun readTodaySnapshot(): Result<HealthSnapshot> = withContext(Dispatchers.IO) {
        val client = getClientOrNull()
            ?: return@withContext Result.failure(IllegalStateException("Health Connect is not available on this device."))

        runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startOfToday = today.atStartOfDay(zone).toInstant()
            val now = Instant.now()
            val todayRange = TimeRangeFilter.between(startOfToday, now)

            val stepsToday = if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                runCatching {
                    client.aggregate(
                        AggregateRequest(
                            metrics = setOf(StepsRecord.COUNT_TOTAL),
                            timeRangeFilter = todayRange
                        )
                    )[StepsRecord.COUNT_TOTAL] ?: 0L
                }.getOrDefault(0L)
            } else 0L

            val weeklySteps = if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
                (6L downTo 0L).map { daysAgo ->
                    val date = today.minusDays(daysAgo)
                    val s = date.atStartOfDay(zone).toInstant()
                    val e = if (daysAgo == 0L) now else date.plusDays(1).atStartOfDay(zone).toInstant()
                    val count = runCatching {
                        client.aggregate(
                            AggregateRequest(
                                metrics = setOf(StepsRecord.COUNT_TOTAL),
                                timeRangeFilter = TimeRangeFilter.between(s, e)
                            )
                        )[StepsRecord.COUNT_TOTAL] ?: 0L
                    }.getOrDefault(0L)
                    DailyStepEntry(date, count)
                }
            } else emptyList()

            val activeCalories = if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) {
                runCatching {
                    client.aggregate(
                        AggregateRequest(
                            metrics = setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                            timeRangeFilter = todayRange
                        )
                    )[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0
                }.getOrDefault(0.0)
            } else 0.0

            val totalCalories = if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) {
                runCatching {
                    client.aggregate(
                        AggregateRequest(
                            metrics = setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL),
                            timeRangeFilter = todayRange
                        )
                    )[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0
                }.getOrDefault(0.0)
            } else 0.0

            val restingHr = if (HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted) {
                runCatching {
                    client.readRecords(
                        ReadRecordsRequest(
                            recordType = RestingHeartRateRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofDays(7)), now),
                            ascendingOrder = false,
                            pageSize = 1
                        )
                    ).records.firstOrNull()?.beatsPerMinute
                }.getOrNull()
            } else null

            val latestHr = if (HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
                runCatching {
                    client.readRecords(
                        ReadRecordsRequest(
                            recordType = HeartRateRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofDays(2)), now),
                            ascendingOrder = false,
                            pageSize = 1
                        )
                    ).records.firstOrNull()?.samples?.maxByOrNull { it.time }?.beatsPerMinute
                }.getOrNull()
            } else null

            val sleepMinutes = if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
                runCatching {
                    val sessions = client.readRecords(
                        ReadRecordsRequest(
                            recordType = SleepSessionRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofHours(36)), now),
                            ascendingOrder = false,
                            pageSize = 5
                        )
                    ).records
                    val latestSleep = sessions.firstOrNull()
                    latestSleep?.let { Duration.between(it.startTime, it.endTime).toMinutes() }
                }.getOrNull()
            } else null

            val latestWeight = if (HealthPermission.getReadPermission(WeightRecord::class) in granted) {
                runCatching {
                    client.readRecords(
                        ReadRecordsRequest(
                            recordType = WeightRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofDays(90)), now),
                            ascendingOrder = false,
                            pageSize = 1
                        )
                    ).records.firstOrNull()?.weight?.inKilograms
                }.getOrNull()
            } else null

            val recentExercises = if (HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted) {
                runCatching {
                    client.readRecords(
                        ReadRecordsRequest(
                            recordType = ExerciseSessionRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(now.minus(Duration.ofDays(7)), now),
                            ascendingOrder = false,
                            pageSize = 10
                        )
                    ).records.map { rec ->
                        HealthExerciseItem(
                            title = rec.title?.takeIf { it.isNotBlank() } ?: formatExerciseType(rec.exerciseType),
                            startedAtEpochMs = rec.startTime.toEpochMilli(),
                            durationMinutes = Duration.between(rec.startTime, rec.endTime).toMinutes(),
                            sourcePackage = rec.metadata.dataOrigin.packageName
                        )
                    }
                }.getOrDefault(emptyList())
            } else emptyList()

            HealthSnapshot(
                stepsToday = stepsToday,
                weeklySteps = weeklySteps,
                activeCaloriesToday = activeCalories,
                totalCaloriesToday = totalCalories,
                restingHeartRateBpm = restingHr,
                latestHeartRateBpm = latestHr,
                lastNightSleepMinutes = sleepMinutes,
                latestWeightKg = latestWeight,
                recentExercises = recentExercises
            )
        }
    }

    private fun formatExerciseType(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength Training"
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Weightlifting"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "Treadmill Run"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "Stationary Bike"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL -> "Swimming"
        else -> "Workout"
    }

    companion object {
        const val HEALTH_CONNECT_PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
    }
}
