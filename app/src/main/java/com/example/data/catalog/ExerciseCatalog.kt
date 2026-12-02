package com.example.data.catalog

import com.example.domain.model.Exercise

object ExerciseCatalog {
    val allExercises: List<Exercise> = pushUpAndChestExercises + upperLowerCoreExercises

    private val byId: Map<String, Exercise> = allExercises.associateBy { it.id }

    fun getById(id: String): Exercise? = byId[id]

    fun getPushUps(): List<Exercise> = allExercises.filter { it.isPushUp }

    fun getBandExercises(): List<Exercise> = allExercises.filter { it.usesBand }

    fun findSafeAlternatives(exercise: Exercise): List<Exercise> {
        return allExercises.filter {
            it.id != exercise.id &&
                !it.isAdvanced &&
                it.category == exercise.category
        }.take(6)
    }
}
