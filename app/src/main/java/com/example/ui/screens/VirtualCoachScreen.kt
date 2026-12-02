package com.example.ui.screens

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.catalog.ExerciseCatalog
import com.example.data.catalog.MediaCatalog
import com.example.domain.model.BandResistance
import com.example.domain.model.Exercise
import com.example.domain.model.ProgramExerciseItem
import com.example.domain.model.UserProfile
import com.example.domain.model.WorkoutFormatters
import com.example.ui.components.AnatomicalMuscleDiagram
import com.example.ui.components.ExerciseMediaPlayerCard
import com.example.ui.components.ProgressRing
import com.example.ui.theme.LocalFitnessColors
import com.example.ui.theme.MetricNumberTextStyle
import com.example.ui.theme.TimerDisplayTextStyle
import com.example.ui.viewmodel.CoachEngine
import com.example.ui.viewmodel.CoachUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VirtualCoachScreen(
    state: CoachUiState,
    profile: UserProfile,
    onStart: () -> Unit,
    onTogglePause: () -> Unit,
    onMarkSetDone: (Int, Int) -> Unit,
    onUndoSet: (Int, Int) -> Unit,
    onSelectSet: (Int, Int) -> Unit,
    onUpdateSetReps: (Int, Int, Int) -> Unit,
    onSkipRest: () -> Unit,
    onToggleRestPause: () -> Unit,
    onAddRestSeconds: (Int) -> Unit,
    onSyncClock: () -> Unit,
    onNextExercise: () -> Unit,
    onPrevExercise: () -> Unit,
    onSwapExercise: (String) -> Unit,
    onFinishWorkout: () -> Unit,
    onExitKeepResume: () -> Unit
) {
    BackHandler { onExitKeepResume() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val semantic = LocalFitnessColors.current

    var showSwapDialog by remember { mutableStateOf(false) }
    var techniqueExpanded by remember(state.currentExerciseIndex) { mutableStateOf(false) }

    // Recalculate wall-clock elapsed & rest timers immediately on screen unlock / resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onSyncClock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Text-to-Speech setup
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val uz = Locale.Builder().setLanguage("uz").setRegion("UZ").build()
                val res = instance?.setLanguage(uz)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    instance?.setLanguage(Locale.getDefault())
                }
                ttsReady = true
            }
        }
        instance
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    LaunchedEffect(state.voiceEvent?.id) {
        val event = state.voiceEvent ?: return@LaunchedEffect
        if (profile.voiceCoachEnabled && ttsReady) {
            runCatching {
                tts.speak(event.phraseUz, TextToSpeech.QUEUE_FLUSH, null, event.id.toString())
            }
        }
        if (event.playRestBeep && profile.soundEnabled) {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
                tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
            }
        }
        if (profile.vibrationEnabled) {
            triggerHaptic(context)
        }
    }

    val currentItem = state.items.getOrNull(state.currentExerciseIndex)
    val currentExercise = currentItem?.let { ExerciseCatalog.getById(it.exerciseId) }
    val currentMedia = remember(currentExercise?.id) {
        currentExercise?.let { MediaCatalog.getForExercise(context, it.id) }
    }

    val totalSetsAll = remember(state.items) { state.items.sumOf { it.sets }.coerceAtLeast(1) }
    val doneSetsCount = state.completedSets.count { it.value }
    val overallProgress = (doneSetsCount.toFloat() / totalSetsAll.toFloat()).coerceIn(0f, 1f)
    val allWorkoutSetsDone = doneSetsCount >= totalSetsAll

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. Top Bar + Overall Progress
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onExitKeepResume,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("coach_exit_keep_resume")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Chiqish va saqlash")
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                    Text(
                        text = "Joriy mashq: ${state.currentExerciseIndex + 1}/${state.items.size} · " +
                            "Joriy set: ${state.currentSetIndex + 1}/${currentItem?.sets ?: 1} · " +
                            WorkoutFormatters.formatTimerMmSs(state.elapsedSeconds),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                TextButton(
                    onClick = onFinishWorkout,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("coach_finish_top_button")
                ) {
                    Text("Yakunlash", style = MaterialTheme.typography.labelLarge)
                }
            }

            LinearProgressIndicator(
                progress = { overallProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = semantic.completed,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )

            // Scrollable Workout Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!state.adaptationNote.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = semantic.infoContainer,
                        border = BorderStroke(1.dp, semantic.info)
                    ) {
                        Text(
                            text = state.adaptationNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Active Rest Timer Card (pinned at top when resting)
                if (state.isResting) {
                    RestTimerCard(
                        remainingSeconds = state.restRemainingSeconds,
                        totalSeconds = state.restTotalSeconds,
                        isRestPaused = state.isRestPaused,
                        isExerciseTransition = state.restIsExerciseTransition,
                        nextLabel = state.restNextLabel,
                        onDecrease15 = { onAddRestSeconds(-15) },
                        onIncrease15 = { onAddRestSeconds(15) },
                        onToggleRestPause = onToggleRestPause,
                        onSkipRest = onSkipRest
                    )
                }

                if (currentExercise != null && currentItem != null) {
                    // 2. Current Exercise Name + Phase / Band + Visible Safety Warning
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Text(
                                    text = "Mashq ${state.currentExerciseIndex + 1}/${state.items.size} · ${currentItem.phase.labelUz}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            if (currentItem.bandResistance != BandResistance.NONE) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = semantic.warningContainer,
                                    border = BorderStroke(1.dp, semantic.warning)
                                ) {
                                    Text(
                                        text = currentItem.bandResistance.labelUz,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = semantic.onWarningContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = currentExercise.nameUz,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        if (currentExercise.safetyNotes.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = semantic.warningContainer,
                                border = BorderStroke(1.dp, semantic.warning)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = "Xavfsizlik ogohlantirishi",
                                        tint = semantic.warning,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = currentExercise.safetyNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.onWarningContainer
                                    )
                                }
                            }
                        }
                    }

                    // 3. Large Realistic Media / Animation Card
                    ExerciseMediaPlayerCard(
                        exercise = currentExercise,
                        compact = false
                    )

                    // 4. Workout Metrics Card (Large Numbers + Clear Non-Abbreviated Summary)
                    WorkoutMetricsCard(
                        exercise = currentExercise,
                        item = currentItem,
                        currentSetIndex = state.currentSetIndex
                    )

                    // 5. Per-Set Interactive Cards (Done / Current / Pending + Undo + Edit Reps)
                    SetManagementSection(
                        exercise = currentExercise,
                        item = currentItem,
                        exIdx = state.currentExerciseIndex,
                        currentSetIndex = state.currentSetIndex,
                        completedSets = state.completedSets,
                        actualSetReps = state.actualSetReps,
                        onMarkSetDone = { setIdx -> onMarkSetDone(state.currentExerciseIndex, setIdx) },
                        onUndoSet = { setIdx -> onUndoSet(state.currentExerciseIndex, setIdx) },
                        onSelectSet = { setIdx -> onSelectSet(state.currentExerciseIndex, setIdx) },
                        onUpdateSetReps = { setIdx, reps -> onUpdateSetReps(state.currentExerciseIndex, setIdx, reps) }
                    )

                    // 6a. Collapsible "Bajarish texnikasi"
                    CollapsibleTechniqueCard(
                        exercise = currentExercise,
                        expanded = techniqueExpanded,
                        onToggle = { techniqueExpanded = !techniqueExpanded }
                    )

                    // 6b. Working Muscles Anatomical SVG Diagram
                    AnatomicalMuscleDiagram(
                        primaryMuscles = currentExercise.primaryMuscles,
                        secondaryMuscles = currentExercise.secondaryMuscles,
                        primaryMuscleIds = currentMedia?.primaryMuscleIds,
                        secondaryMuscleIds = currentMedia?.secondaryMuscleIds,
                        showLegend = true
                    )
                }
            }

            // 7 & 8. Sticky One-Handed Bottom Controls
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 7. Primary Bottom CTA
                    when {
                        !state.isStarted -> {
                            Button(
                                onClick = onStart,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("coach_start_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Mashg‘ulotni boshlash", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        allWorkoutSetsDone -> {
                            Button(
                                onClick = onFinishWorkout,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = semantic.completed,
                                    contentColor = semantic.onCompleted
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("coach_finish_bottom_button")
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Mashg‘ulotni yakunlash", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        else -> {
                            Button(
                                onClick = {
                                    onMarkSetDone(state.currentExerciseIndex, state.currentSetIndex)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("coach_set_done_button")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${state.currentSetIndex + 1}-set bajarildi",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    // 8. Previous / Swap / Pause / Next Exercise Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPrevExercise,
                            enabled = state.currentExerciseIndex > 0,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("coach_prev_exercise_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Oldingi", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { showSwapDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("coach_swap_exercise_button")
                        ) {
                            Icon(
                                Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Almashtirish", maxLines = 1)
                        }

                        if (state.isStarted) {
                            OutlinedButton(
                                onClick = onTogglePause,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("coach_pause_resume_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (state.isPaused) "Davom" else "Pauza", maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = onNextExercise,
                            enabled = state.currentExerciseIndex < state.items.lastIndex,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("coach_next_exercise_button")
                        ) {
                            Text("Keyingi", maxLines = 1)
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSwapDialog && currentExercise != null) {
        val alternatives = remember(currentExercise.id) {
            ExerciseCatalog.findSafeAlternatives(currentExercise)
        }
        AlertDialog(
            onDismissRequest = { showSwapDialog = false },
            title = { Text("Mashqni almashtirish") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${currentExercise.nameUz} o‘rniga xavfsiz muqobil tanlang:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    alternatives.forEach { alt ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    onSwapExercise(alt.id)
                                    showSwapDialog = false
                                },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(alt.nameUz, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${alt.difficulty.labelUz} · " + if (alt.usesBand) "Rezina tasma" else "Jihozsiz",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showSwapDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Yopish")
                }
            }
        )
    }
}

@Composable
private fun RestTimerCard(
    remainingSeconds: Int,
    totalSeconds: Int,
    isRestPaused: Boolean,
    isExerciseTransition: Boolean,
    nextLabel: String,
    onDecrease15: () -> Unit,
    onIncrease15: () -> Unit,
    onToggleRestPause: () -> Unit,
    onSkipRest: () -> Unit
) {
    val semantic = LocalFitnessColors.current
    val accent = if (isRestPaused) semantic.warning else semantic.info

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.5.dp, accent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coach_rest_timer_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = accent
                )
                Text(
                    text = if (isExerciseTransition) "KEYINGI MASHQQACHA DAM OLISH" else "SETLAR ORASIDAGI DAM OLISH",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }

            ProgressRing(
                progress = remainingSeconds.toFloat() / totalSeconds.coerceAtLeast(1),
                centerTitle = WorkoutFormatters.formatTimerMmSs(remainingSeconds),
                centerSubtitle = if (isRestPaused) "Pauzada" else "qoldi",
                size = 204.dp,
                strokeWidth = 12.dp,
                activeColor = accent,
                centerTitleStyle = TimerDisplayTextStyle
            )

            if (nextLabel.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = nextLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // -15s / +15s / Pause-Resume row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDecrease15,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("coach_sub_rest_15")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("15 soniya", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onIncrease15,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("coach_add_rest_15")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("15 soniya", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleRestPause,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("coach_rest_pause_toggle")
                ) {
                    Icon(
                        imageVector = if (isRestPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRestPaused) "Davom ettirish" else "Pauza")
                }

                Button(
                    onClick = onSkipRest,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("coach_skip_rest")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Dam olishni yakunlash", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun WorkoutMetricsCard(
    exercise: Exercise,
    item: ProgramExerciseItem,
    currentSetIndex: Int
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = WorkoutFormatters.formatSetsAndReps(exercise, item.sets, item.reps),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LargeMetricBox(
                    label = "Setlar soni",
                    value = "${item.sets} ta",
                    modifier = Modifier.weight(1f)
                )
                LargeMetricBox(
                    label = if (WorkoutFormatters.isDurationBased(exercise)) "Har bir setda" else "Har set takrori",
                    value = WorkoutFormatters.formatPerSetTarget(exercise, item.reps),
                    modifier = Modifier.weight(1f),
                    compactValue = exercise.unit == com.example.domain.model.ExerciseUnit.REPS_PER_SIDE
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LargeMetricBox(
                    label = if (WorkoutFormatters.isDurationBased(exercise)) "Jami vaqt" else "Jami takrorlar",
                    value = WorkoutFormatters.formatTotalVolume(exercise, item.sets, item.reps),
                    modifier = Modifier.weight(1f),
                    compactValue = exercise.unit == com.example.domain.model.ExerciseUnit.REPS_PER_SIDE
                )
                LargeMetricBox(
                    label = "Joriy set",
                    value = "${currentSetIndex + 1}/${item.sets}",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RestSummaryPill(
                    title = "Setlar orasidagi dam",
                    value = "${item.restSeconds} soniya",
                    modifier = Modifier.weight(1f)
                )
                RestSummaryPill(
                    title = "Keyingi mashqqacha",
                    value = "${item.betweenExerciseRestSeconds} soniya",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LargeMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    compactValue: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = if (compactValue) MaterialTheme.typography.titleLarge else MetricNumberTextStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun RestSummaryPill(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SetManagementSection(
    exercise: Exercise,
    item: ProgramExerciseItem,
    exIdx: Int,
    currentSetIndex: Int,
    completedSets: Map<String, Boolean>,
    actualSetReps: Map<String, Int>,
    onMarkSetDone: (Int) -> Unit,
    onUndoSet: (Int) -> Unit,
    onSelectSet: (Int) -> Unit,
    onUpdateSetReps: (Int, Int) -> Unit
) {
    val semantic = LocalFitnessColors.current
    val unitStep = if (exercise.unit == com.example.domain.model.ExerciseUnit.SECONDS) 5 else 1

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Setlarni boshqarish",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        for (s in 0 until item.sets) {
            val key = CoachEngine.setKey(exIdx, s)
            val isDone = completedSets[key] == true
            val isCurrent = !isDone && s == currentSetIndex
            val actualReps = actualSetReps[key] ?: item.reps

            val borderColor = when {
                isDone -> semantic.completed
                isCurrent -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline
            }
            val bgColor = when {
                isDone -> semantic.completedContainer
                isCurrent -> MaterialTheme.colorScheme.surfaceContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = bgColor,
                border = BorderStroke(if (isCurrent || isDone) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!isDone) onSelectSet(s)
                    }
                    .testTag("coach_set_card_$s")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = when {
                                    isDone -> Icons.Rounded.CheckCircle
                                    isCurrent -> Icons.Rounded.PlayCircle
                                    else -> Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = when {
                                    isDone -> "Bajarildi"
                                    isCurrent -> "Joriy set"
                                    else -> "Kutilmoqda"
                                },
                                tint = when {
                                    isDone -> semantic.completed
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = "${s + 1}-set — ${WorkoutFormatters.formatPerSetTarget(exercise, actualReps)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        isDone -> "Bajarildi"
                                        isCurrent -> "Joriy set"
                                        else -> "Kutilmoqda"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        isDone -> semantic.onCompletedContainer
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        if (isDone) {
                            OutlinedButton(
                                onClick = { onUndoSet(s) },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("coach_undo_set_$s")
                            ) {
                                Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bekor qilish")
                            }
                        } else {
                            Button(
                                onClick = { onMarkSetDone(s) },
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("coach_complete_set_$s")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bajarildi")
                            }
                        }
                    }

                    // Actual completed reps / seconds editor row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (WorkoutFormatters.isDurationBased(exercise)) "Haqiqiy vaqt:" else "Haqiqiy takror:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { onUpdateSetReps(s, actualReps - unitStep) }
                                    .testTag("coach_reps_minus_$s")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Kamaytirish")
                                }
                            }
                            Text(
                                text = "$actualReps ${WorkoutFormatters.formatUnitShort(exercise)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { onUpdateSetReps(s, actualReps + unitStep) }
                                    .testTag("coach_reps_plus_$s")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Oshirish")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleTechniqueCard(
    exercise: Exercise,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("coach_technique_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Bajarish texnikasi",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Yopish" else "Ochish"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Boshlang‘ich holat: ${exercise.startPosition}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    exercise.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Nafas olish: ${exercise.breathing}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "To‘g‘ri: ${exercise.correctVsWrong.first}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalFitnessColors.current.completed
                    )
                    Text(
                        text = "Xato: ${exercise.correctVsWrong.second}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

private fun triggerHaptic(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(
                VibrationEffect.createOneShot(110L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createOneShot(110L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(110L)
            }
        }
    }
}
