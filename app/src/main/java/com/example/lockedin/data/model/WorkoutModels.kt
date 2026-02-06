package com.example.lockedin.data.model

data class WorkoutItem(
    val id: String = "",
    val exerciseId: String = "",
    val name: String = "",
    val part: String = "",
    val equipment: String = "",
    val countType: String = ""
)

data class WorkoutSet(
    val id: String = "",
    val weight: Double = 0.0,
    val reps: Int = 0
)

data class WorkoutStats(
    val totalVolume: Double = 0.0,
    val exercises: Int = 0,
    val sets: Int = 0,
    val reps: Int = 0
)

data class UiWorkoutItem(
    val item: WorkoutItem,
    val sets: List<WorkoutSet> = emptyList()
) {
    val setCount: Int get() = sets.size
    val volume: Double get() = sets.sumOf { it.weight * it.reps }
    val repsCount: Int get() = sets.sumOf { it.reps }
}
