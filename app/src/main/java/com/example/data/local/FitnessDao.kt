package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FitnessDao {

    // 30-Day Progress
    @Query("SELECT * FROM day_set_progress")
    fun observeAllDaySetProgress(): Flow<List<DaySetProgressEntity>>

    @Query("SELECT * FROM day_set_progress")
    suspend fun getAllDaySetProgressOnce(): List<DaySetProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDaySetProgress(entity: DaySetProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllDaySetProgress(items: List<DaySetProgressEntity>)

    @Query("DELETE FROM day_set_progress")
    suspend fun clearAllDaySetProgress()

    // Workout Sessions
    @Query("SELECT * FROM workout_sessions ORDER BY dateMillis DESC")
    fun observeWorkoutSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions ORDER BY dateMillis DESC")
    suspend fun getWorkoutSessionsOnce(): List<WorkoutSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSession(session: WorkoutSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWorkoutSessions(sessions: List<WorkoutSessionEntity>)

    @Query("DELETE FROM workout_sessions")
    suspend fun clearWorkoutSessions()

    // Measurements
    @Query("SELECT * FROM body_measurements ORDER BY dateMillis ASC")
    fun observeMeasurements(): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements ORDER BY dateMillis ASC")
    suspend fun getMeasurementsOnce(): List<BodyMeasurementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: BodyMeasurementEntity): Long

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteMeasurement(id: Long)

    @Query("DELETE FROM body_measurements")
    suspend fun clearMeasurements()

    // Custom Plans
    @Query("SELECT * FROM custom_plans ORDER BY updatedAt DESC")
    fun observeCustomPlans(): Flow<List<CustomPlanEntity>>

    @Query("SELECT * FROM custom_plans ORDER BY updatedAt DESC")
    suspend fun getCustomPlansOnce(): List<CustomPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomPlan(plan: CustomPlanEntity): Long

    @Update
    suspend fun updateCustomPlan(plan: CustomPlanEntity)

    @Query("DELETE FROM custom_plans WHERE id = :id")
    suspend fun deleteCustomPlan(id: Long)

    @Query("DELETE FROM custom_plans")
    suspend fun clearCustomPlans()

    // Favorites
    @Query("SELECT * FROM favorite_exercises ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteExerciseEntity>>

    @Query("SELECT * FROM favorite_exercises")
    suspend fun getFavoritesOnce(): List<FavoriteExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteExerciseEntity)

    @Query("DELETE FROM favorite_exercises WHERE exerciseId = :exerciseId")
    suspend fun deleteFavorite(exerciseId: String)

    @Query("DELETE FROM favorite_exercises")
    suspend fun clearFavorites()

    // Skill Mastery
    @Query("SELECT * FROM skill_stage_progress")
    fun observeSkillProgress(): Flow<List<SkillStageProgressEntity>>

    @Query("SELECT * FROM skill_stage_progress")
    suspend fun getSkillProgressOnce(): List<SkillStageProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkillProgress(entity: SkillStageProgressEntity)

    @Query("DELETE FROM skill_stage_progress")
    suspend fun clearSkillProgress()

    // Progress Photos
    @Query("SELECT * FROM progress_photos ORDER BY dateMillis DESC")
    fun observeProgressPhotos(): Flow<List<ProgressPhotoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgressPhoto(photo: ProgressPhotoEntity): Long

    @Query("DELETE FROM progress_photos WHERE id = :id")
    suspend fun deleteProgressPhoto(id: Long)

    // Active Session (Resume)
    @Query("SELECT * FROM active_session WHERE id = 1")
    fun observeActiveSession(): Flow<ActiveSessionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveActiveSession(session: ActiveSessionEntity)

    @Query("DELETE FROM active_session")
    suspend fun clearActiveSession()
}
