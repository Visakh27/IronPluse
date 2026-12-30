package com.ironpulse.fitness.data.local

import com.ironpulse.fitness.data.local.entity.ExerciseCategory
import com.ironpulse.fitness.data.local.entity.ExerciseEntity

object ExerciseSeedData {
    val exercises: List<ExerciseEntity> = listOf(
        // Chest
        ExerciseEntity(name = "Barbell Bench Press", muscleGroup = "Chest", equipment = "Barbell"),
        ExerciseEntity(name = "Incline Barbell Bench Press", muscleGroup = "Chest", equipment = "Barbell"),
        ExerciseEntity(name = "Dumbbell Bench Press", muscleGroup = "Chest", equipment = "Dumbbell"),
        ExerciseEntity(name = "Incline Dumbbell Press", muscleGroup = "Chest", equipment = "Dumbbell"),
        ExerciseEntity(name = "Dumbbell Fly", muscleGroup = "Chest", equipment = "Dumbbell"),
        ExerciseEntity(name = "Cable Crossover", muscleGroup = "Chest", equipment = "Cable"),
        ExerciseEntity(name = "Chest Press Machine", muscleGroup = "Chest", equipment = "Machine"),
        ExerciseEntity(name = "Pec Deck Fly", muscleGroup = "Chest", equipment = "Machine"),
        ExerciseEntity(name = "Push-Up", muscleGroup = "Chest", equipment = "Bodyweight"),
        ExerciseEntity(name = "Chest Dip", muscleGroup = "Chest", equipment = "Bodyweight"),

        // Back
        ExerciseEntity(name = "Deadlift", muscleGroup = "Back", equipment = "Barbell"),
        ExerciseEntity(name = "Barbell Row", muscleGroup = "Back", equipment = "Barbell"),
        ExerciseEntity(name = "Pull-Up", muscleGroup = "Back", equipment = "Bodyweight"),
        ExerciseEntity(name = "Chin-Up", muscleGroup = "Back", equipment = "Bodyweight"),
        ExerciseEntity(name = "Lat Pulldown", muscleGroup = "Back", equipment = "Cable"),
        ExerciseEntity(name = "Seated Cable Row", muscleGroup = "Back", equipment = "Cable"),
        ExerciseEntity(name = "Single-Arm Dumbbell Row", muscleGroup = "Back", equipment = "Dumbbell"),
        ExerciseEntity(name = "T-Bar Row", muscleGroup = "Back", equipment = "Machine"),
        ExerciseEntity(name = "Face Pull", muscleGroup = "Back", equipment = "Cable"),
        ExerciseEntity(name = "Straight-Arm Pulldown", muscleGroup = "Back", equipment = "Cable"),

        // Legs
        ExerciseEntity(name = "Barbell Back Squat", muscleGroup = "Legs", equipment = "Barbell"),
        ExerciseEntity(name = "Front Squat", muscleGroup = "Legs", equipment = "Barbell"),
        ExerciseEntity(name = "Romanian Deadlift", muscleGroup = "Legs", equipment = "Barbell"),
        ExerciseEntity(name = "Leg Press", muscleGroup = "Legs", equipment = "Machine"),
        ExerciseEntity(name = "Bulgarian Split Squat", muscleGroup = "Legs", equipment = "Dumbbell"),
        ExerciseEntity(name = "Walking Lunges", muscleGroup = "Legs", equipment = "Dumbbell"),
        ExerciseEntity(name = "Leg Extension", muscleGroup = "Legs", equipment = "Machine"),
        ExerciseEntity(name = "Seated Leg Curl", muscleGroup = "Legs", equipment = "Machine"),
        ExerciseEntity(name = "Lying Leg Curl", muscleGroup = "Legs", equipment = "Machine"),
        ExerciseEntity(name = "Hip Thrust", muscleGroup = "Legs", equipment = "Barbell"),
        ExerciseEntity(name = "Standing Calf Raise", muscleGroup = "Legs", equipment = "Machine"),
        ExerciseEntity(name = "Seated Calf Raise", muscleGroup = "Legs", equipment = "Machine"),

        // Shoulders
        ExerciseEntity(name = "Overhead Press", muscleGroup = "Shoulders", equipment = "Barbell"),
        ExerciseEntity(name = "Dumbbell Shoulder Press", muscleGroup = "Shoulders", equipment = "Dumbbell"),
        ExerciseEntity(name = "Arnold Press", muscleGroup = "Shoulders", equipment = "Dumbbell"),
        ExerciseEntity(name = "Lateral Raise", muscleGroup = "Shoulders", equipment = "Dumbbell"),
        ExerciseEntity(name = "Cable Lateral Raise", muscleGroup = "Shoulders", equipment = "Cable"),
        ExerciseEntity(name = "Rear Delt Fly", muscleGroup = "Shoulders", equipment = "Dumbbell"),
        ExerciseEntity(name = "Front Raise", muscleGroup = "Shoulders", equipment = "Dumbbell"),
        ExerciseEntity(name = "Barbell Shrug", muscleGroup = "Shoulders", equipment = "Barbell"),

        // Arms
        ExerciseEntity(name = "Barbell Curl", muscleGroup = "Arms", equipment = "Barbell"),
        ExerciseEntity(name = "Dumbbell Bicep Curl", muscleGroup = "Arms", equipment = "Dumbbell"),
        ExerciseEntity(name = "Hammer Curl", muscleGroup = "Arms", equipment = "Dumbbell"),
        ExerciseEntity(name = "Incline Dumbbell Curl", muscleGroup = "Arms", equipment = "Dumbbell"),
        ExerciseEntity(name = "Cable Curl", muscleGroup = "Arms", equipment = "Cable"),
        ExerciseEntity(name = "Preacher Curl", muscleGroup = "Arms", equipment = "Machine"),
        ExerciseEntity(name = "Tricep Rope Pushdown", muscleGroup = "Arms", equipment = "Cable"),
        ExerciseEntity(name = "Overhead Tricep Extension", muscleGroup = "Arms", equipment = "Cable"),
        ExerciseEntity(name = "Skull Crusher", muscleGroup = "Arms", equipment = "Barbell"),
        ExerciseEntity(name = "Close-Grip Bench Press", muscleGroup = "Arms", equipment = "Barbell"),

        // Core
        ExerciseEntity(name = "Plank", muscleGroup = "Core", equipment = "Bodyweight", category = ExerciseCategory.TIMED.name),
        ExerciseEntity(name = "Side Plank", muscleGroup = "Core", equipment = "Bodyweight", category = ExerciseCategory.TIMED.name),
        ExerciseEntity(name = "Hanging Leg Raise", muscleGroup = "Core", equipment = "Bodyweight"),
        ExerciseEntity(name = "Cable Crunch", muscleGroup = "Core", equipment = "Cable"),
        ExerciseEntity(name = "Ab Wheel Rollout", muscleGroup = "Core", equipment = "Bodyweight"),
        ExerciseEntity(name = "Russian Twist", muscleGroup = "Core", equipment = "Bodyweight"),

        // Cardio
        ExerciseEntity(name = "Treadmill Run", muscleGroup = "Cardio", equipment = "Machine", category = ExerciseCategory.CARDIO.name),
        ExerciseEntity(name = "Incline Treadmill Walk", muscleGroup = "Cardio", equipment = "Machine", category = ExerciseCategory.CARDIO.name),
        ExerciseEntity(name = "Stationary Bike", muscleGroup = "Cardio", equipment = "Machine", category = ExerciseCategory.CARDIO.name),
        ExerciseEntity(name = "Rowing Machine", muscleGroup = "Cardio", equipment = "Machine", category = ExerciseCategory.CARDIO.name),
        ExerciseEntity(name = "Stair Climber", muscleGroup = "Cardio", equipment = "Machine", category = ExerciseCategory.CARDIO.name),
        ExerciseEntity(name = "Jump Rope", muscleGroup = "Cardio", equipment = "Bodyweight", category = ExerciseCategory.CARDIO.name)
    )

