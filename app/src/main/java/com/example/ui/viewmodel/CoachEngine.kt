package com.example.ui.viewmodel

import com.example.data.catalog.ExerciseCatalog
import com.example.domain.model.ProgramExerciseItem
import com.example.domain.model.WorkoutFormatters
import kotlin.math.ceil

data class CoachVoiceEvent(
    val id: Long,
    val phraseUz: String,
    val playRestBeep: Boolean = false
)

data class CoachUiState(
    val isActive: Boolean = false,
    val title: String = "",
    val dayIndex: Int? = null,
    val items: List<ProgramExerciseItem> = emptyList(),
    val currentExerciseIndex: Int = 0,
    val currentSetIndex: Int = 0,
    val completedSets: Map<String, Boolean> = emptyMap(), // "exIdx-setIdx"
    val actualSetReps: Map<String, Int> = emptyMap(), // "exIdx-setIdx" -> edited reps/sec
    val isStarted: Boolean = false,
    val isPaused: Boolean = false,
    val isResting: Boolean = false,
    val isRestPaused: Boolean = false,
    val restRemainingSeconds: Int = 0,
    val restTotalSeconds: Int = 60,
    val restEndEpochMillis: Long = 0L,
    val restIsExerciseTransition: Boolean = false,
    val restNextLabel: String = "",
    val elapsedSeconds: Int = 0,
    val elapsedBeforeResumeSeconds: Int = 0,
    val workoutStartedEpochMillis: Long = 0L,
    val adaptationNote: String? = null,
    val voiceEvent: CoachVoiceEvent? = null
)

object CoachEngine {

    fun setKey(exIdx: Int, setIdx: Int): String = "$exIdx-$setIdx"

    fun startWorkout(state: CoachUiState, nowMillis: Long): CoachUiState {
        return state.copy(
            isStarted = true,
            isPaused = false,
            workoutStartedEpochMillis = nowMillis,
            elapsedBeforeResumeSeconds = state.elapsedSeconds,
            voiceEvent = CoachVoiceEvent(nowMillis, "Mashg‘ulot boshlandi")
        )
    }

    fun toggleWorkoutPause(state: CoachUiState, nowMillis: Long): CoachUiState {
        if (!state.isStarted) return state
        return if (!state.isPaused) {
            val synced = syncClock(state, nowMillis)
            synced.copy(
                isPaused = true,
                elapsedBeforeResumeSeconds = synced.elapsedSeconds,
                workoutStartedEpochMillis = 0L,
                restEndEpochMillis = 0L
            )
        } else {
            val restEnd = if (state.isResting && !state.isRestPaused && state.restRemainingSeconds > 0) {
                nowMillis + state.restRemainingSeconds * 1000L
            } else 0L
            state.copy(
                isPaused = false,
                elapsedBeforeResumeSeconds = state.elapsedSeconds,
                workoutStartedEpochMillis = nowMillis,
                restEndEpochMillis = restEnd
            )
        }
    }

