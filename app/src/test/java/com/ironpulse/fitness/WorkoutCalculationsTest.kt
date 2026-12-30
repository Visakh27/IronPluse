package com.ironpulse.fitness

import com.ironpulse.fitness.data.local.entity.HistoricalSetRecord
import com.ironpulse.fitness.data.local.entity.SetType
import com.ironpulse.fitness.data.preferences.WeightUnit
import com.ironpulse.fitness.domain.BackupSerializer
import com.ironpulse.fitness.domain.DurationFormatter
import com.ironpulse.fitness.domain.OneRmCalculator
import com.ironpulse.fitness.domain.PrDetector
import com.ironpulse.fitness.domain.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutCalculationsTest {

    @Test
    fun oneRmCalculator_handlesEdgeCasesAndEpley() {
        assertEquals(0.0, OneRmCalculator.estimateOneRm(0.0, 10), 0.001)
        assertEquals(0.0, OneRmCalculator.estimateOneRm(100.0, 0), 0.001)
        assertEquals(100.0, OneRmCalculator.estimateOneRm(100.0, 1), 0.001)
        // 100 * (1 + 10/30) = 133.333...
        assertEquals(133.333, OneRmCalculator.estimateOneRm(100.0, 10), 0.01)
    }

    @Test
    fun prDetector_excludesWarmupsAndDetectsNewMax() {
        val history = listOf(
            HistoricalSetRecord(1, 1000L, 80.0, 8, SetType.WORKING.name, isCompleted = true, isPr = false)
        )
        // Warm-up never counts as PR
        assertFalse(PrDetector.isPersonalRecord(120.0, 5, SetType.WARMUP.name, history))
        // Empty history should not mark first ever set as PR
        assertFalse(PrDetector.isPersonalRecord(80.0, 8, SetType.WORKING.name, emptyList()))
        // Matching set is not a PR
        assertFalse(PrDetector.isPersonalRecord(80.0, 8, SetType.WORKING.name, history))
        // Higher weight beats history
        assertTrue(PrDetector.isPersonalRecord(85.0, 6, SetType.WORKING.name, history))
        // More reps at same weight beats estimated 1RM
        assertTrue(PrDetector.isPersonalRecord(80.0, 10, SetType.WORKING.name, history))
    }

    @Test
    fun unitConverter_roundTripsCleanly() {
        val originalKg = 100.0
        val lb = UnitConverter.kgToDisplay(originalKg, WeightUnit.LB)
        assertEquals(220.46, lb, 0.05)
        assertEquals(originalKg, UnitConverter.displayToKg(lb, WeightUnit.LB), 0.001)
        assertEquals("100", UnitConverter.formatWeight(100.0, WeightUnit.KG))
        assertEquals("1.5k kg", UnitConverter.formatVolume(1500.0, WeightUnit.KG))
    }

    @Test
    fun durationFormatter_formatsElapsedAndMinutes() {
        assertEquals("01:30", DurationFormatter.formatElapsed(90))
        assertEquals("1:02:05", DurationFormatter.formatElapsed(3725))
        assertEquals("45m", DurationFormatter.formatMinutes(45))
        assertEquals("7h 15m", DurationFormatter.formatMinutes(435))
    }

    @Test
    fun backupSerializer_jsonRoundTrip() {
        val raw = BackupSerializer.toJson(
            exercises = emptyList(),
            routines = emptyList(),
            routineExercises = emptyList(),
            sessions = emptyList(),
            workoutExercises = emptyList(),
            sets = emptyList(),
            bodyMeasurements = emptyList(),
            nowEpochMs = 123456L
        )
        val decoded = BackupSerializer.fromJson(raw)
        assertEquals(1, decoded.version)
        assertEquals(123456L, decoded.exportedAtEpochMs)
    }
}
