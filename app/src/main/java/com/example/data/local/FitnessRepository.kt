package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.domain.model.BandResistance
import com.example.domain.model.CustomPlanItemModel
import com.example.domain.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class FitnessRepository(
    private val context: Context,
    private val dao: FitnessDao,
    private val prefs: PreferencesRepository
) {
    val userProfile: Flow<UserProfile> = prefs.userProfile
    val daySetProgress: Flow<List<DaySetProgressEntity>> = dao.observeAllDaySetProgress()
    val workoutSessions: Flow<List<WorkoutSessionEntity>> = dao.observeWorkoutSessions()
    val measurements: Flow<List<BodyMeasurementEntity>> = dao.observeMeasurements()
    val customPlans: Flow<List<CustomPlanEntity>> = dao.observeCustomPlans()
    val favorites: Flow<List<FavoriteExerciseEntity>> = dao.observeFavorites()
    val skillProgress: Flow<List<SkillStageProgressEntity>> = dao.observeSkillProgress()
    val progressPhotos: Flow<List<ProgressPhotoEntity>> = dao.observeProgressPhotos()
    val activeSession: Flow<ActiveSessionEntity?> = dao.observeActiveSession()

    suspend fun ensureSeeded() {
        if (!prefs.isSeeded()) {
            if (dao.getMeasurementsOnce().isEmpty()) {
                dao.insertMeasurement(
                    BodyMeasurementEntity(
                        dateMillis = System.currentTimeMillis(),
                        weightKg = 70f,
                        waistCm = 84f,
                        chestCm = 98f,
                        armCm = 34f,
                        thighCm = 55f,
                        maxPushUps = 30,
                        maxPlankSec = 60
                    )
                )
            }
            prefs.markSeeded()
        }
    }

    suspend fun updateProfile(profile: UserProfile) = prefs.updateProfile(profile)
    suspend fun setCurrentDayIndex(dayIndex: Int) = prefs.setCurrentDayIndex(dayIndex)
    suspend fun setDarkTheme(enabled: Boolean) = prefs.setDarkTheme(enabled)

    suspend fun toggleDaySet(dayIndex: Int, exerciseIndex: Int, setIndex: Int, completed: Boolean) {
        dao.upsertDaySetProgress(
            DaySetProgressEntity(
                dayIndex = dayIndex,
                exerciseIndex = exerciseIndex,
                setIndex = setIndex,
                completed = completed
            )
        )
    }

    suspend fun saveCompletedWorkout(session: WorkoutSessionEntity) {
        dao.insertWorkoutSession(session)
        dao.clearActiveSession()
    }

    suspend fun saveMeasurement(measurement: BodyMeasurementEntity) {
        dao.insertMeasurement(measurement)
    }

    suspend fun deleteMeasurement(id: Long) = dao.deleteMeasurement(id)

    suspend fun toggleFavorite(exerciseId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.deleteFavorite(exerciseId)
        else dao.insertFavorite(FavoriteExerciseEntity(exerciseId))
    }

    suspend fun saveCustomPlan(
        id: Long = 0,
        name: String,
        assignedDays: List<Int>,
        items: List<CustomPlanItemModel>
    ): Long {
        val itemsJson = encodeCustomItems(items)
        val csv = assignedDays.distinct().sorted().joinToString(",")
        val entity = CustomPlanEntity(
            id = id,
            name = name.ifBlank { "Mening mashg‘ulotim" },
            assignedDaysCsv = csv,
            itemsJson = itemsJson,
            updatedAt = System.currentTimeMillis()
        )
        return dao.insertCustomPlan(entity)
    }

    suspend fun deleteCustomPlan(id: Long) = dao.deleteCustomPlan(id)

    suspend fun duplicateCustomPlan(plan: CustomPlanEntity) {
        dao.insertCustomPlan(
            plan.copy(
                id = 0,
                name = "${plan.name} (nusxa)",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateSkillStage(
        skillId: String,
        stageIndex: Int,
        painFreeChecked: Boolean,
        techChecked: Boolean
    ) {
        dao.upsertSkillProgress(
            SkillStageProgressEntity(
                skillId = skillId,
                stageIndex = stageIndex,
                painFreeChecked = painFreeChecked,
                techChecked = techChecked,
                completed = painFreeChecked && techChecked
            )
        )
    }

    suspend fun saveProgressPhotoFromUri(uri: Uri, label: String, note: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "progress_photos").apply { mkdirs() }
                val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext false
                dao.insertProgressPhoto(
                    ProgressPhotoEntity(
                        filePath = file.absolutePath,
                        label = label,
                        note = note,
                        dateMillis = System.currentTimeMillis()
                    )
                )
                true
            }.getOrDefault(false)
        }

    suspend fun deleteProgressPhoto(photo: ProgressPhotoEntity) = withContext(Dispatchers.IO) {
        runCatching { File(photo.filePath).delete() }
        dao.deleteProgressPhoto(photo.id)
    }

    suspend fun saveActiveSession(session: ActiveSessionEntity) = dao.saveActiveSession(session)
    suspend fun clearActiveSession() = dao.clearActiveSession()

    // ==================== JSON EXPORT / IMPORT ====================
    suspend fun exportAllToJson(): String = withContext(Dispatchers.IO) {
        val profile = prefs.getProfileOnce()
        val root = JSONObject()
        root.put("app", "FITNESS 30 MAX")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val profileObj = JSONObject().apply {
            put("weightKg", profile.weightKg.toDouble())
            put("heightCm", profile.heightCm)
            put("maxPushUpsBaseline", profile.maxPushUpsBaseline)
            put("trainingTimeLabel", profile.trainingTimeLabel)
            put("goalLabel", profile.goalLabel)
            put("darkTheme", profile.darkTheme)
            put("reminderEnabled", profile.reminderEnabled)
            put("reminderHour", profile.reminderHour)
            put("reminderMinute", profile.reminderMinute)
            put("voiceCoachEnabled", profile.voiceCoachEnabled)
            put("soundEnabled", profile.soundEnabled)
            put("vibrationEnabled", profile.vibrationEnabled)
            put("currentDayIndex", profile.currentDayIndex)
        }
        root.put("profile", profileObj)

        val dayArr = JSONArray()
        dao.getAllDaySetProgressOnce().forEach {
            dayArr.put(JSONObject().apply {
                put("dayIndex", it.dayIndex)
                put("exerciseIndex", it.exerciseIndex)
                put("setIndex", it.setIndex)
                put("completed", it.completed)
                put("completedAt", it.completedAt)
            })
        }
        root.put("daySetProgress", dayArr)

        val sessionsArr = JSONArray()
        dao.getWorkoutSessionsOnce().forEach {
            sessionsArr.put(JSONObject().apply {
                put("title", it.title)
                put("dateMillis", it.dateMillis)
                put("durationSeconds", it.durationSeconds)
                put("totalSets", it.totalSets)
                put("totalReps", it.totalReps)
                put("dayIndex", it.dayIndex ?: -1)
                put("musclesWorked", it.musclesWorked)
                put("rpeNote", it.rpeNote)
            })
        }
        root.put("workoutSessions", sessionsArr)

        val measArr = JSONArray()
        dao.getMeasurementsOnce().forEach {
            measArr.put(JSONObject().apply {
                put("dateMillis", it.dateMillis)
                put("weightKg", it.weightKg.toDouble())
                put("waistCm", it.waistCm.toDouble())
                put("chestCm", it.chestCm.toDouble())
                put("armCm", it.armCm.toDouble())
                put("thighCm", it.thighCm.toDouble())
                put("maxPushUps", it.maxPushUps)
                put("maxPlankSec", it.maxPlankSec)
            })
        }
        root.put("measurements", measArr)

        val plansArr = JSONArray()
        dao.getCustomPlansOnce().forEach {
            plansArr.put(JSONObject().apply {
                put("name", it.name)
                put("assignedDaysCsv", it.assignedDaysCsv)
                put("itemsJson", it.itemsJson)
                put("updatedAt", it.updatedAt)
            })
        }
        root.put("customPlans", plansArr)

        val favArr = JSONArray()
        dao.getFavoritesOnce().forEach { favArr.put(it.exerciseId) }
        root.put("favorites", favArr)

        val skillArr = JSONArray()
        dao.getSkillProgressOnce().forEach {
            skillArr.put(JSONObject().apply {
                put("skillId", it.skillId)
                put("stageIndex", it.stageIndex)
                put("painFreeChecked", it.painFreeChecked)
                put("techChecked", it.techChecked)
                put("completed", it.completed)
            })
        }
        root.put("skillProgress", skillArr)

        root.toString(2)
    }

    suspend fun importAllFromJson(jsonText: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonText)
            root.optJSONObject("profile")?.let { p ->
                prefs.updateProfile(
                    UserProfile(
                        weightKg = p.optDouble("weightKg", 70.0).toFloat(),
                        heightCm = p.optInt("heightCm", 178),
                        maxPushUpsBaseline = p.optInt("maxPushUpsBaseline", 30),
                        trainingTimeLabel = p.optString("trainingTimeLabel", "Kechqurun (ishdan keyin)"),
                        goalLabel = p.optString("goalLabel", "Qorin yog‘ini kamaytirish, pressni tiklash"),
                        darkTheme = p.optBoolean("darkTheme", true),
                        reminderEnabled = p.optBoolean("reminderEnabled", false),
                        reminderHour = p.optInt("reminderHour", 20),
                        reminderMinute = p.optInt("reminderMinute", 0),
                        voiceCoachEnabled = p.optBoolean("voiceCoachEnabled", true),
                        soundEnabled = p.optBoolean("soundEnabled", true),
                        vibrationEnabled = p.optBoolean("vibrationEnabled", true),
                        currentDayIndex = p.optInt("currentDayIndex", 0).coerceIn(0, 29)
                    )
                )
            }

            root.optJSONArray("daySetProgress")?.let { arr ->
                dao.clearAllDaySetProgress()
                val items = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    DaySetProgressEntity(
                        dayIndex = o.getInt("dayIndex"),
                        exerciseIndex = o.getInt("exerciseIndex"),
                        setIndex = o.getInt("setIndex"),
                        completed = o.getBoolean("completed"),
                        completedAt = o.optLong("completedAt", System.currentTimeMillis())
                    )
                }
                dao.insertAllDaySetProgress(items)
            }

            root.optJSONArray("workoutSessions")?.let { arr ->
                dao.clearWorkoutSessions()
                val sessions = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val dIdx = o.optInt("dayIndex", -1)
                    WorkoutSessionEntity(
                        title = o.getString("title"),
                        dateMillis = o.getLong("dateMillis"),
                        durationSeconds = o.getInt("durationSeconds"),
                        totalSets = o.getInt("totalSets"),
                        totalReps = o.getInt("totalReps"),
                        dayIndex = if (dIdx >= 0) dIdx else null,
                        musclesWorked = o.optString("musclesWorked", ""),
                        rpeNote = o.optString("rpeNote", "")
                    )
                }
                dao.insertAllWorkoutSessions(sessions)
            }

            root.optJSONArray("measurements")?.let { arr ->
                dao.clearMeasurements()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertMeasurement(
                        BodyMeasurementEntity(
                            dateMillis = o.getLong("dateMillis"),
                            weightKg = o.getDouble("weightKg").toFloat(),
                            waistCm = o.getDouble("waistCm").toFloat(),
                            chestCm = o.getDouble("chestCm").toFloat(),
                            armCm = o.getDouble("armCm").toFloat(),
                            thighCm = o.getDouble("thighCm").toFloat(),
                            maxPushUps = o.getInt("maxPushUps"),
                            maxPlankSec = o.getInt("maxPlankSec")
                        )
                    )
                }
            }

            root.optJSONArray("customPlans")?.let { arr ->
                dao.clearCustomPlans()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertCustomPlan(
                        CustomPlanEntity(
                            name = o.getString("name"),
                            assignedDaysCsv = o.optString("assignedDaysCsv", ""),
                            itemsJson = o.getString("itemsJson"),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("favorites")?.let { arr ->
                dao.clearFavorites()
                for (i in 0 until arr.length()) {
                    dao.insertFavorite(FavoriteExerciseEntity(arr.getString(i)))
                }
            }

            root.optJSONArray("skillProgress")?.let { arr ->
                dao.clearSkillProgress()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertSkillProgress(
                        SkillStageProgressEntity(
                            skillId = o.getString("skillId"),
                            stageIndex = o.getInt("stageIndex"),
                            painFreeChecked = o.optBoolean("painFreeChecked", false),
                            techChecked = o.optBoolean("techChecked", false),
                            completed = o.optBoolean("completed", false)
                        )
                    )
                }
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        fun encodeCustomItems(items: List<CustomPlanItemModel>): String {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(JSONObject().apply {
                    put("exerciseId", item.exerciseId)
                    put("sets", item.sets)
                    put("reps", item.reps)
                    put("restSeconds", item.restSeconds)
                    put("bandResistance", item.bandResistance.name)
                    put("betweenExerciseRestSeconds", item.betweenExerciseRestSeconds)
                })
            }
            return arr.toString()
        }

        fun decodeCustomItems(json: String): List<CustomPlanItemModel> {
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    CustomPlanItemModel(
                        exerciseId = o.getString("exerciseId"),
                        sets = o.optInt("sets", 3),
                        reps = o.optInt("reps", 12),
                        restSeconds = o.optInt("restSeconds", 60),
                        bandResistance = runCatching {
                            BandResistance.valueOf(o.optString("bandResistance", "NONE"))
                        }.getOrDefault(BandResistance.NONE),
                        betweenExerciseRestSeconds = o.optInt("betweenExerciseRestSeconds", 90)
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
