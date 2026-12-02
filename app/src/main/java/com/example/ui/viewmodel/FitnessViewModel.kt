package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.ExerciseCatalog
import com.example.data.catalog.ProgramCatalog
import com.example.data.local.ActiveSessionEntity
import com.example.data.local.BodyMeasurementEntity
import com.example.data.local.CustomPlanEntity
import com.example.data.local.DaySetProgressEntity
import com.example.data.local.FitnessDatabase
import com.example.data.local.FitnessRepository
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProgressPhotoEntity
import com.example.data.local.SkillStageProgressEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.domain.model.BandResistance
import com.example.domain.model.CustomPlanItemModel
import com.example.domain.model.DayWorkout
import com.example.domain.model.Exercise
import com.example.domain.model.MuscleGroup
import com.example.domain.model.ProgramExerciseItem
import com.example.domain.model.ReadinessCheck
import com.example.domain.model.UserProfile
import com.example.domain.model.WorkoutPhase
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class FitnessViewModel(application: Application) : AndroidViewModel(application) {

    private val db = FitnessDatabase.getInstance(application)
    private val prefs = PreferencesRepository(application)
    private val repo = FitnessRepository(application, db.fitnessDao(), prefs)

    val profile: StateFlow<UserProfile> = repo.userProfile.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserProfile()
    )

    val program30: StateFlow<List<DayWorkout>> = profile.map { p ->
        ProgramCatalog.generate30DayProgram(p.maxPushUpsBaseline)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ProgramCatalog.generate30DayProgram(30)
    )

    val daySetProgress: StateFlow<List<DaySetProgressEntity>> = repo.daySetProgress.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val sessions: StateFlow<List<WorkoutSessionEntity>> = repo.workoutSessions.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val measurements: StateFlow<List<BodyMeasurementEntity>> = repo.measurements.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val customPlans: StateFlow<List<CustomPlanEntity>> = repo.customPlans.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val favoriteIds: StateFlow<Set<String>> = repo.favorites
        .map { list -> list.map { it.exerciseId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val skillProgress: StateFlow<List<SkillStageProgressEntity>> = repo.skillProgress.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val progressPhotos: StateFlow<List<ProgressPhotoEntity>> = repo.progressPhotos.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val activeSession: StateFlow<ActiveSessionEntity?> = repo.activeSession.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null
    )

    private val _coachState = MutableStateFlow(CoachUiState())
    val coachState: StateFlow<CoachUiState> = _coachState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var tickerJob: Job? = null

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showStatus(msg: String) {
        _statusMessage.value = msg
    }

    fun selectDay(dayIndex: Int) {
        viewModelScope.launch {
            repo.setCurrentDayIndex(dayIndex)
        }
    }

    fun toggleDaySet(dayIndex: Int, exerciseIndex: Int, setIndex: Int, currentDone: Boolean) {
        viewModelScope.launch {
            repo.toggleDaySet(dayIndex, exerciseIndex, setIndex, !currentDone)
        }
    }

    fun isDayCompleted(dayIndex: Int, progressList: List<DaySetProgressEntity>, plan: List<DayWorkout>): Boolean {
        val workout = plan.getOrNull(dayIndex) ?: return false
        if (workout.items.isEmpty()) return false
        val doneMap = progressList.filter { it.dayIndex == dayIndex && it.completed }
            .associate { "${it.exerciseIndex}-${it.setIndex}" to true }
        return workout.items.indices.all { exIdx ->
            val sets = workout.items[exIdx].sets
            (0 until sets).all { setIdx -> doneMap["$exIdx-$setIdx"] == true }
        }
    }

    fun toggleFavorite(exerciseId: String) {
        viewModelScope.launch {
            val isFav = exerciseId in favoriteIds.value
            repo.toggleFavorite(exerciseId, isFav)
        }
    }

    fun saveCustomPlan(
        id: Long = 0,
        name: String,
        assignedDays: List<Int>,
        items: List<CustomPlanItemModel>
    ) {
        viewModelScope.launch {
            repo.saveCustomPlan(id, name, assignedDays, items)
            _statusMessage.value = "Shaxsiy reja saqlandi"
        }
    }

    fun deleteCustomPlan(id: Long) {
        viewModelScope.launch {
            repo.deleteCustomPlan(id)
            _statusMessage.value = "Reja o‘chirildi"
        }
    }

    fun duplicateCustomPlan(plan: CustomPlanEntity) {
        viewModelScope.launch {
            repo.duplicateCustomPlan(plan)
            _statusMessage.value = "Reja nusxalandi"
        }
    }

    fun createMusclePlan(muscle: MuscleGroup, exercises: List<Exercise>) {
        if (exercises.isEmpty()) return
        val items = exercises.map {
            CustomPlanItemModel(
                exerciseId = it.id,
                sets = it.defaultSets,
                reps = it.defaultReps,
                restSeconds = it.defaultRestSeconds,
                bandResistance = if (it.usesBand) BandResistance.MEDIUM else BandResistance.NONE
            )
        }
        saveCustomPlan(
            name = "${muscle.titleUz} — Shaxsiy reja",
            assignedDays = emptyList(),
            items = items
        )
    }

    fun updateSkillStage(skillId: String, stageIndex: Int, painFree: Boolean, techOk: Boolean) {
        viewModelScope.launch {
            repo.updateSkillStage(skillId, stageIndex, painFree, techOk)
        }
    }

    fun saveMeasurement(
        weightKg: Float,
        waistCm: Float,
        chestCm: Float,
        armCm: Float,
        thighCm: Float,
        maxPushUps: Int,
        maxPlankSec: Int
    ) {
        viewModelScope.launch {
            repo.saveMeasurement(
                BodyMeasurementEntity(
                    dateMillis = System.currentTimeMillis(),
                    weightKg = weightKg,
                    waistCm = waistCm,
                    chestCm = chestCm,
                    armCm = armCm,
                    thighCm = thighCm,
                    maxPushUps = maxPushUps,
                    maxPlankSec = maxPlankSec
                )
            )
            val current = profile.value
            repo.updateProfile(
                current.copy(
                    weightKg = weightKg,
                    maxPushUpsBaseline = maxPushUps
                )
            )
            _statusMessage.value = "O‘lchovlar va natijalar saqlandi"
        }
    }

    fun addProgressPhoto(uri: Uri, label: String, note: String) {
        viewModelScope.launch {
            val ok = repo.saveProgressPhotoFromUri(uri, label, note)
            _statusMessage.value = if (ok) "Surat qurilma xotirasiga saqlandi" else "Suratni saqlab bo‘lmadi"
        }
    }

    fun deleteProgressPhoto(photo: ProgressPhotoEntity) {
        viewModelScope.launch {
            repo.deleteProgressPhoto(photo)
        }
    }

    fun updateProfile(newProfile: UserProfile) {
        viewModelScope.launch {
            repo.updateProfile(newProfile)
            if (newProfile.reminderEnabled) {
                ReminderScheduler.scheduleDailyReminder(
                    getApplication(),
                    newProfile.reminderHour,
                    newProfile.reminderMinute
                )
            } else {
                ReminderScheduler.cancelReminder(getApplication())
            }
            _statusMessage.value = "Profil sozlamalari saqlandi"
        }
    }

    fun toggleTheme(dark: Boolean) {
        viewModelScope.launch {
            repo.setDarkTheme(dark)
        }
    }

    suspend fun exportJson(): String = repo.exportAllToJson()

    fun importJson(jsonText: String) {
        viewModelScope.launch {
            val ok = repo.importAllFromJson(jsonText)
            _statusMessage.value = if (ok) {
                "Ma’lumotlar muvaffaqiyatli tiklandi"
            } else {
                "JSON fayl formati noto‘g‘ri"
            }
        }
    }

    // ==================== SMART ADAPTATION & VIRTUAL COACH ====================

    fun startCoachForDay(dayIndex: Int, readiness: ReadinessCheck) {
        val dayWorkout = program30.value.getOrNull(dayIndex) ?: return
        val (adaptedItems, note) = adaptItems(dayWorkout.items, readiness)
        val title = "${dayIndex + 1}-kun · ${dayWorkout.weekdayTitleUz}"
        launchCoachSession(title = title, dayIndex = dayIndex, items = adaptedItems, note = note)
    }

    fun startQuickWorkout(minutes: Int) {
        val items = when {
            minutes <= 15 -> listOf(
                ProgramExerciseItem("warmup_arm_circles", 1, 30, 15, BandResistance.NONE, WorkoutPhase.WARMUP),
                ProgramExerciseItem("pushup_standard", 3, 14, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("bodyweight_squat", 3, 15, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("reverse_crunch", 2, 12, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("plank", 2, 30, 45, BandResistance.NONE, WorkoutPhase.MAIN)
            )
            minutes <= 20 -> listOf(
                ProgramExerciseItem("warmup_arm_circles", 1, 30, 15, BandResistance.NONE, WorkoutPhase.WARMUP),
                ProgramExerciseItem("warmup_cat_cow", 1, 10, 15, BandResistance.NONE, WorkoutPhase.WARMUP),
                ProgramExerciseItem("pushup_standard", 3, 15, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("band_bent_over_row", 3, 12, 60, BandResistance.MEDIUM, WorkoutPhase.MAIN),
                ProgramExerciseItem("bodyweight_squat", 3, 15, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("plank", 2, 35, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("stretch_child_pose", 1, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN)
            )
            minutes <= 30 -> listOf(
                ProgramExerciseItem("warmup_arm_circles", 1, 40, 15, BandResistance.NONE, WorkoutPhase.WARMUP),
                ProgramExerciseItem("warmup_wrist_prep", 1, 40, 15, BandResistance.NONE, WorkoutPhase.WARMUP),
                ProgramExerciseItem("pushup_standard", 3, 15, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("band_bent_over_row", 3, 14, 60, BandResistance.MEDIUM, WorkoutPhase.MAIN),
                ProgramExerciseItem("band_shoulder_press", 3, 12, 60, BandResistance.MEDIUM, WorkoutPhase.MAIN),
                ProgramExerciseItem("bodyweight_squat", 3, 15, 60, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("glute_bridge", 3, 15, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("reverse_crunch", 3, 12, 45, BandResistance.NONE, WorkoutPhase.MAIN),
                ProgramExerciseItem("stretch_child_pose", 2, 30, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN)
            )
            else -> {
                val curDay = profile.value.currentDayIndex
                program30.value.getOrNull(curDay)?.items ?: emptyList()
            }
        }
        launchCoachSession(
            title = "Tezkor mashg‘ulot ($minutes daq)",
            dayIndex = null,
            items = items,
            note = "$minutes daqiqalik tezkor rejim ishga tushirildi."
        )
    }

    fun startCustomPlan(plan: CustomPlanEntity) {
        val customItems = FitnessRepository.decodeCustomItems(plan.itemsJson)
        if (customItems.isEmpty()) {
            _statusMessage.value = "Ushbu rejada mashqlar mavjud emas"
            return
        }
        val items = customItems.map {
            ProgramExerciseItem(
                exerciseId = it.exerciseId,
                sets = it.sets,
                reps = it.reps,
                restSeconds = it.restSeconds,
                bandResistance = it.bandResistance,
                phase = WorkoutPhase.MAIN,
                betweenExerciseRestSeconds = it.betweenExerciseRestSeconds
            )
        }
        launchCoachSession(title = plan.name, dayIndex = null, items = items, note = null)
    }

    fun resumeLastSession() {
        val saved = activeSession.value ?: return
        val items = decodeProgramItems(saved.itemsJson)
        if (items.isEmpty()) return
        val (completed, actualReps) = decodeSessionProgressJson(saved.completedSetsJson)
        val now = System.currentTimeMillis()

        _coachState.value = CoachUiState(
            isActive = true,
            title = saved.title,
            dayIndex = saved.dayIndex,
            items = items,
            currentExerciseIndex = saved.currentExerciseIndex.coerceIn(0, items.lastIndex),
            currentSetIndex = saved.currentSetIndex,
            completedSets = completed,
            actualSetReps = actualReps,
            isStarted = true,
            isPaused = false,
            elapsedSeconds = saved.elapsedSeconds,
            elapsedBeforeResumeSeconds = saved.elapsedSeconds,
            workoutStartedEpochMillis = now,
            voiceEvent = CoachVoiceEvent(now, "Mashg‘ulotni davom ettiring")
        )
        startTicker()
    }

    private fun adaptItems(
        original: List<ProgramExerciseItem>,
        readiness: ReadinessCheck
    ): Pair<List<ProgramExerciseItem>, String?> {
        if (readiness.hasPain) {
            val recovery = listOf(
                ProgramExerciseItem("warmup_cat_cow", 2, 10, 20, BandResistance.NONE, WorkoutPhase.WARMUP, 30),
                ProgramExerciseItem("bird_dog", 2, 8, 45, BandResistance.NONE, WorkoutPhase.MAIN, 60),
                ProgramExerciseItem("glute_bridge", 2, 12, 45, BandResistance.NONE, WorkoutPhase.MAIN, 60),
                ProgramExerciseItem("brisk_walk", 1, 15, 30, BandResistance.NONE, WorkoutPhase.MAIN, 45),
                ProgramExerciseItem("stretch_child_pose", 2, 35, 15, BandResistance.NONE, WorkoutPhase.COOLDOWN, 20)
            )
            return recovery to "Og‘riq (${readiness.painArea.ifBlank { "noqulaylik" }}) qayd etildi. Xavfsiz tiklanish rejimi tanlandi — og‘riq kuchaysa to‘xtating."
        }

        val lowEnergy = readiness.energyLevel <= 2 || readiness.muscleFatigue >= 4
        var list = original.map { item ->
            if (lowEnergy && item.phase == WorkoutPhase.MAIN) {
                item.copy(
                    sets = (item.sets - 1).coerceAtLeast(1),
                    reps = (item.reps * 0.8f).toInt().coerceAtLeast(5),
                    restSeconds = item.restSeconds + 15
                )
            } else item
        }

        val maxMainCount = when {
            readiness.availableMinutes <= 15 -> 3
            readiness.availableMinutes <= 20 -> 4
            readiness.availableMinutes <= 30 -> 5
            else -> list.size
        }
        val warmups = list.filter { it.phase == WorkoutPhase.WARMUP }.take(if (readiness.availableMinutes <= 20) 1 else 2)
        val mains = list.filter { it.phase == WorkoutPhase.MAIN }.take(maxMainCount)
        val cooldowns = list.filter { it.phase == WorkoutPhase.COOLDOWN }.take(1)
        list = (warmups + mains + cooldowns).ifEmpty { list }

        val note = when {
            lowEnergy -> "Energiya past yoki charchoq yuqori: setlar va takrorlar yengillashtirildi, dam olish +15 soniyaga oshirildi."
            readiness.availableMinutes <= 30 -> "Mashg‘ulot ${readiness.availableMinutes} daqiqalik vaqtingizga moslashtirildi."
            else -> null
        }
        return list to note
    }

    private fun launchCoachSession(
        title: String,
        dayIndex: Int?,
        items: List<ProgramExerciseItem>,
        note: String?
    ) {
        if (items.isEmpty()) return
        _coachState.value = CoachUiState(
            isActive = true,
            title = title,
            dayIndex = dayIndex,
            items = items,
            currentExerciseIndex = 0,
            currentSetIndex = 0,
            completedSets = emptyMap(),
            actualSetReps = emptyMap(),
            isStarted = false,
            isPaused = false,
            isResting = false,
            isRestPaused = false,
            restRemainingSeconds = 0,
            elapsedSeconds = 0,
            adaptationNote = note
        )
        persistActiveCoachSession()
    }

    fun coachStart() {
        val now = System.currentTimeMillis()
        _coachState.update { CoachEngine.startWorkout(it, now) }
        startTicker()
        persistActiveCoachSession()
    }

    fun coachTogglePause() {
        val now = System.currentTimeMillis()
        _coachState.update { CoachEngine.toggleWorkoutPause(it, now) }
        persistActiveCoachSession()
    }

    fun coachMarkSetDone(
        exIdx: Int = _coachState.value.currentExerciseIndex,
        setIdx: Int = _coachState.value.currentSetIndex
    ) {
        val now = System.currentTimeMillis()
        val prevDayIdx = _coachState.value.dayIndex
        _coachState.update { CoachEngine.markSetDone(it, exIdx, setIdx, now) }
        if (prevDayIdx != null) {
            viewModelScope.launch {
                repo.toggleDaySet(prevDayIdx, exIdx, setIdx, true)
            }
        }
        startTicker()
        persistActiveCoachSession()
    }

    fun coachUndoSet(exIdx: Int, setIdx: Int) {
        val prevDayIdx = _coachState.value.dayIndex
        _coachState.update { CoachEngine.undoSet(it, exIdx, setIdx) }
        if (prevDayIdx != null) {
            viewModelScope.launch {
                repo.toggleDaySet(prevDayIdx, exIdx, setIdx, false)
            }
        }
        persistActiveCoachSession()
    }

    fun coachSelectSet(exIdx: Int, setIdx: Int) {
        _coachState.update { CoachEngine.selectSet(it, exIdx, setIdx) }
        persistActiveCoachSession()
    }

    fun coachUpdateSetReps(exIdx: Int, setIdx: Int, newReps: Int) {
        _coachState.update { CoachEngine.updateSetReps(it, exIdx, setIdx, newReps) }
        persistActiveCoachSession()
    }

    fun coachSkipRest() {
        val now = System.currentTimeMillis()
        _coachState.update { CoachEngine.skipRest(it, now) }
        persistActiveCoachSession()
    }

    fun coachToggleRestPause() {
        val now = System.currentTimeMillis()
        _coachState.update { CoachEngine.toggleRestPause(it, now) }
        persistActiveCoachSession()
    }

    fun coachAddRestSeconds(delta: Int) {
        val now = System.currentTimeMillis()
        _coachState.update { CoachEngine.adjustRestSeconds(it, delta, now) }
        persistActiveCoachSession()
    }

    fun coachSyncClock() {
        val now = System.currentTimeMillis()
        _coachState.update { CoachEngine.syncClock(it, now) }
    }

    fun coachNextExercise() {
        _coachState.update { st ->
            val nextIdx = (st.currentExerciseIndex + 1).coerceAtMost((st.items.size - 1).coerceAtLeast(0))
            val nextItem = st.items.getOrNull(nextIdx)
            val firstIncomplete = if (nextItem != null) {
                (0 until nextItem.sets).firstOrNull { s ->
                    st.completedSets[CoachEngine.setKey(nextIdx, s)] != true
                } ?: 0
            } else 0
            st.copy(
                currentExerciseIndex = nextIdx,
                currentSetIndex = firstIncomplete,
                isResting = false,
                isRestPaused = false,
                restRemainingSeconds = 0,
                restEndEpochMillis = 0L,
                voiceEvent = CoachVoiceEvent(System.currentTimeMillis(), "Keyingi mashq")
            )
        }
        persistActiveCoachSession()
    }

    fun coachPrevExercise() {
        _coachState.update { st ->
            val prevIdx = (st.currentExerciseIndex - 1).coerceAtLeast(0)
            val prevItem = st.items.getOrNull(prevIdx)
            val firstIncomplete = if (prevItem != null) {
                (0 until prevItem.sets).firstOrNull { s ->
                    st.completedSets[CoachEngine.setKey(prevIdx, s)] != true
                } ?: 0
            } else 0
            st.copy(
                currentExerciseIndex = prevIdx,
                currentSetIndex = firstIncomplete,
                isResting = false,
                isRestPaused = false,
                restRemainingSeconds = 0,
                restEndEpochMillis = 0L
            )
        }
        persistActiveCoachSession()
    }

    fun coachSwapExercise(newExerciseId: String) {
        val newEx = ExerciseCatalog.getById(newExerciseId) ?: return
        _coachState.update { st ->
            val updated = st.items.toMutableList()
            val old = updated.getOrNull(st.currentExerciseIndex) ?: return@update st
            updated[st.currentExerciseIndex] = old.copy(
                exerciseId = newEx.id,
                reps = newEx.defaultReps,
                restSeconds = newEx.defaultRestSeconds,
                bandResistance = if (newEx.usesBand) BandResistance.MEDIUM else BandResistance.NONE
            )
            st.copy(
                items = updated,
                currentSetIndex = 0,
                isResting = false,
                isRestPaused = false,
                restRemainingSeconds = 0,
                restEndEpochMillis = 0L
            )
        }
        persistActiveCoachSession()
    }

    fun coachFinishWorkout() {
        val synced = CoachEngine.syncClock(_coachState.value, System.currentTimeMillis())
        tickerJob?.cancel()
        val doneCount = synced.completedSets.count { it.value }
        val totalReps = CoachEngine.calculateCompletedTotalVolume(synced)
        val muscles = mutableSetOf<String>()
        synced.items.forEachIndexed { idx, item ->
            val ex = ExerciseCatalog.getById(item.exerciseId)
            val setsDoneForEx = (0 until item.sets).count { s -> synced.completedSets["$idx-$s"] == true }
            if (setsDoneForEx > 0) {
                ex?.primaryMuscles?.forEach { muscles.add(it.titleUz) }
            }
        }
        viewModelScope.launch {
            repo.saveCompletedWorkout(
                WorkoutSessionEntity(
                    title = synced.title,
                    dateMillis = System.currentTimeMillis(),
                    durationSeconds = synced.elapsedSeconds.coerceAtLeast(60),
                    totalSets = doneCount,
                    totalReps = totalReps,
                    dayIndex = synced.dayIndex,
                    musclesWorked = muscles.joinToString(", ")
                )
            )
            if (synced.dayIndex != null && synced.dayIndex < 29) {
                repo.setCurrentDayIndex(synced.dayIndex + 1)
            }
            _coachState.value = CoachUiState()
            _statusMessage.value = "Mashg‘ulot tarixga saqlandi!"
        }
    }

    fun coachExitKeepResume() {
        coachSyncClock()
        tickerJob?.cancel()
        persistActiveCoachSession()
        _coachState.update { it.copy(isActive = false) }
    }

    fun discardSavedResume() {
        viewModelScope.launch { repo.clearActiveSession() }
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            var tickCount = 0
            while (true) {
                delay(500L)
                val st = _coachState.value
                if (!st.isActive) break
                val now = System.currentTimeMillis()
                val next = CoachEngine.syncClock(st, now)
                if (next !== st) {
                    _coachState.value = next
                }
                tickCount++
                if (tickCount % 20 == 0 && st.isStarted && !st.isPaused) {
                    persistActiveCoachSession()
                }
            }
        }
    }

    private fun persistActiveCoachSession() {
        val st = _coachState.value
        if (!st.isActive || st.items.isEmpty()) return
        viewModelScope.launch {
            repo.saveActiveSession(
                ActiveSessionEntity(
                    id = 1,
                    title = st.title,
                    dayIndex = st.dayIndex,
                    currentExerciseIndex = st.currentExerciseIndex,
                    currentSetIndex = st.currentSetIndex,
                    elapsedSeconds = st.elapsedSeconds,
                    itemsJson = encodeProgramItems(st.items),
                    completedSetsJson = encodeSessionProgressJson(st.completedSets, st.actualSetReps),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    override fun onCleared() {
        tickerJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun encodeProgramItems(items: List<ProgramExerciseItem>): String {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(JSONObject().apply {
                    put("exerciseId", item.exerciseId)
                    put("sets", item.sets)
                    put("reps", item.reps)
                    put("restSeconds", item.restSeconds)
                    put("bandResistance", item.bandResistance.name)
                    put("phase", item.phase.name)
                    put("betweenExerciseRestSeconds", item.betweenExerciseRestSeconds)
                })
            }
            return arr.toString()
        }

        fun decodeProgramItems(json: String): List<ProgramExerciseItem> {
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    ProgramExerciseItem(
                        exerciseId = o.getString("exerciseId"),
                        sets = o.optInt("sets", 3),
                        reps = o.optInt("reps", 12),
                        restSeconds = o.optInt("restSeconds", 60),
                        bandResistance = runCatching {
                            BandResistance.valueOf(o.optString("bandResistance", "NONE"))
                        }.getOrDefault(BandResistance.NONE),
                        phase = runCatching {
                            WorkoutPhase.valueOf(o.optString("phase", "MAIN"))
                        }.getOrDefault(WorkoutPhase.MAIN),
                        betweenExerciseRestSeconds = o.optInt("betweenExerciseRestSeconds", 90)
                    )
                }
            }.getOrDefault(emptyList())
        }

        fun encodeSessionProgressJson(
            doneMap: Map<String, Boolean>,
            repsMap: Map<String, Int>
        ): String {
            val doneObj = JSONObject()
            doneMap.forEach { (k, v) -> doneObj.put(k, v) }
            val repsObj = JSONObject()
            repsMap.forEach { (k, v) -> repsObj.put(k, v) }
            return JSONObject().apply {
                put("done", doneObj)
                put("reps", repsObj)
            }.toString()
        }

        fun decodeSessionProgressJson(json: String): Pair<Map<String, Boolean>, Map<String, Int>> {
            return runCatching {
                val root = JSONObject(json)
                if (root.has("done")) {
                    val doneOut = mutableMapOf<String, Boolean>()
                    val doneObj = root.optJSONObject("done")
                    doneObj?.keys()?.forEach { k -> doneOut[k] = doneObj.optBoolean(k, false) }

                    val repsOut = mutableMapOf<String, Int>()
                    val repsObj = root.optJSONObject("reps")
                    repsObj?.keys()?.forEach { k -> repsOut[k] = repsObj.optInt(k, 0) }
                    doneOut to repsOut
                } else {
                    val doneOut = mutableMapOf<String, Boolean>()
                    root.keys().forEach { k -> doneOut[k] = root.optBoolean(k, false) }
                    doneOut to emptyMap<String, Int>()
                }
            }.getOrDefault(emptyMap<String, Boolean>() to emptyMap<String, Int>())
        }
    }
}
