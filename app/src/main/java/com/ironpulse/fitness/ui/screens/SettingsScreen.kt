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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ironpulse.fitness.data.preferences.ThemeMode
import com.ironpulse.fitness.data.preferences.UserPreferences
import com.ironpulse.fitness.data.preferences.WeightUnit
import com.ironpulse.fitness.health.HealthConnectStatus
import com.ironpulse.fitness.ui.viewmodel.HealthUiState

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    healthState: HealthUiState,
    onSetWeightUnit: (WeightUnit) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDefaultRestSeconds: (Int) -> Unit,
    onSetAutoStartRestTimer: (Boolean) -> Unit,
    onSetVibrateOnTimerEnd: (Boolean) -> Unit,
    onConnectHealth: () -> Unit,
    onOpenHealthSettings: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportJson: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Fitbit Air / Health Connect (Read-only)
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Fitbit Air & Health Connect",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val statusText = when (healthState.availability) {
                        HealthConnectStatus.AVAILABLE ->
                            "Read-only • ${healthState.grantedCount}/${healthState.totalCount} permissions granted"
                        HealthConnectStatus.UPDATE_REQUIRED -> "Health Connect update required"
                        HealthConnectStatus.UNAVAILABLE -> "Health Connect unavailable on this device"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (healthState.availability == HealthConnectStatus.AVAILABLE && !healthState.hasAllPermissions) {
                            Button(onClick = onConnectHealth) { Text("Grant Access") }
                        }
                        if (healthState.availability == HealthConnectStatus.UPDATE_REQUIRED) {
                            Button(onClick = onConnectHealth) { Text("Update") }
                        }
                        OutlinedButton(onClick = onOpenHealthSettings) { Text("Health Connect") }
                    }
                }
            }
        }

        // Units & Theme (Material You)
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Display & Units",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Weight Unit", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeightUnit.entries.forEach { u ->
                            FilterChip(
                                selected = prefs.weightUnit == u,
                                onClick = { onSetWeightUnit(u) },
                                label = { Text(u.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Theme (Material You)", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { m ->
                            FilterChip(
                                selected = prefs.themeMode == m,
                                onClick = { onSetThemeMode(m) },
                                label = { Text(m.label) }
                            )
                        }
                    }
                }
            }
        }

        // Rest Timer
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Rest Timer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Default duration: ${prefs.defaultRestSeconds} seconds",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = prefs.defaultRestSeconds.toFloat(),
                        onValueChange = { onSetDefaultRestSeconds((it / 15f).toInt() * 15) },
                        valueRange = 30f..240f,
                        steps = 13
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-start after completing set", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefs.autoStartRestTimer,
                            onCheckedChange = onSetAutoStartRestTimer
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vibrate when timer finishes", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefs.vibrateOnTimerEnd,
                            onCheckedChange = onSetVibrateOnTimerEnd
                        )
                    }
                }
            }
        }

        // Backup & Export
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Backup & Data",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "All workout data is stored locally on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onExportJson) { Text("Export JSON") }
                        FilledTonalButton(onClick = onExportCsv) { Text("Export CSV") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onImportJson) { Text("Restore JSON Backup") }
                }
            }
        }
    }
}