    data class StarterRoutineSpec(
        val name: String,
        val notes: String,
        val exerciseNames: List<Triple<String, Int, Pair<Int, Int>>> // name, sets, (minReps, maxReps)
    )

    val starterRoutines: List<StarterRoutineSpec> = listOf(
        StarterRoutineSpec(
            name = "Push Day",
            notes = "Chest, shoulders, and triceps",
            exerciseNames = listOf(
                Triple("Barbell Bench Press", 4, 6 to 8),
                Triple("Incline Dumbbell Press", 3, 8 to 12),
                Triple("Overhead Press", 3, 8 to 10),
                Triple("Lateral Raise", 4, 12 to 15),
                Triple("Tricep Rope Pushdown", 3, 10 to 15)
            )
        ),
        StarterRoutineSpec(
            name = "Pull Day",
            notes = "Back, rear delts, and biceps",
            exerciseNames = listOf(
                Triple("Lat Pulldown", 4, 8 to 12),
                Triple("Barbell Row", 4, 6 to 10),
                Triple("Seated Cable Row", 3, 10 to 12),
                Triple("Face Pull", 3, 12 to 15),
                Triple("Hammer Curl", 3, 10 to 12)
            )
        ),
        StarterRoutineSpec(
            name = "Leg Day",
            notes = "Quads, hamstrings, glutes, and calves",
            exerciseNames = listOf(
                Triple("Barbell Back Squat", 4, 6 to 8),
                Triple("Romanian Deadlift", 3, 8 to 10),
                Triple("Leg Press", 3, 10 to 12),
                Triple("Seated Leg Curl", 3, 10 to 15),
                Triple("Standing Calf Raise", 4, 12 to 15)
            )
        )
    )
}
