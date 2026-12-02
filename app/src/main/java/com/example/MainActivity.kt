package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.FitnessRepository
import com.example.domain.model.BandResistance
import com.example.domain.model.CustomPlanItemModel
import com.example.domain.model.Exercise
import com.example.ui.screens.ExerciseDetailSheet
import com.example.ui.screens.ExercisesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyPlanScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.VirtualCoachScreen
import com.example.ui.theme.Fitness30MaxTheme
import com.example.ui.viewmodel.FitnessViewModel

private data class NavTab(
    val titleUz: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Fitness30MaxApp()
        }
    }
}

@Composable
fun Fitness30MaxApp(
    viewModel: FitnessViewModel = viewModel()
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val program30 by viewModel.program30.collectAsStateWithLifecycle()
    val daySetProgress by viewModel.daySetProgress.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val customPlans by viewModel.customPlans.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val skillProgress by viewModel.skillProgress.collectAsStateWithLifecycle()
    val progressPhotos by viewModel.progressPhotos.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val coachState by viewModel.coachState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var detailExercise by remember { mutableStateOf<Exercise?>(null) }
    var pendingAddToPlanExercise by remember { mutableStateOf<Exercise?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val tabs = remember {
        listOf(
            NavTab("Bosh sahifa", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            NavTab("Mashqlar", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_exercises"),
            NavTab("Mening rejam", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_plan"),
            NavTab("Natijalar", Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_results"),
            NavTab("Profil", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
        )
    }

    Fitness30MaxTheme(darkTheme = profile.darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && !coachState.isActive && detailExercise == null) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            tabs.forEachIndexed { idx, tab ->
                                val selected = selectedTab == idx
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTab = idx },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.titleUz
                                        )
                                    },
                                    label = { Text(tab.titleUz, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && !coachState.isActive && detailExercise == null) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            tabs.forEachIndexed { idx, tab ->
                                val selected = selectedTab == idx
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectedTab = idx },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.titleUz
                                        )
                                    },
                                    label = { Text(tab.titleUz, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 760.dp)
                                .fillMaxWidth(),
                            label = "tabTransition"
                        ) { tabIdx ->
                            when (tabIdx) {
                                0 -> HomeScreen(
                                    profile = profile,
                                    program30 = program30,
                                    daySetProgress = daySetProgress,
                                    sessions = sessions,
                                    activeSession = activeSession,
                                    isDayCompleted = { dayIdx ->
                                        viewModel.isDayCompleted(dayIdx, daySetProgress, program30)
                                    },
                                    onStartDayWithReadiness = { dayIdx, readiness ->
                                        viewModel.startCoachForDay(dayIdx, readiness)
                                    },
                                    onStartQuickWorkout = { mins ->
                                        viewModel.startQuickWorkout(mins)
                                    },
                                    onResumeLastSession = {
                                        viewModel.resumeLastSession()
                                    },
                                    onDiscardResume = {
                                        viewModel.discardSavedResume()
                                    },
                                    onOpenPlanTab = { selectedTab = 2 }
                                )
                                1 -> ExercisesScreen(
                                    favoriteIds = favoriteIds,
                                    skillProgress = skillProgress,
                                    sessions = sessions,
                                    onOpenExerciseDetail = { detailExercise = it },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onUpdateSkillStage = viewModel::updateSkillStage,
                                    onCreateMusclePlan = { muscle, exs ->
                                        viewModel.createMusclePlan(muscle, exs)
                                        selectedTab = 2
                                    }
                                )
                                2 -> MyPlanScreen(
                                    currentDayIndex = profile.currentDayIndex,
                                    program30 = program30,
                                    daySetProgress = daySetProgress,
                                    customPlans = customPlans,
                                    favoriteIds = favoriteIds,
                                    isDayCompleted = { dayIdx ->
                                        viewModel.isDayCompleted(dayIdx, daySetProgress, program30)
                                    },
                                    onSelectDay = viewModel::selectDay,
                                    onToggleDaySet = viewModel::toggleDaySet,
                                    onStartDayWithReadiness = { dayIdx, readiness ->
                                        viewModel.startCoachForDay(dayIdx, readiness)
                                    },
                                    onSaveCustomPlan = viewModel::saveCustomPlan,
                                    onDeleteCustomPlan = viewModel::deleteCustomPlan,
                                    onDuplicateCustomPlan = viewModel::duplicateCustomPlan,
                                    onStartCustomPlan = viewModel::startCustomPlan,
                                    onOpenExerciseDetail = { detailExercise = it },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                                3 -> ResultsScreen(
                                    measurements = measurements,
                                    sessions = sessions,
                                    progressPhotos = progressPhotos,
                                    onSaveMeasurement = viewModel::saveMeasurement,
                                    onAddProgressPhoto = viewModel::addProgressPhoto,
                                    onDeleteProgressPhoto = viewModel::deleteProgressPhoto
                                )
                                else -> ProfileScreen(
                                    profile = profile,
                                    onSaveProfile = viewModel::updateProfile,
                                    onToggleTheme = viewModel::toggleTheme,
                                    onExportJson = viewModel::exportJson,
                                    onImportJson = viewModel::importJson,
                                    onNotify = viewModel::showStatus
                                )
                            }
                        }
                    }
                }
            }

            // Detail Sheet Overlay
            val currentDetail = detailExercise
            if (currentDetail != null) {
                ExerciseDetailSheet(
                    exercise = currentDetail,
                    isFavorite = currentDetail.id in favoriteIds,
                    onToggleFavorite = { viewModel.toggleFavorite(currentDetail.id) },
                    onAddToPlan = { pendingAddToPlanExercise = it },
                    onOpenExercise = { detailExercise = it },
                    onClose = { detailExercise = null }
                )
            }

            // Full-Screen Virtual Coach Overlay
            if (coachState.isActive) {
                VirtualCoachScreen(
                    state = coachState,
                    profile = profile,
                    onStart = viewModel::coachStart,
                    onTogglePause = viewModel::coachTogglePause,
                    onMarkSetDone = viewModel::coachMarkSetDone,
                    onUndoSet = viewModel::coachUndoSet,
                    onSelectSet = viewModel::coachSelectSet,
                    onUpdateSetReps = viewModel::coachUpdateSetReps,
                    onSkipRest = viewModel::coachSkipRest,
                    onToggleRestPause = viewModel::coachToggleRestPause,
                    onAddRestSeconds = viewModel::coachAddRestSeconds,
                    onSyncClock = viewModel::coachSyncClock,
                    onNextExercise = viewModel::coachNextExercise,
                    onPrevExercise = viewModel::coachPrevExercise,
                    onSwapExercise = viewModel::coachSwapExercise,
                    onFinishWorkout = viewModel::coachFinishWorkout,
                    onExitKeepResume = viewModel::coachExitKeepResume
                )
            }

            // Add-to-plan picker dialog
            val exerciseToAdd = pendingAddToPlanExercise
            if (exerciseToAdd != null) {
                AlertDialog(
                    onDismissRequest = { pendingAddToPlanExercise = null },
                    title = { Text("Rejaga qo‘shish") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "«${exerciseToAdd.nameUz}» mashqini qaysi rejaga qo‘shmoqchisiz?",
                                style = MaterialTheme.typography.bodySmall
                            )
                            customPlans.forEach { plan ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val existingItems = FitnessRepository.decodeCustomItems(plan.itemsJson)
                                            val updated = existingItems + CustomPlanItemModel(
                                                exerciseId = exerciseToAdd.id,
                                                sets = exerciseToAdd.defaultSets,
                                                reps = exerciseToAdd.defaultReps,
                                                restSeconds = exerciseToAdd.defaultRestSeconds,
                                                bandResistance = if (exerciseToAdd.usesBand) BandResistance.MEDIUM else BandResistance.NONE
                                            )
                                            val days = plan.assignedDaysCsv.split(",").mapNotNull { it.toIntOrNull() }
                                            viewModel.saveCustomPlan(plan.id, plan.name, days, updated)
                                            pendingAddToPlanExercise = null
                                        },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "+ ${plan.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    viewModel.saveCustomPlan(
                                        id = 0L,
                                        name = "${exerciseToAdd.nameUz} rejasi",
                                        assignedDays = emptyList(),
                                        items = listOf(
                                            CustomPlanItemModel(
                                                exerciseId = exerciseToAdd.id,
                                                sets = exerciseToAdd.defaultSets,
                                                reps = exerciseToAdd.defaultReps,
                                                restSeconds = exerciseToAdd.defaultRestSeconds,
                                                bandResistance = if (exerciseToAdd.usesBand) BandResistance.MEDIUM else BandResistance.NONE
                                            )
                                        )
                                    )
                                    pendingAddToPlanExercise = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Yangi reja sifatida yaratish")
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { pendingAddToPlanExercise = null }) {
                            Text("Bekor qilish")
                        }
                    }
                )
            }
        }
    }
}
