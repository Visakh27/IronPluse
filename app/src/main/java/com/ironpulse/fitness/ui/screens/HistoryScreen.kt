package com.ironpulse.fitness.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ironpulse.fitness.data.local.entity.WorkoutSessionWithDetails
import com.ironpulse.fitness.data.preferences.WeightUnit
import com.ironpulse.fitness.domain.DurationFormatter
import com.ironpulse.fitness.domain.UnitConverter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    sessions: List<WorkoutSessionWithDetails>,
    weightUnit: WeightUnit,
    onDeleteSession: (Long) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "History",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (sessions.isEmpty()) {
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No completed workouts yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Finish a workout to see it logged here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(sessions, key = { it.session.id }) { detail ->
                HistorySessionCard(
                    detail = detail,
                    dateText = dateFmt.format(Date(detail.session.startedAtEpochMs)),
                    weightUnit = weightUnit,
                    onDelete = { onDeleteSession(detail.session.id) }
                )
            }
        }
    }
}

@Composable
private fun HistorySessionCard(
    detail: WorkoutSessionWithDetails,
    dateText: String,
    weightUnit: WeightUnit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val durationMin = ((detail.session.finishedAtEpochMs ?: detail.session.startedAtEpochMs) -
        detail.session.startedAtEpochMs) / 60_000L
    val totalVolumeKg = detail.exercises.sumOf { ex ->
        ex.sets.filter { it.isCompleted }.sumOf { it.weightKg * it.reps }
    }
    val prCount = detail.exercises.sumOf { ex -> ex.sets.count { it.isPr } }

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.session.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (prCount > 0) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = "PRs",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "$prCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${DurationFormatter.formatMinutes(durationMin.coerceAtLeast(1L))} • " +
                    "${UnitConverter.formatVolume(totalVolumeKg, weightUnit)} • " +
                    "${detail.exercises.size} exercises",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )

            if (expanded) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                detail.exercises.sortedBy { it.workoutExercise.sortOrder }.forEach { ex ->
                    val completed = ex.sets.filter { it.isCompleted }.sortedBy { it.setNumber }
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Text(
                            text = ex.exercise.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        val setsSummary = completed.joinToString("  •  ") { s ->
                            "${UnitConverter.formatWeight(s.weightKg, weightUnit)}${weightUnit.symbol}×${s.reps}" +
                                if (s.isPr) " ★" else ""
                        }
                        Text(
                            text = setsSummary.ifBlank { "No completed sets" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete session",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
