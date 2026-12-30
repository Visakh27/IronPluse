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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ironpulse.fitness.data.local.entity.BodyMeasurementEntity
import com.ironpulse.fitness.data.local.entity.ExerciseEntity
import com.ironpulse.fitness.data.preferences.WeightUnit
import com.ironpulse.fitness.data.repository.ExerciseProgressPoint
import com.ironpulse.fitness.data.repository.PersonalRecordSummary
import com.ironpulse.fitness.domain.UnitConverter
import com.ironpulse.fitness.ui.components.ChartPoint
import com.ironpulse.fitness.ui.components.LineProgressChart
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ChartMetric(val label: String) {
    ONE_RM("Est. 1RM"),
    MAX_WEIGHT("Max Weight"),
    VOLUME("Volume")
}

@Composable
fun ProgressScreen(
    exercises: List<ExerciseEntity>,
    selectedExerciseId: Long?,
    exerciseProgress: List<ExerciseProgressPoint>,
    personalRecords: List<PersonalRecordSummary>,
    bodyMeasurements: List<BodyMeasurementEntity>,
    weightUnit: WeightUnit,
    onSelectExercise: (Long) -> Unit,
    onAddBodyMeasurement: (Double?, Double?, String) -> Unit
) {
    var metric by remember { mutableStateOf(ChartMetric.ONE_RM) }
    var showWeightDialog by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.US) }

    LaunchedEffect(exercises, selectedExerciseId) {
        if (selectedExerciseId == null && exercises.isNotEmpty()) {
            onSelectExercise(exercises.first().id)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Progress",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Exercise selector & chart
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Exercise Trends",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(exercises.take(20), key = { it.id }) { ex ->
                            FilterChip(
                                selected = ex.id == selectedExerciseId,
                                onClick = { onSelectExercise(ex.id) },
                                label = { Text(ex.name) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChartMetric.entries.forEach { m ->
                            FilterChip(
                                selected = metric == m,
                                onClick = { metric = m },
                                label = { Text(m.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val chartPoints = exerciseProgress.map { pt ->
                        val rawKg = when (metric) {
                            ChartMetric.ONE_RM -> pt.bestOneRmKg
                            ChartMetric.MAX_WEIGHT -> pt.maxWeightKg
                            ChartMetric.VOLUME -> pt.totalVolumeKg
                        }
                        ChartPoint(
                            label = dateFmt.format(Date(pt.epochMs)),
                            value = UnitConverter.kgToDisplay(rawKg, weightUnit)
                        )
                    }
                    LineProgressChart(
                        points = chartPoints,
                        unitLabel = weightUnit.symbol
                    )
                }
            }
        }

        // Body Weight Tracking
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Body Weight",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = { showWeightDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Log")
                        }
                    }
                    val weightPoints = bodyMeasurements
                        .filter { it.weightKg != null }
                        .sortedBy { it.recordedAtEpochMs }
                        .map {
                            ChartPoint(
                                label = dateFmt.format(Date(it.recordedAtEpochMs)),
                                value = UnitConverter.kgToDisplay(it.weightKg!!, weightUnit)
                            )
                        }
                    LineProgressChart(points = weightPoints, unitLabel = weightUnit.symbol)
                }
            }
        }

        // Personal Records
        item {
            Text(
                text = "Personal Records",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (personalRecords.isEmpty()) {
            item {
                Text(
                    text = "Complete workouts to unlock your PR leaderboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(personalRecords.take(15), key = { it.exerciseId }) { pr ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(pr.exerciseName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    pr.muscleGroup,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${UnitConverter.formatWeight(pr.bestWeightKg, weightUnit)} ${weightUnit.symbol} × ${pr.bestRepsAtMax}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "1RM: ${UnitConverter.formatWeight(pr.bestOneRmKg, weightUnit)} ${weightUnit.symbol}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWeightDialog) {
        var weightText by remember { mutableStateOf("") }
        var bodyFatText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text("Log Body Measurement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Weight (${weightUnit.symbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bodyFatText,
                        onValueChange = { bodyFatText = it },
                        label = { Text("Body Fat % (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val wKg = weightText.toDoubleOrNull()?.let { UnitConverter.displayToKg(it, weightUnit) }
                    val bf = bodyFatText.toDoubleOrNull()
                    onAddBodyMeasurement(wKg, bf, "")
                    showWeightDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showWeightDialog = false }) { Text("Cancel") }
            }
        )
    }
}
