package com.ironpulse.fitness.domain

import com.ironpulse.fitness.data.local.entity.HistoricalSetRecord
import com.ironpulse.fitness.data.local.entity.SetType
import com.ironpulse.fitness.data.preferences.WeightUnit
import java.util.Locale
import kotlin.math.roundToInt

object UnitConverter {
    private const val KG_TO_LB = 2.2046226218

    fun kgToDisplay(weightKg: Double, unit: WeightUnit): Double {
        return when (unit) {
            WeightUnit.KG -> weightKg
            WeightUnit.LB -> weightKg * KG_TO_LB
        }
    }

    fun displayToKg(value: Double, unit: WeightUnit): Double {
        return when (unit) {
            WeightUnit.KG -> value
            WeightUnit.LB -> value / KG_TO_LB
        }
    }

    fun formatWeight(weightKg: Double, unit: WeightUnit): String {
        val value = kgToDisplay(weightKg, unit)
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    fun formatVolume(volumeKg: Double, unit: WeightUnit): String {
        val value = kgToDisplay(volumeKg, unit)
        return when {
            value >= 1000.0 -> String.format(Locale.US, "%.1fk %s", value / 1000.0, unit.symbol)
            else -> "${value.roundToInt()} ${unit.symbol}"
        }
    }
}

object OneRmCalculator {
    /**
     * Epley formula for estimated 1-rep max.
     * Returns weight itself for 1 rep, and 0.0 for non-positive weight or reps.
     */
    fun estimateOneRm(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps / 30.0)
    }
}

object PrDetector {
    /**
     * Returns true if the candidate working set beats all previous completed working sets
     * in either estimated 1RM or absolute weight lifted. Warm-up sets are excluded.
     */
    fun isPersonalRecord(
        weightKg: Double,
        reps: Int,
        setType: String,
        history: List<HistoricalSetRecord>
    ): Boolean {
        if (setType == SetType.WARMUP.name) return false
        if (weightKg <= 0.0 || reps <= 0) return false

        val workingHistory = history.filter {
            it.isCompleted && it.setType != SetType.WARMUP.name && it.weightKg > 0.0 && it.reps > 0
        }
        if (workingHistory.isEmpty()) return false

        val candidateOneRm = OneRmCalculator.estimateOneRm(weightKg, reps)
        val bestHistOneRm = workingHistory.maxOf { OneRmCalculator.estimateOneRm(it.weightKg, it.reps) }
        val bestHistWeight = workingHistory.maxOf { it.weightKg }

        return candidateOneRm > bestHistOneRm + 0.01 || weightKg > bestHistWeight + 0.01
    }
}

object DurationFormatter {
    fun formatElapsed(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun formatMinutes(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
}
