package com.surya.fittrack

/** A library exercise definition (muscle + equipment tags). Not the logged Exercise. */
data class ExDef(val name: String, val muscle: String, val equip: String, val bodyweight: Boolean = false)

object ExerciseLib {
    val all = listOf(
        // Chest
        ExDef("Barbell Bench Press", "Chest", "Barbell"),
        ExDef("Incline Barbell Press", "Chest", "Barbell"),
        ExDef("Dumbbell Bench Press", "Chest", "Dumbbell"),
        ExDef("Incline Dumbbell Press", "Chest", "Dumbbell"),
        ExDef("Dumbbell Flyes", "Chest", "Dumbbell"),
        ExDef("Cable Crossover", "Chest", "Cable"),
        ExDef("Chest Press Machine", "Chest", "Machine"),
        ExDef("Push-up", "Chest", "Bodyweight", true),
        ExDef("Dips", "Chest", "Bodyweight", true),
        // Back
        ExDef("Deadlift", "Back", "Barbell"),
        ExDef("Barbell Row", "Back", "Barbell"),
        ExDef("Pull-up", "Back", "Bodyweight", true),
        ExDef("Chin-up", "Back", "Bodyweight", true),
        ExDef("Lat Pulldown", "Back", "Cable"),
        ExDef("Seated Cable Row", "Back", "Cable"),
        ExDef("Dumbbell Row", "Back", "Dumbbell"),
        ExDef("T-Bar Row", "Back", "Machine"),
        ExDef("Face Pull", "Back", "Cable"),
        ExDef("Hyperextension", "Back", "Bodyweight", true),
        // Shoulders
        ExDef("Overhead Press", "Shoulders", "Barbell"),
        ExDef("Dumbbell Shoulder Press", "Shoulders", "Dumbbell"),
        ExDef("Arnold Press", "Shoulders", "Dumbbell"),
        ExDef("Lateral Raise", "Shoulders", "Dumbbell"),
        ExDef("Front Raise", "Shoulders", "Dumbbell"),
        ExDef("Rear Delt Flye", "Shoulders", "Dumbbell"),
        ExDef("Shoulder Press Machine", "Shoulders", "Machine"),
        ExDef("Upright Row", "Shoulders", "Barbell"),
        ExDef("Shrug", "Shoulders", "Dumbbell"),
        // Biceps
        ExDef("Barbell Curl", "Biceps", "Barbell"),
        ExDef("Dumbbell Curl", "Biceps", "Dumbbell"),
        ExDef("Hammer Curl", "Biceps", "Dumbbell"),
        ExDef("Preacher Curl", "Biceps", "Machine"),
        ExDef("Cable Curl", "Biceps", "Cable"),
        ExDef("Concentration Curl", "Biceps", "Dumbbell"),
        // Triceps
        ExDef("Close-Grip Bench Press", "Triceps", "Barbell"),
        ExDef("Triceps Pushdown", "Triceps", "Cable"),
        ExDef("Overhead Triceps Extension", "Triceps", "Dumbbell"),
        ExDef("Skull Crusher", "Triceps", "Barbell"),
        ExDef("Triceps Dips", "Triceps", "Bodyweight", true),
        ExDef("Triceps Kickback", "Triceps", "Dumbbell"),
        // Legs
        ExDef("Back Squat", "Legs", "Barbell"),
        ExDef("Front Squat", "Legs", "Barbell"),
        ExDef("Leg Press", "Legs", "Machine"),
        ExDef("Romanian Deadlift", "Legs", "Barbell"),
        ExDef("Leg Extension", "Legs", "Machine"),
        ExDef("Leg Curl", "Legs", "Machine"),
        ExDef("Bulgarian Split Squat", "Legs", "Dumbbell"),
        ExDef("Walking Lunge", "Legs", "Dumbbell"),
        ExDef("Goblet Squat", "Legs", "Dumbbell"),
        ExDef("Hack Squat", "Legs", "Machine"),
        // Glutes
        ExDef("Hip Thrust", "Glutes", "Barbell"),
        ExDef("Glute Bridge", "Glutes", "Bodyweight", true),
        ExDef("Cable Kickback", "Glutes", "Cable"),
        ExDef("Sumo Deadlift", "Glutes", "Barbell"),
        // Calves
        ExDef("Standing Calf Raise", "Calves", "Machine"),
        ExDef("Seated Calf Raise", "Calves", "Machine"),
        ExDef("Calf Raise", "Calves", "Bodyweight", true),
        // Core
        ExDef("Plank", "Core", "Bodyweight", true),
        ExDef("Hanging Leg Raise", "Core", "Bodyweight", true),
        ExDef("Cable Crunch", "Core", "Cable"),
        ExDef("Russian Twist", "Core", "Bodyweight", true),
        ExDef("Ab Wheel", "Core", "Bodyweight", true),
        ExDef("Sit-up", "Core", "Bodyweight", true),
        // Forearms
        ExDef("Wrist Curl", "Forearms", "Dumbbell"),
        ExDef("Farmer's Carry", "Forearms", "Dumbbell"),
        // Cardio
        ExDef("Treadmill Run", "Cardio", "Machine"),
        ExDef("Cycling", "Cardio", "Machine"),
        ExDef("Rowing Machine", "Cardio", "Machine"),
        ExDef("Jump Rope", "Cardio", "Bodyweight", true),
        ExDef("Burpees", "Cardio", "Bodyweight", true)
    )

