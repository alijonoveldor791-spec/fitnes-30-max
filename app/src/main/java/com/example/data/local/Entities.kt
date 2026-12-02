package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "day_set_progress", primaryKeys = ["dayIndex", "exerciseIndex", "setIndex"])
data class DaySetProgressEntity(
    val dayIndex: Int,
    val exerciseIndex: Int,
    val setIndex: Int,
    val completed: Boolean,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dateMillis: Long,
    val durationSeconds: Int,
    val totalSets: Int,
    val totalReps: Int,
    val dayIndex: Int?,
    val musclesWorked: String,
    val rpeNote: String = ""
)

@Entity(tableName = "body_measurements")
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateMillis: Long,
    val weightKg: Float,
    val waistCm: Float,
    val chestCm: Float,
    val armCm: Float,
    val thighCm: Float,
    val maxPushUps: Int,
    val maxPlankSec: Int
)

@Entity(tableName = "custom_plans")
data class CustomPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val assignedDaysCsv: String, // e.g. "0,3" for Dushanba, Payshanba
    val itemsJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_exercises")
data class FavoriteExerciseEntity(
    @PrimaryKey val exerciseId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "skill_stage_progress", primaryKeys = ["skillId", "stageIndex"])
data class SkillStageProgressEntity(
    val skillId: String,
    val stageIndex: Int,
    val painFreeChecked: Boolean,
    val techChecked: Boolean,
    val completed: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "progress_photos")
data class ProgressPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val filePath: String,
    val label: String,
    val note: String,
    val dateMillis: Long
)

@Entity(tableName = "active_session")
data class ActiveSessionEntity(
    @PrimaryKey val id: Int = 1,
    val title: String,
    val dayIndex: Int?,
    val currentExerciseIndex: Int,
    val currentSetIndex: Int,
    val elapsedSeconds: Int,
    val itemsJson: String,
    val completedSetsJson: String,
    val updatedAt: Long
)
