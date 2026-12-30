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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ironpulse.fitness.data.local.entity.ExerciseEntity
import com.ironpulse.fitness.data.local.entity.RoutineEntity
import com.ironpulse.fitness.data.local.entity.RoutineWithExercises
import com.ironpulse.fitness.data.local.entity.WorkoutSessionWithDetails

@Composable
fun RoutinesScreen(
    routines: List<RoutineWithExercises>,
    exercises: List<ExerciseEntity>,
    activeSession: WorkoutSessionWithDetails?,
    onStartEmptyWorkout: () -> Unit,
    onResumeWorkout: () -> Unit,
    onStartRoutine: (Long) -> Unit,
    onSaveRoutine: (Long?, String, String, List<Long>) -> Unit,
    onDeleteRoutine: (RoutineEntity) -> Unit
) {
    var editingRoutine by remember { mutableStateOf<RoutineWithExercises?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Workouts",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Routine")
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeSession != null) activeSession.session.title else "Empty Workout",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (activeSession != null) "Tap to resume active session"
                            else "Start fresh and add exercises as you go",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Button(
                        onClick = if (activeSession != null) onResumeWorkout else onStartEmptyWorkout
                    ) {
                        Text(if (activeSession != null) "Resume" else "Start")
                    }
                }
            }
        }

        item {
            Text(
                text = "My Routines",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(routines, key = { it.routine.id }) { item ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.routine.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (item.routine.notes.isNotBlank()) {
                                Text(
                                    text = item.routine.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { editingRoutine = item }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit routine")
                            }
                            IconButton(onClick = { onDeleteRoutine(item.routine) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete routine")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    val preview = item.exercises
                        .sortedBy { it.routineExercise.sortOrder }
                        .joinToString(" • ") { it.exercise.name }
                    Text(
                        text = preview.ifBlank { "No exercises added yet" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onStartRoutine(item.routine.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start ${item.routine.name}")
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingRoutine != null) {
        RoutineEditorDialog(
            existing = editingRoutine,
            allExercises = exercises,
            onDismiss = {
                showCreateDialog = false
                editingRoutine = null
            },
            onSave = { id, name, notes, selectedIds ->
                onSaveRoutine(id, name, notes, selectedIds)
                showCreateDialog = false
                editingRoutine = null
            }
        )
    }
}

@Composable
private fun RoutineEditorDialog(
    existing: RoutineWithExercises?,
    allExercises: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onSave: (Long?, String, String, List<Long>) -> Unit
) {
    var name by remember { mutableStateOf(existing?.routine?.name ?: "") }
    var notes by remember { mutableStateOf(existing?.routine?.notes ?: "") }
    var query by remember { mutableStateOf("") }
    val selectedIds = remember {
        mutableStateListOf<Long>().apply {
            existing?.exercises?.sortedBy { it.routineExercise.sortOrder }?.forEach {
                add(it.exercise.id)
            }
        }
    }

    val filtered = remember(query, allExercises) {
        if (query.isBlank()) allExercises
        else allExercises.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.muscleGroup.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Routine" else "Edit Routine") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Routine Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Filter exercises (${selectedIds.size} selected)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        val checked = ex.id in selectedIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (ex.id !in selectedIds) selectedIds.add(ex.id)
                                    } else {
                                        selectedIds.remove(ex.id)
                                    }
                                }
                            )
                            Column {
                                Text(ex.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    ex.muscleGroup,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(existing?.routine?.id, name, notes, selectedIds.toList()) },
                enabled = name.isNotBlank() && selectedIds.isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
