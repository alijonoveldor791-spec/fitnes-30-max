package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DaySetProgressEntity::class,
        WorkoutSessionEntity::class,
        BodyMeasurementEntity::class,
        CustomPlanEntity::class,
        FavoriteExerciseEntity::class,
        SkillStageProgressEntity::class,
        ProgressPhotoEntity::class,
        ActiveSessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FitnessDatabase : RoomDatabase() {
    abstract fun fitnessDao(): FitnessDao

    companion object {
        @Volatile
        private var INSTANCE: FitnessDatabase? = null

        fun getInstance(context: Context): FitnessDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FitnessDatabase::class.java,
                    "fitness30max.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