    fun markSetDone(
        state: CoachUiState,
        exIdx: Int = state.currentExerciseIndex,
        setIdx: Int = state.currentSetIndex,
        nowMillis: Long
    ): CoachUiState {
        val curItem = state.items.getOrNull(exIdx) ?: return state
        val key = setKey(exIdx, setIdx)
        val updatedDone = state.completedSets.toMutableMap().apply { put(key, true) }
        val updatedReps = state.actualSetReps.toMutableMap().apply {
            if (!containsKey(key)) put(key, curItem.reps)
        }

        val baseElapsed = if (state.isStarted && !state.isPaused) {
            syncElapsedOnly(state, nowMillis)
        } else {
            state.elapsedSeconds
        }
        val startedEpoch = nowMillis

        // Find next incomplete set in current exercise
        val nextSetInCur = (0 until curItem.sets).firstOrNull { s ->
            updatedDone[setKey(exIdx, s)] != true
        }

        if (nextSetInCur != null) {
            val restSec = curItem.restSeconds.coerceAtLeast(0)
            val curEx = ExerciseCatalog.getById(curItem.exerciseId)
            val targetStr = curEx?.let {
                WorkoutFormatters.formatPerSetTarget(it, updatedReps[setKey(exIdx, nextSetInCur)] ?: curItem.reps)
            } ?: "${curItem.reps}"
            val nextLabel = "Keyingi: ${nextSetInCur + 1}-set · $targetStr"
            return state.copy(
                isStarted = true,
                isPaused = false,
                completedSets = updatedDone,
                actualSetReps = updatedReps,
                currentExerciseIndex = exIdx,
                currentSetIndex = nextSetInCur,
                elapsedSeconds = baseElapsed,
                elapsedBeforeResumeSeconds = baseElapsed,
                workoutStartedEpochMillis = startedEpoch,
                isResting = restSec > 0,
                isRestPaused = false,
                restRemainingSeconds = restSec,
                restTotalSeconds = restSec.coerceAtLeast(1),
                restEndEpochMillis = if (restSec > 0) nowMillis + restSec * 1000L else 0L,
                restIsExerciseTransition = false,
                restNextLabel = nextLabel,
                voiceEvent = CoachVoiceEvent(
                    nowMillis,
                    "${setIdx + 1}-set bajarildi. $restSec soniya dam oling."
                )
            )
        }

        // Current exercise all sets done — check next exercise
        val nextExIdx = exIdx + 1
        val nextItem = state.items.getOrNull(nextExIdx)
        if (nextItem == null) {
            return state.copy(
                isStarted = true,
                isPaused = false,
                completedSets = updatedDone,
                actualSetReps = updatedReps,
                currentExerciseIndex = exIdx,
                currentSetIndex = (curItem.sets - 1).coerceAtLeast(0),
                elapsedSeconds = baseElapsed,
                elapsedBeforeResumeSeconds = baseElapsed,
                workoutStartedEpochMillis = startedEpoch,
                isResting = false,
                isRestPaused = false,
                restRemainingSeconds = 0,
                restEndEpochMillis = 0L,
                restIsExerciseTransition = false,
                restNextLabel = "",
                voiceEvent = CoachVoiceEvent(nowMillis, "Barcha mashqlar bajarildi! Barakalla!")
            )
        }

        val betweenRest = curItem.betweenExerciseRestSeconds.coerceAtLeast(0)
        val nextEx = ExerciseCatalog.getById(nextItem.exerciseId)
        val nextFirstSet = (0 until nextItem.sets).firstOrNull { s ->
            updatedDone[setKey(nextExIdx, s)] != true
        } ?: 0
        val nextTargetStr = nextEx?.let {
            WorkoutFormatters.formatPerSetTarget(it, updatedReps[setKey(nextExIdx, nextFirstSet)] ?: nextItem.reps)
        } ?: "${nextItem.reps}"
        val nextLabel = "Keyingi mashq: ${nextEx?.nameUz ?: nextItem.exerciseId} · $nextTargetStr"

        return state.copy(
            isStarted = true,
            isPaused = false,
            completedSets = updatedDone,
            actualSetReps = updatedReps,
            currentExerciseIndex = nextExIdx,
            currentSetIndex = nextFirstSet,
            elapsedSeconds = baseElapsed,
            elapsedBeforeResumeSeconds = baseElapsed,
            workoutStartedEpochMillis = startedEpoch,
            isResting = betweenRest > 0,
            isRestPaused = false,
            restRemainingSeconds = betweenRest,
            restTotalSeconds = betweenRest.coerceAtLeast(1),
            restEndEpochMillis = if (betweenRest > 0) nowMillis + betweenRest * 1000L else 0L,
            restIsExerciseTransition = true,
            restNextLabel = nextLabel,
            voiceEvent = CoachVoiceEvent(
                nowMillis,
                "Mashq yakunlandi. Keyingi mashqqacha $betweenRest soniya dam oling."
            )
        )
    }

    fun undoSet(state: CoachUiState, exIdx: Int, setIdx: Int): CoachUiState {
        val key = setKey(exIdx, setIdx)
        val updatedDone = state.completedSets.toMutableMap().apply { put(key, false) }
        return state.copy(
            completedSets = updatedDone,
            currentExerciseIndex = exIdx,
            currentSetIndex = setIdx,
            isResting = false,
            isRestPaused = false,
            restRemainingSeconds = 0,
            restEndEpochMillis = 0L
        )
    }

    fun selectSet(state: CoachUiState, exIdx: Int, setIdx: Int): CoachUiState {
        val item = state.items.getOrNull(exIdx) ?: return state
        return state.copy(
            currentExerciseIndex = exIdx,
            currentSetIndex = setIdx.coerceIn(0, (item.sets - 1).coerceAtLeast(0))
        )
    }

    fun updateSetReps(state: CoachUiState, exIdx: Int, setIdx: Int, newReps: Int): CoachUiState {
        val key = setKey(exIdx, setIdx)
        val clamped = newReps.coerceIn(1, 300)
        val updatedReps = state.actualSetReps.toMutableMap().apply { put(key, clamped) }
        return state.copy(actualSetReps = updatedReps)
    }

