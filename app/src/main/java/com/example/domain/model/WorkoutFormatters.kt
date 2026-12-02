package com.example.domain.model

object WorkoutFormatters {

    private val lowerBodyCategories = setOf(
        MuscleGroup.QUADS,
        MuscleGroup.HAMSTRINGS,
        MuscleGroup.GLUTES,
        MuscleGroup.CALVES
    )

    fun isDurationBased(exercise: Exercise): Boolean =
        exercise.unit == ExerciseUnit.SECONDS || exercise.unit == ExerciseUnit.MINUTES

    fun isLegUnilateral(exercise: Exercise): Boolean {
        if (exercise.category in lowerBodyCategories) return true
        return exercise.primaryMuscles.any { it in lowerBodyCategories } &&
            exercise.category !in setOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS, MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.FOREARMS)
    }

    fun formatUnitShort(exercise: Exercise): String = when (exercise.unit) {
        ExerciseUnit.SECONDS -> "soniya"
        ExerciseUnit.MINUTES -> "daqiqa"
        ExerciseUnit.REPS, ExerciseUnit.REPS_PER_SIDE -> "marta"
    }

    fun formatPerSetTarget(exercise: Exercise, value: Int): String = when (exercise.unit) {
        ExerciseUnit.SECONDS -> "$value soniya"
        ExerciseUnit.MINUTES -> "$value daqiqa"
        ExerciseUnit.REPS_PER_SIDE -> {
            if (isLegUnilateral(exercise)) "Har bir oyoqqa $value marta"
            else "Har bir qo‘lga $value marta"
        }
        ExerciseUnit.REPS -> "$value marta"
    }

    fun formatSetsAndReps(exercise: Exercise, sets: Int, value: Int): String = when (exercise.unit) {
        ExerciseUnit.REPS_PER_SIDE -> {
            val side = if (isLegUnilateral(exercise)) "har bir oyoqqa" else "har bir qo‘lga"
            "$sets set, $side $value marta"
        }
        else -> "$sets set, har birida ${formatPerSetTarget(exercise, value)}"
    }

    fun formatTotalVolume(exercise: Exercise, sets: Int, value: Int): String {
        val total = (sets * value).coerceAtLeast(0)
        return when (exercise.unit) {
            ExerciseUnit.SECONDS -> "$total soniya"
            ExerciseUnit.MINUTES -> "$total daqiqa"
            ExerciseUnit.REPS_PER_SIDE -> "$total marta (har tomon)"
            ExerciseUnit.REPS -> "$total marta"
        }
    }

    fun formatTimerMmSs(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val m = clamped / 60
        val s = clamped % 60
        val mStr = if (m < 10) "0$m" else "$m"
        val sStr = if (s < 10) "0$s" else "$s"
        return "$mStr:$sStr"
    }
}
