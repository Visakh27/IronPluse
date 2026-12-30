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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ironpulse.fitness.data.local.entity.ExerciseEntity
import com.ironpulse.fitness.data.local.entity.HistoricalSetRecord
import com.ironpulse.fitness.data.local.entity.SetType
import com.ironpulse.fitness.data.local.entity.WorkoutExerciseEntity
import com.ironpulse.fitness.data.local.entity.WorkoutExerciseWithSets
import com.ironpulse.fitness.data.local.entity.WorkoutSessionWithDetails
import com.ironpulse.fitness.data.local.entity.WorkoutSetEntity
import com.ironpulse.fitness.data.preferences.WeightUnit
import com.ironpulse.fitness.domain.DurationFormatter
import com.ironpulse.fitness.domain.UnitConverter
import com.ironpulse.fitness.service.RestTimerState
import kotlinx.coroutines.delay

@Composable
fun ActiveWorkoutScreen(
    session: WorkoutSessionWithDetails?,
    exercises: List<ExerciseEntity>,
    previousSetsCache: Map<Long, List<HistoricalSetRecord>>,
    restTimerState: RestTimerState,
    weightUnit: WeightUnit,
    onAddExercise: (Long) -> Unit,
    onCreateCustomExercise: (String, String, String, String) -> Unit,
    onRemoveExercise: (WorkoutExerciseEntity) -> Unit,
    onAddSet: (Long) -> Unit,
    onUpdateSet: (WorkoutSetEntity, Long, Long, Boolean) -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit,
    onStartRestTimer: () -> Unit,
    onAdjustRestTimer: (Int) -> Unit,
    onStopRestTimer: () -> Unit,
    onFinishWorkout: () -> Unit,
    onDiscardWorkout: () -> Unit,
    onBack: () -> Unit
) {
    var showExercisePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(session?.session?.startedAtEpochMs) {
        val startMs = session?.session?.startedAtEpochMs ?: return@LaunchedEffect
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    if (session == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No active workout", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back to Workouts") }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header Bar
        Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.Close, contentDescription = "Minimize workout")
                    }
                    Column {
                        Text(
                            text = session.session.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = DurationFormatter.formatElapsed(elapsedSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onStartRestTimer) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Start rest timer")
                    }
                    Button(onClick = onFinishWorkout) {
                        Text("Finish")
                    }
                }
            }
        }

        // Rest Timer Banner
        if (restTimerState.isRunning) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rest: ${DurationFormatter.formatElapsed(restTimerState.remainingSeconds.toLong())}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Row {
                        TextButton(onClick = { onAdjustRestTimer(-15) }) { Text("-15s") }
                        TextButton(onClick = { onAdjustRestTimer(15) }) { Text("+15s") }
                        TextButton(onClick = onStopRestTimer) { Text("Skip") }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val sortedExercises = session.exercises.sortedBy { it.workoutExercise.sortOrder }
            items(sortedExercises, key = { it.workoutExercise.id }) { exWithSets ->
                WorkoutExerciseCard(
                    item = exWithSets,
                    sessionId = session.session.id,
                    previousSets = previousSetsCache[exWithSets.exercise.id].orEmpty(),
                    weightUnit = weightUnit,
                    onRemoveExercise = { onRemoveExercise(exWithSets.workoutExercise) },
                    onAddSet = { onAddSet(exWithSets.workoutExercise.id) },
                    onUpdateSet = onUpdateSet,
                    onDeleteSet = onDeleteSet
                )
            }

            item {
                FilledTonalButton(
                    onClick = { showExercisePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Exercise")
                }
            }

            item {
                TextButton(
                    onClick = { showDiscardDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Discard Workout",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    if (showExercisePicker) {
        ExercisePickerSheet(
            exercises = exercises,
            onDismiss = { showExercisePicker = false },
            onSelectExercise = { exId ->
                onAddExercise(exId)
                showExercisePicker = false
            },
            onCreateCustomExercise = onCreateCustomExercise
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard workout?") },
            text = { Text("All sets logged in this session will be permanently removed.") },
            confirmButton = {
                Button(onClick = {
                    showDiscardDialog = false
                    onDiscardWorkout()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep Training") }
            }
        )
    }
}

@Composable
private fun WorkoutExerciseCard(
    item: WorkoutExerciseWithSets,
    sessionId: Long,
    previousSets: List<HistoricalSetRecord>,
    weightUnit: WeightUnit,
    onRemoveExercise: () -> Unit,
    onAddSet: () -> Unit,
    onUpdateSet: (WorkoutSetEntity, Long, Long, Boolean) -> Unit,
    onDeleteSet: (WorkoutSetEntity) -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${item.exercise.muscleGroup} • ${item.exercise.equipment}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRemoveExercise) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Remove exercise",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Column headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SET", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                Text("PREV", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(68.dp))
                Text(
                    weightUnit.symbol.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("REPS", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(40.dp))
            }

            item.sets.sortedBy { it.setNumber }.forEachIndexed { idx, set ->
                val prev = previousSets.getOrNull(idx)
                SetRow(
                    set = set,
                    prev = prev,
                    weightUnit = weightUnit,
                    onUpdate = { updated ->
                        onUpdateSet(updated, item.exercise.id, sessionId, set.isCompleted)
                    },
                    onDelete = { onDeleteSet(set) }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            TextButton(onClick = onAddSet, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Set")
            }
        }
    }
}

@Composable
private fun SetRow(
    set: WorkoutSetEntity,
    prev: HistoricalSetRecord?,
    weightUnit: WeightUnit,
    onUpdate: (WorkoutSetEntity) -> Unit,
    onDelete: () -> Unit
) {
    var weightText by remember(set.id, weightUnit) {
        mutableStateOf(
            if (set.weightKg > 0.0) UnitConverter.formatWeight(set.weightKg, weightUnit) else ""
        )
    }
    var repsText by remember(set.id) {
        mutableStateOf(if (set.reps > 0) set.reps.toString() else "")
    }

    val currentType = runCatching { SetType.valueOf(set.setType) }.getOrDefault(SetType.WORKING)
    val badgeText = if (currentType == SetType.WORKING) set.setNumber.toString() else currentType.shortLabel

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Cycle set type on tap (W -> N -> D -> F)
        Surface(
            color = if (set.isCompleted) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .width(36.dp)
                .clickable {
                    val values = SetType.entries
                    val next = values[(values.indexOf(currentType) + 1) % values.size]
                    onUpdate(set.copy(setType = next.name))
                }
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))

        // Previous session hint
        Text(
            text = prev?.let {
                "${UnitConverter.formatWeight(it.weightKg, weightUnit)}×${it.reps}"
            } ?: "—",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(68.dp)
        )

        OutlinedTextField(
            value = weightText,
            onValueChange = { raw ->
                weightText = raw
                val parsed = raw.toDoubleOrNull()
                if (parsed != null) {
                    onUpdate(set.copy(weightKg = UnitConverter.displayToKg(parsed, weightUnit)))
                }
            },
            placeholder = { Text("0") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))

        OutlinedTextField(
            value = repsText,
            onValueChange = { raw ->
                repsText = raw
                val parsed = raw.toIntOrNull()
                if (parsed != null) {
                    onUpdate(set.copy(reps = parsed))
                }
            },
            placeholder = { Text("0") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = {
                    val wKg = weightText.toDoubleOrNull()
                        ?.let { UnitConverter.displayToKg(it, weightUnit) } ?: set.weightKg
                    val r = repsText.toIntOrNull() ?: set.reps
                    onUpdate(set.copy(weightKg = wKg, reps = r, isCompleted = !set.isCompleted))
                }
            ) {
                Icon(
                    imageVector = if (set.isCompleted) Icons.Rounded.CheckCircle
                    else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = "Complete set",
                    tint = if (set.isCompleted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (set.isPr) {
                Icon(
                    Icons.Rounded.EmojiEvents,
                    contentDescription = "Personal Record",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
