package com.ironpulse.fitness.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ironpulse.fitness.data.local.entity.RoutineWithExercises
import com.ironpulse.fitness.data.local.entity.WorkoutSessionWithDetails
import com.ironpulse.fitness.data.preferences.WeightUnit
import com.ironpulse.fitness.domain.DurationFormatter
import com.ironpulse.fitness.domain.UnitConverter
import com.ironpulse.fitness.health.HealthConnectStatus
import com.ironpulse.fitness.ui.components.ChartPoint
import com.ironpulse.fitness.ui.components.MiniBarChart
import com.ironpulse.fitness.ui.viewmodel.HealthUiState
import java.text.NumberFormat
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    routines: List<RoutineWithExercises>,
    completedSessions: List<WorkoutSessionWithDetails>,
    activeSession: WorkoutSessionWithDetails?,
    healthState: HealthUiState,
    weightUnit: WeightUnit,
    workoutsThisWeek: Int,
    weeklyVolumeKg: Double,
    onStartEmptyWorkout: () -> Unit,
    onResumeWorkout: () -> Unit,
    onStartRoutine: (Long) -> Unit,
    onConnectHealth: () -> Unit,
    onOpenHealthSettings: () -> Unit,
    onRefreshHealth: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "IronPulse",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Track your lifts & Fitbit Air recovery",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active Workout Resume or Quick Start CTA
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (activeSession != null) {
                        Text(
                            text = "Workout in progress",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activeSession.session.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onResumeWorkout) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Resume Workout")
                        }
                    } else {
                        Text(
                            text = "Ready to train?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$workoutsThisWeek workout${if (workoutsThisWeek == 1) "" else "s"} • ${
                                UnitConverter.formatVolume(weeklyVolumeKg, weightUnit)
                            } volume this week",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onStartEmptyWorkout) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Empty Workout")
                        }
                    }
                }
            }
        }

        // Weekly Gym Stats row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    label = "This Week",
                    value = "$workoutsThisWeek",
                    subtitle = "sessions",
                    icon = Icons.Rounded.FitnessCenter,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "7-Day Volume",
                    value = UnitConverter.formatVolume(weeklyVolumeKg, weightUnit),
                    subtitle = "lifted",
                    icon = Icons.Rounded.LocalFireDepartment,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Fitbit Air / Health Connect Card (Read-only)
        item {
            FitbitAirCard(
                healthState = healthState,
                weightUnit = weightUnit,
                onConnect = onConnectHealth,
                onOpenSettings = onOpenHealthSettings,
                onRefresh = onRefreshHealth
            )
        }

        // Quick-start routines
        if (routines.isNotEmpty()) {
            item {
                Text(
                    text = "Quick Start Routines",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(routines, key = { it.routine.id }) { item ->
                        OutlinedCard(
                            modifier = Modifier.width(180.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = item.routine.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${item.exercises.size} exercises",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FilledTonalButton(
                                    onClick = { onStartRoutine(item.routine.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 6.dp)
                                ) {
                                    Text("Start")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Fitbit Air workouts from Health Connect
        val hcExercises = healthState.snapshot?.recentExercises.orEmpty()
        if (hcExercises.isNotEmpty()) {
            item {
                Text(
                    text = "Recent from Fitbit Air / Google Health",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(hcExercises.take(3)) { ex ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = ex.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Read-only from Health Connect",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = DurationFormatter.formatMinutes(ex.durationMinutes),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Recent logged gym sessions
        if (completedSessions.isNotEmpty()) {
            item {
                Text(
                    text = "Latest Gym Sessions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(completedSessions.take(3), key = { it.session.id }) { detail ->
                val totalVolume = detail.exercises.sumOf { ex ->
                    ex.sets.filter { it.isCompleted }.sumOf { it.weightKg * it.reps }
                }
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = detail.session.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${detail.exercises.size} exercises • ${
                                    UnitConverter.formatVolume(totalVolume, weightUnit)
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val mins = ((detail.session.finishedAtEpochMs ?: detail.session.startedAtEpochMs) -
                            detail.session.startedAtEpochMs) / 60_000L
                        Text(
                            text = DurationFormatter.formatMinutes(mins.coerceAtLeast(1L)),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FitbitAirCard(
    healthState: HealthUiState,
    weightUnit: WeightUnit,
    onConnect: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    val numFmt = NumberFormat.getIntegerInstance(Locale.US)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Watch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Fitbit Air Today",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Read-only via Health Connect",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (healthState.grantedCount > 0) {
                    IconButton(onClick = onRefresh) {
                        if (healthState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Fitbit data")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                healthState.availability == HealthConnectStatus.UNAVAILABLE -> {
                    Text(
                        text = "Health Connect isn't available on this device. Install Google Health & Health Connect to pull Fitbit Air metrics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                healthState.availability == HealthConnectStatus.UPDATE_REQUIRED -> {
                    Text(
                        text = "Health Connect needs an update to sync your Fitbit Air data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(onClick = onConnect) {
                        Text("Update Health Connect")
                    }
                }
                healthState.grantedCount == 0 -> {
                    Text(
                        text = "Connect Health Connect (read-only) to view steps, heart rate, calories, and sleep from your Fitbit Air.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = onConnect) {
                        Text("Connect Health Connect")
                    }
                }
                else -> {
                    val snap = healthState.snapshot
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricChip(
                            icon = Icons.Rounded.DirectionsWalk,
                            label = "Steps",
                            value = snap?.let { numFmt.format(it.stepsToday) } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        MetricChip(
                            icon = Icons.Rounded.Favorite,
                            label = "Resting HR",
                            value = snap?.restingHeartRateBpm?.let { "$it bpm" }
                                ?: snap?.latestHeartRateBpm?.let { "$it bpm" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricChip(
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = "Active Cal",
                            value = snap?.let { "${it.activeCaloriesToday.roundToInt()} kcal" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                        MetricChip(
                            icon = Icons.Rounded.Bedtime,
                            label = "Sleep",
                            value = snap?.lastNightSleepMinutes?.let { DurationFormatter.formatMinutes(it) } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (snap?.weeklySteps?.isNotEmpty() == true) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "7-Day Steps",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MiniBarChart(
                            bars = snap.weeklySteps.map { entry ->
                                ChartPoint(
                                    label = entry.date.dayOfWeek.getDisplayName(
                                        TextStyle.NARROW,
                                        Locale.US
                                    ),
                                    value = entry.steps.toDouble()
                                )
                            }
                        )
                    }

                    snap?.latestWeightKg?.let { wt ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Latest synced weight: ${UnitConverter.formatWeight(wt, weightUnit)} ${weightUnit.symbol}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!healthState.hasAllPermissions) {
                        TextButton(onClick = onOpenSettings) {
                            Text("Manage permissions (${healthState.grantedCount}/${healthState.totalCount})")
                        }
                    }

                    healthState.errorMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    OutlinedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MetricChip(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