    fun adjustRestSeconds(state: CoachUiState, deltaSeconds: Int, nowMillis: Long): CoachUiState {
        if (!state.isResting) return state
        val currentRemaining = currentRestRemaining(state, nowMillis)
        val nextRemaining = (currentRemaining + deltaSeconds).coerceAtLeast(0)
        if (nextRemaining == 0) {
            return state.copy(
                isResting = false,
                isRestPaused = false,
                restRemainingSeconds = 0,
                restEndEpochMillis = 0L,
                voiceEvent = CoachVoiceEvent(nowMillis, "Dam olish yakunlandi", playRestBeep = true)
            )
        }
        val activeRunning = !state.isPaused && !state.isRestPaused
        return state.copy(
            restRemainingSeconds = nextRemaining,
            restTotalSeconds = maxOf(state.restTotalSeconds, nextRemaining),
            restEndEpochMillis = if (activeRunning) nowMillis + nextRemaining * 1000L else 0L
        )
    }

    fun toggleRestPause(state: CoachUiState, nowMillis: Long): CoachUiState {
        if (!state.isResting) return state
        return if (!state.isRestPaused) {
            val rem = currentRestRemaining(state, nowMillis).coerceAtLeast(1)
            state.copy(
                isRestPaused = true,
                restRemainingSeconds = rem,
                restEndEpochMillis = 0L
            )
        } else {
            val rem = state.restRemainingSeconds.coerceAtLeast(1)
            state.copy(
                isRestPaused = false,
                restEndEpochMillis = if (!state.isPaused) nowMillis + rem * 1000L else 0L
            )
        }
    }

    fun skipRest(state: CoachUiState, nowMillis: Long): CoachUiState {
        return state.copy(
            isResting = false,
            isRestPaused = false,
            restRemainingSeconds = 0,
            restEndEpochMillis = 0L,
            voiceEvent = CoachVoiceEvent(nowMillis, "Keyingi setga tayyorlaning")
        )
    }

    fun syncClock(state: CoachUiState, nowMillis: Long): CoachUiState {
        if (!state.isActive || !state.isStarted || state.isPaused) return state

        val newElapsed = syncElapsedOnly(state, nowMillis)
        if (!state.isResting || state.isRestPaused || state.restEndEpochMillis <= 0L) {
            return if (newElapsed != state.elapsedSeconds) {
                state.copy(elapsedSeconds = newElapsed)
            } else {
                state
            }
        }

        val diffMs = state.restEndEpochMillis - nowMillis
        val rem = ceil(diffMs / 1000.0).toInt()
        return if (rem <= 0) {
            state.copy(
                elapsedSeconds = newElapsed,
                isResting = false,
                isRestPaused = false,
                restRemainingSeconds = 0,
                restEndEpochMillis = 0L,
                voiceEvent = CoachVoiceEvent(
                    nowMillis,
                    "Dam olish tugadi! Keyingi harakatni boshlang",
                    playRestBeep = true
                )
            )
        } else if (rem != state.restRemainingSeconds || newElapsed != state.elapsedSeconds) {
            state.copy(
                elapsedSeconds = newElapsed,
                restRemainingSeconds = rem
            )
        } else {
            state
        }
    }

    fun calculateCompletedTotalVolume(state: CoachUiState): Int {
        var total = 0
        state.items.forEachIndexed { idx, item ->
            for (s in 0 until item.sets) {
                val key = setKey(idx, s)
                if (state.completedSets[key] == true) {
                    total += (state.actualSetReps[key] ?: item.reps)
                }
            }
        }
        return total
    }

    private fun syncElapsedOnly(state: CoachUiState, nowMillis: Long): Int {
        if (!state.isStarted || state.isPaused || state.workoutStartedEpochMillis <= 0L) {
            return state.elapsedSeconds
        }
        val deltaSec = ((nowMillis - state.workoutStartedEpochMillis) / 1000L).toInt().coerceAtLeast(0)
        return state.elapsedBeforeResumeSeconds + deltaSec
    }

    private fun currentRestRemaining(state: CoachUiState, nowMillis: Long): Int {
        if (!state.isResting) return 0
        if (state.isPaused || state.isRestPaused || state.restEndEpochMillis <= 0L) {
            return state.restRemainingSeconds.coerceAtLeast(0)
        }
        return ceil((state.restEndEpochMillis - nowMillis) / 1000.0).toInt().coerceAtLeast(0)
    }
}
