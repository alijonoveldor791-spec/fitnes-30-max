package com.example

import com.example.data.catalog.ExerciseCatalog
import com.example.data.catalog.MediaCatalog
import com.example.data.catalog.ProgramCatalog
import com.example.domain.model.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FitnessCatalogAndProgramTest {

    @Test
    fun `catalog has at least 80 distinct exercises and 25 pushups across all 14 categories`() {
        val all = ExerciseCatalog.allExercises
        assertTrue("Expected >= 80 exercises, got ${all.size}", all.size >= 80)

        val uniqueIds = all.map { it.id }.toSet()
        assertEquals("Exercise IDs must be unique", all.size, uniqueIds.size)

        val pushUps = ExerciseCatalog.getPushUps()
        assertTrue("Expected >= 25 push-up variations, got ${pushUps.size}", pushUps.size >= 25)

        val bandExercises = ExerciseCatalog.getBandExercises()
        assertTrue("Expected >= 15 band exercises, got ${bandExercises.size}", bandExercises.size >= 15)

        MuscleGroup.entries.forEach { group ->
            val count = all.count { it.category == group }
            assertTrue("Category ${group.titleUz} must have at least 1 exercise", count >= 1)
        }
    }

    @Test
    fun `every exercise has verified offline media metadata with zero duplicate assets`() {
        val assetsRoot = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        ).firstOrNull { it.exists() }
        assertNotNull("Assets directory must exist", assetsRoot)

        val catalogFile = File(assetsRoot!!, "exercises/media_catalog.json")
        assertTrue("media_catalog.json must exist", catalogFile.exists())

        val mediaMap = MediaCatalog.parseCatalogMap(catalogFile.readText(Charsets.UTF_8))
        val all = ExerciseCatalog.allExercises
        assertEquals("Every catalog exercise must have media metadata", all.size, mediaMap.size)

        val usedAnimations = mutableSetOf<String>()
        val usedStarts = mutableSetOf<String>()
        val usedFinishes = mutableSetOf<String>()

        all.forEach { ex ->
            val entry = mediaMap[ex.id]
            assertNotNull("Missing media metadata for ${ex.id}", entry)
            assertTrue("Media entry must be verified for ${ex.id}", entry!!.verified)

            assertTrue(
                "Missing front SVG base ${entry.musclesFrontBase}",
                File(assetsRoot, entry.musclesFrontBase).length() > 0L
            )
            assertTrue(
                "Missing back SVG base ${entry.musclesBackBase}",
                File(assetsRoot, entry.musclesBackBase).length() > 0L
            )

            (entry.primaryMuscleIds + entry.secondaryMuscleIds).distinct().forEach { mid ->
                val svgFile = File(assetsRoot, "muscles/muscle_$mid.svg")
                assertTrue("Missing muscle SVG muscle_$mid.svg", svgFile.exists() && svgFile.length() > 0L)
            }

            entry.animationAsset?.let { anim ->
                assertTrue("Duplicate animation asset $anim", usedAnimations.add(anim))
                assertTrue("Missing animation file $anim", File(assetsRoot, anim).length() > 0L)
            }
            entry.startImageAsset?.let { start ->
                assertTrue("Duplicate start image $start", usedStarts.add(start))
                assertTrue("Missing start image $start", File(assetsRoot, start).length() > 0L)
            }
            entry.finishImageAsset?.let { finish ->
                assertTrue("Duplicate finish image $finish", usedFinishes.add(finish))
                assertTrue("Missing finish image $finish", File(assetsRoot, finish).length() > 0L)
            }
        }
    }

    @Test
    fun `30 day program has 30 valid days and excludes advanced exercises`() {
        val days = ProgramCatalog.generate30DayProgram(maxPushUpsBaseline = 30)
        assertEquals(30, days.size)

        days.forEachIndexed { idx, day ->
            assertEquals(idx, day.dayIndex)
            assertTrue("Day ${idx + 1} should have items", day.items.isNotEmpty())
            day.items.forEach { item ->
                val ex = ExerciseCatalog.getById(item.exerciseId)
                assertNotNull("Day ${idx + 1} references missing exercise ${item.exerciseId}", ex)
                assertFalse(
                    "Advanced exercise ${item.exerciseId} should not be auto-scheduled in 30-day starter plan",
                    ex!!.isAdvanced
                )
            }
        }
    }

    @Test
    fun `skill mastery paths reference valid exercises`() {
        assertEquals(7, ProgramCatalog.skillMasteryPaths.size)
        ProgramCatalog.skillMasteryPaths.forEach { path ->
            assertNotNull(ExerciseCatalog.getById(path.targetExerciseId))
            assertTrue(path.stages.isNotEmpty())
            path.stages.forEach { stage ->
                assertNotNull(
                    "Skill ${path.id} stage ${stage.stageNumber} references missing ${stage.exerciseId}",
                    ExerciseCatalog.getById(stage.exerciseId)
                )
            }
        }
    }

    @Test
    fun `workout formatters display explicit Uzbek text for reps, seconds, and unilateral exercises`() {
        val pushup = ExerciseCatalog.getById("pushup_standard")!!
        assertEquals("3 set, har birida 15 marta", com.example.domain.model.WorkoutFormatters.formatSetsAndReps(pushup, 3, 15))
        assertEquals("15 marta", com.example.domain.model.WorkoutFormatters.formatPerSetTarget(pushup, 15))

        val plank = ExerciseCatalog.getById("plank")!!
        assertEquals("3 set, har birida 45 soniya", com.example.domain.model.WorkoutFormatters.formatSetsAndReps(plank, 3, 45))

        val archer = ExerciseCatalog.getById("pushup_archer")!!
        assertEquals("Har bir qo‘lga 10 marta", com.example.domain.model.WorkoutFormatters.formatPerSetTarget(archer, 10))
        assertEquals("3 set, har bir qo‘lga 10 marta", com.example.domain.model.WorkoutFormatters.formatSetsAndReps(archer, 3, 10))

        val lunge = ExerciseCatalog.getById("reverse_lunge")!!
        assertEquals("Har bir oyoqqa 12 marta", com.example.domain.model.WorkoutFormatters.formatPerSetTarget(lunge, 12))
        assertEquals("3 set, har bir oyoqqa 12 marta", com.example.domain.model.WorkoutFormatters.formatSetsAndReps(lunge, 3, 12))

        assertEquals("01:15", com.example.domain.model.WorkoutFormatters.formatTimerMmSs(75))
    }

    @Test
    fun `coach engine handles set completion, undo, actual reps, rest controls, and screen-off sync`() {
        val items = listOf(
            com.example.domain.model.ProgramExerciseItem(
                exerciseId = "pushup_standard",
                sets = 2,
                reps = 15,
                restSeconds = 75,
                betweenExerciseRestSeconds = 90
            ),
            com.example.domain.model.ProgramExerciseItem(
                exerciseId = "plank",
                sets = 2,
                reps = 40,
                restSeconds = 60,
                betweenExerciseRestSeconds = 90
            )
        )
        var state = com.example.ui.viewmodel.CoachUiState(
            isActive = true,
            title = "Test",
            items = items
        )

        val t0 = 1_000_000L
        state = com.example.ui.viewmodel.CoachEngine.startWorkout(state, t0)
        assertTrue(state.isStarted)

        // Edit actual reps on set 0 from 15 -> 18
        state = com.example.ui.viewmodel.CoachEngine.updateSetReps(state, 0, 0, 18)
        state = com.example.ui.viewmodel.CoachEngine.markSetDone(state, 0, 0, t0 + 10_000L)
        assertTrue(state.completedSets["0-0"] == true)
        assertTrue(state.isResting)
        assertFalse(state.restIsExerciseTransition)
        assertEquals(75, state.restRemainingSeconds)
        assertEquals(1, state.currentSetIndex)
        assertEquals(18, com.example.ui.viewmodel.CoachEngine.calculateCompletedTotalVolume(state))

        // Adjust rest -15s then +15s, then pause/resume
        state = com.example.ui.viewmodel.CoachEngine.adjustRestSeconds(state, -15, t0 + 10_000L)
        assertEquals(60, state.restRemainingSeconds)
        state = com.example.ui.viewmodel.CoachEngine.adjustRestSeconds(state, 15, t0 + 10_000L)
        assertEquals(75, state.restRemainingSeconds)

        state = com.example.ui.viewmodel.CoachEngine.toggleRestPause(state, t0 + 20_000L)
        assertTrue(state.isRestPaused)
        assertEquals(65, state.restRemainingSeconds)

        // Resume rest and simulate screen turning off for 70s -> rest completes, elapsed advances
        state = com.example.ui.viewmodel.CoachEngine.toggleRestPause(state, t0 + 30_000L)
        assertFalse(state.isRestPaused)
        state = com.example.ui.viewmodel.CoachEngine.syncClock(state, t0 + 100_000L)
        assertFalse(state.isResting)
        assertEquals(0, state.restRemainingSeconds)
        assertEquals(100, state.elapsedSeconds)
        assertTrue(state.voiceEvent?.playRestBeep == true)

        // Undo set 0-0 -> reverts completion and focuses back on 0-0
        state = com.example.ui.viewmodel.CoachEngine.undoSet(state, 0, 0)
        assertFalse(state.completedSets["0-0"] == true)
        assertEquals(0, state.currentExerciseIndex)
        assertEquals(0, state.currentSetIndex)

        // Re-complete 0-0 and complete 0-1 -> triggers betweenExerciseRestSeconds (90s)
        state = com.example.ui.viewmodel.CoachEngine.markSetDone(state, 0, 0, t0 + 110_000L)
        state = com.example.ui.viewmodel.CoachEngine.skipRest(state, t0 + 111_000L)
        state = com.example.ui.viewmodel.CoachEngine.markSetDone(state, 0, 1, t0 + 120_000L)
        assertTrue(state.isResting)
        assertTrue(state.restIsExerciseTransition)
        assertEquals(90, state.restRemainingSeconds)
        assertEquals(1, state.currentExerciseIndex)
        assertEquals(0, state.currentSetIndex)
    }
}