    val muscles = listOf("All", "Chest", "Back", "Shoulders", "Biceps", "Triceps", "Legs", "Glutes", "Calves", "Core", "Forearms", "Cardio")

    fun muscleOf(name: String): String? = all.firstOrNull { it.name == name }?.muscle

    fun search(query: String, muscle: String): List<ExDef> {
        val q = query.trim().lowercase()
        return all.filter { (muscle == "All" || it.muscle == muscle) && (q.isEmpty() || it.name.lowercase().contains(q)) }
    }
}

/** Starter plans loaded as ordinary editable routines. */
object StarterPlans {
    private fun ex(n: String, sets: Int, reps: String) = Exercise(n, sets, reps)

    fun pushPullLegs() = Routine(
        "Push / Pull / Legs",
        mutableListOf(
            WorkoutDay("Day 1 - Push", mutableListOf(
                ex("Barbell Bench Press", 4, "6-8"), ex("Overhead Press", 3, "8-10"),
                ex("Incline Dumbbell Press", 3, "10"), ex("Lateral Raise", 3, "12-15"),
                ex("Triceps Pushdown", 3, "12")
            )),
            WorkoutDay("Day 2 - Pull", mutableListOf(
                ex("Deadlift", 3, "5"), ex("Pull-up", 3, "8-10"),
                ex("Seated Cable Row", 3, "10"), ex("Face Pull", 3, "15"),
                ex("Barbell Curl", 3, "10")
            )),
            WorkoutDay("Day 3 - Legs", mutableListOf(
                ex("Back Squat", 4, "6-8"), ex("Romanian Deadlift", 3, "8-10"),
                ex("Leg Press", 3, "12"), ex("Leg Curl", 3, "12"),
                ex("Standing Calf Raise", 4, "15")
            ))
        )
    )

    fun upperLower() = Routine(
        "Upper / Lower",
        mutableListOf(
            WorkoutDay("Day 1 - Upper", mutableListOf(
                ex("Barbell Bench Press", 4, "6-8"), ex("Barbell Row", 4, "6-8"),
                ex("Overhead Press", 3, "8-10"), ex("Lat Pulldown", 3, "10"),
                ex("Dumbbell Curl", 3, "12"), ex("Triceps Pushdown", 3, "12")
            )),
            WorkoutDay("Day 2 - Lower", mutableListOf(
                ex("Back Squat", 4, "6-8"), ex("Romanian Deadlift", 3, "8"),
                ex("Leg Press", 3, "12"), ex("Leg Curl", 3, "12"),
                ex("Standing Calf Raise", 4, "15"), ex("Plank", 3, "60s")
            ))
        )
    )

    fun fullBody() = Routine(
        "Full Body (A/B/C)", rotation = true,
        days = mutableListOf(
            WorkoutDay("Workout A", mutableListOf(
                ex("Back Squat", 3, "5"), ex("Barbell Bench Press", 3, "5"),
                ex("Barbell Row", 3, "5"), ex("Plank", 3, "60s")
            )),
            WorkoutDay("Workout B", mutableListOf(
                ex("Deadlift", 1, "5"), ex("Overhead Press", 3, "5"),
                ex("Pull-up", 3, "8"), ex("Hanging Leg Raise", 3, "12")
            )),
            WorkoutDay("Workout C", mutableListOf(
                ex("Front Squat", 3, "5"), ex("Incline Dumbbell Press", 3, "8"),
                ex("Seated Cable Row", 3, "10"), ex("Hip Thrust", 3, "10")
            ))
        )
    )

    fun fiveByFive() = Routine(
        "StrongLifts 5×5", rotation = true,
        days = mutableListOf(
            WorkoutDay("Workout A", mutableListOf(
                ex("Back Squat", 5, "5"), ex("Barbell Bench Press", 5, "5"), ex("Barbell Row", 5, "5")
            )),
            WorkoutDay("Workout B", mutableListOf(
                ex("Back Squat", 5, "5"), ex("Overhead Press", 5, "5"), ex("Deadlift", 1, "5")
            ))
        )
    )

    val all = listOf(
        "Push / Pull / Legs" to { pushPullLegs() },
        "Upper / Lower" to { upperLower() },
        "Full Body A/B/C" to { fullBody() },
        "5×5" to { fiveByFive() }
    )
}
