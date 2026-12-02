package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.catalog.ExerciseCatalog
import com.example.data.catalog.MediaCatalog
import com.example.data.local.CustomPlanEntity
import com.example.data.local.DaySetProgressEntity
import com.example.data.local.FitnessRepository
import com.example.domain.model.BandResistance
import com.example.domain.model.CustomPlanItemModel
import com.example.domain.model.DayWorkout
import com.example.domain.model.Exercise
import com.example.domain.model.ExerciseUnit
import com.example.domain.model.ProgramExerciseItem
import com.example.domain.model.ReadinessCheck
import com.example.domain.model.WorkoutFormatters
import com.example.domain.model.WorkoutPhase
import com.example.ui.components.AnatomicalBodyFigure
import com.example.ui.components.ExerciseMediaPlayerCard
import com.example.ui.theme.LocalFitnessColors
import com.example.ui.theme.PitchBlack

@Composable
fun MyPlanScreen(
    currentDayIndex: Int,
    program30: List<DayWorkout>,
    daySetProgress: List<DaySetProgressEntity>,
    customPlans: List<CustomPlanEntity>,
    favoriteIds: Set<String>,
    isDayCompleted: (Int) -> Boolean,
    onSelectDay: (Int) -> Unit,
    onToggleDaySet: (Int, Int, Int, Boolean) -> Unit,
    onStartDayWithReadiness: (Int, ReadinessCheck) -> Unit,
    onSaveCustomPlan: (Long, String, List<Int>, List<CustomPlanItemModel>) -> Unit,
    onDeleteCustomPlan: (Long) -> Unit,
    onDuplicateCustomPlan: (CustomPlanEntity) -> Unit,
    onStartCustomPlan: (CustomPlanEntity) -> Unit,
    onOpenExerciseDetail: (Exercise) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }
    var editingPlan by remember { mutableStateOf<CustomPlanEntity?>(null) }
    var showPlanEditor by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = subTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("plan_tab_30days"),
                text = { Text("30 kun", maxLines = 1) }
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("plan_tab_custom"),
                text = { Text("Shaxsiy rejalar", maxLines = 1) }
            )
            Tab(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("plan_tab_favorites"),
                text = { Text("Sevimlilar (${favoriteIds.size})", maxLines = 1) }
            )
        }

        when (subTab) {
            0 -> ThirtyDayProgramView(
                currentDayIndex = currentDayIndex,
                program30 = program30,
                daySetProgress = daySetProgress,
                isDayCompleted = isDayCompleted,
                onSelectDay = onSelectDay,
                onToggleDaySet = onToggleDaySet,
                onStartDayWithReadiness = onStartDayWithReadiness,
                onOpenExerciseDetail = onOpenExerciseDetail
            )
            1 -> CustomPlansView(
                customPlans = customPlans,
                onCreateNew = {
                    editingPlan = null
                    showPlanEditor = true
                },
                onEdit = {
                    editingPlan = it
                    showPlanEditor = true
                },
                onDelete = onDeleteCustomPlan,
                onDuplicate = onDuplicateCustomPlan,
                onStart = onStartCustomPlan
            )
            2 -> FavoritesView(
                favoriteIds = favoriteIds,
                onOpenExerciseDetail = onOpenExerciseDetail,
                onToggleFavorite = onToggleFavorite
            )
        }
    }

    if (showPlanEditor) {
        CustomPlanEditorDialog(
            existing = editingPlan,
            onDismiss = { showPlanEditor = false },
            onSave = { id, name, days, items ->
                onSaveCustomPlan(id, name, days, items)
                showPlanEditor = false
            }
        )
    }
}

@Composable
private fun ThirtyDayProgramView(
    currentDayIndex: Int,
    program30: List<DayWorkout>,
    daySetProgress: List<DaySetProgressEntity>,
    isDayCompleted: (Int) -> Boolean,
    onSelectDay: (Int) -> Unit,
    onToggleDaySet: (Int, Int, Int, Boolean) -> Unit,
    onStartDayWithReadiness: (Int, ReadinessCheck) -> Unit,
    onOpenExerciseDetail: (Exercise) -> Unit
) {
    val semantic = LocalFitnessColors.current
    val selectedDay = program30.getOrNull(currentDayIndex.coerceIn(0, (program30.size - 1).coerceAtLeast(0)))
    var expandedPreviewIndex by remember(currentDayIndex) { mutableStateOf<Int?>(null) }
    var showReadiness by remember { mutableStateOf(false) }

    val progressMap = remember(currentDayIndex, daySetProgress) {
        daySetProgress.filter { it.dayIndex == currentDayIndex }
            .associate { "${it.exerciseIndex}-${it.setIndex}" to it.completed }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 30-day horizontal calendar strip
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(program30, key = { it.dayIndex }) { day ->
                    val selected = day.dayIndex == currentDayIndex
                    val done = isDayCompleted(day.dayIndex)
                    Surface(
                        modifier = Modifier
                            .width(72.dp)
                            .height(78.dp)
                            .clickable { onSelectDay(day.dayIndex) }
                            .testTag("day_chip_${day.dayIndex + 1}"),
                        shape = MaterialTheme.shapes.medium,
                        color = when {
                            selected -> MaterialTheme.colorScheme.primary
                            done -> semantic.completedContainer
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            1.5.dp,
                            when {
                                selected -> MaterialTheme.colorScheme.primary
                                done -> semantic.completed
                                else -> MaterialTheme.colorScheme.outline
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${day.dayIndex + 1}-kun",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    done -> semantic.onCompletedContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = day.weekdayTitleUz.take(2),
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    done -> semantic.onCompletedContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (done) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Bajarildi",
                                    modifier = Modifier.size(16.dp),
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else semantic.completed
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedDay != null) {
            val totalDaySets = selectedDay.items.sumOf { it.sets }
            val completedDaySets = selectedDay.items.indices.sumOf { exIdx ->
                (0 until selectedDay.items[exIdx].sets).count { s -> progressMap["$exIdx-$s"] == true }
            }
            val dayDone = isDayCompleted(selectedDay.dayIndex)

            // Daily summary & workload header
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (dayDone) semantic.completed else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedDay.dayIndex + 1}-kun · ${selectedDay.weekdayTitleUz}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = when {
                                    dayDone -> semantic.completedContainer
                                    selectedDay.isRestDay -> semantic.infoContainer
                                    selectedDay.isRecoveryDay -> semantic.warningContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            dayDone -> Icons.Rounded.CheckCircle
                                            selectedDay.isRestDay -> Icons.Rounded.Hotel
                                            selectedDay.isRecoveryDay -> Icons.Rounded.DirectionsWalk
                                            else -> Icons.Rounded.Schedule
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = when {
                                            dayDone -> semantic.completed
                                            selectedDay.isRestDay -> semantic.info
                                            selectedDay.isRecoveryDay -> semantic.warning
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = when {
                                            dayDone -> "Bajarildi"
                                            selectedDay.isRestDay -> "Dam olish kuni"
                                            selectedDay.isRecoveryDay -> "Tiklanish"
                                            else -> "~${selectedDay.estimatedMinutes} daqiqa"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            dayDone -> semantic.onCompletedContainer
                                            selectedDay.isRestDay -> MaterialTheme.colorScheme.onSurface
                                            selectedDay.isRecoveryDay -> semantic.onWarningContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }

                        Text(
                            text = selectedDay.focusTitleUz,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = "Yuklama: ${selectedDay.items.size} ta mashq · $completedDaySets/$totalDaySets set bajarilgan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { showReadiness = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("plan_start_day_coach_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (selectedDay.isRestDay) "Yengil cho‘zilishni boshlash"
                                else "Mashg‘ulotni boshlash",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Numbered daily exercise list grouped cleanly with Phase Headers
            itemsIndexed(selectedDay.items) { exIdx, item ->
                val ex = ExerciseCatalog.getById(item.exerciseId)
                if (ex != null) {
                    val prevPhase = selectedDay.items.getOrNull(exIdx - 1)?.phase
                    val showPhaseHeader = prevPhase != item.phase

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showPhaseHeader) {
                            PhaseSectionHeader(phase = item.phase)
                        }
                        DailyExerciseListCard(
                            orderNumber = exIdx + 1,
                            exercise = ex,
                            item = item,
                            progressMap = progressMap,
                            exIdx = exIdx,
                            isPreviewExpanded = expandedPreviewIndex == exIdx,
                            onTogglePreview = {
                                expandedPreviewIndex = if (expandedPreviewIndex == exIdx) null else exIdx
                            },
                            onOpenDetail = { onOpenExerciseDetail(ex) },
                            onToggleSet = { setIdx, done ->
                                onToggleDaySet(currentDayIndex, exIdx, setIdx, done)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showReadiness && selectedDay != null) {
        ReadinessDialog(
            dayLabel = "${selectedDay.dayIndex + 1}-kun · ${selectedDay.focusTitleUz}",
            defaultMinutes = selectedDay.estimatedMinutes,
            onDismiss = { showReadiness = false },
            onConfirm = { readiness ->
                showReadiness = false
                onStartDayWithReadiness(selectedDay.dayIndex, readiness)
            }
        )
    }
}

@Composable
private fun PhaseSectionHeader(phase: WorkoutPhase) {
    val label = when (phase) {
        WorkoutPhase.WARMUP -> "Qizish"
        WorkoutPhase.MAIN -> "Asosiy mashqlar"
        WorkoutPhase.COOLDOWN -> "Yakuniy cho‘zilish"
    }
    Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun DailyExerciseListCard(
    orderNumber: Int,
    exercise: Exercise,
    item: ProgramExerciseItem,
    progressMap: Map<String, Boolean>,
    exIdx: Int,
    isPreviewExpanded: Boolean,
    onTogglePreview: () -> Unit,
    onOpenDetail: () -> Unit,
    onToggleSet: (Int, Boolean) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalFitnessColors.current
    val media = remember(exercise.id) { MediaCatalog.getForExercise(context, exercise.id) }
    val doneSets = (0 until item.sets).count { s -> progressMap["$exIdx-$s"] == true }
    val allDone = doneSets >= item.sets

    val primaryIds = remember(media, exercise.primaryMuscles) {
        (media?.primaryMuscleIds ?: exercise.primaryMuscles
            .flatMap { MediaCatalog.wgerIdsForMuscleGroup(it) }
            .distinct())
            .filter { it in MediaCatalog.frontMuscleIds }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (allDone) semantic.completed else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Order number + Real thumbnail photo / anatomical SVG
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PitchBlack)
                        .clickable(onClick = onOpenDetail),
                    contentAlignment = Alignment.Center
                ) {
                    val thumbAsset = media?.startImageAsset
                    if (!thumbAsset.isNullOrBlank()) {
                        AsyncImage(
                            model = remember(thumbAsset) {
                                ImageRequest.Builder(context)
                                    .data("file:///android_asset/$thumbAsset")
                                    .build()
                            },
                            contentDescription = exercise.nameUz,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AnatomicalBodyFigure(
                            isFront = true,
                            primaryIds = primaryIds,
                            secondaryIds = emptyList(),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = PitchBlack.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "$orderNumber.",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenDetail),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = exercise.nameUz,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = WorkoutFormatters.formatSetsAndReps(exercise, item.sets, item.reps),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Dam: ${item.restSeconds} s · Keyingi mashq: ${item.betweenExerciseRestSeconds} s" +
                            if (item.bandResistance != BandResistance.NONE) " · ${item.bandResistance.labelUz}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onTogglePreview,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("plan_preview_toggle_$exIdx")
                ) {
                    Icon(
                        imageVector = if (isPreviewExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Ko‘rinishni ochish"
                    )
                }
            }

            // Completion status badge (Icon + Text + Color)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = when {
                        allDone -> semantic.completedContainer
                        doneSets > 0 -> semantic.warningContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                allDone -> Icons.Rounded.CheckCircle
                                doneSets > 0 -> Icons.Rounded.Schedule
                                else -> Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = when {
                                allDone -> semantic.completed
                                doneSets > 0 -> semantic.warning
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = when {
                                allDone -> "Bajarildi ($doneSets/${item.sets})"
                                doneSets > 0 -> "Jarayonda ($doneSets/${item.sets})"
                                else -> "Kutilmoqda (0/${item.sets})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                allDone -> semantic.onCompletedContainer
                                doneSets > 0 -> semantic.onWarningContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            if (isPreviewExpanded) {
                ExerciseMediaPlayerCard(
                    exercise = exercise,
                    compact = true
                )
            }

            // Per-set check buttons (>= 48dp touch height)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (s in 0 until item.sets) {
                    val done = progressMap["$exIdx-$s"] == true
                    FilterChip(
                        selected = done,
                        onClick = { onToggleSet(s, done) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (done) semantic.completed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        label = {
                            Text(
                                text = "${s + 1}-set",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("day_set_check_${exIdx}_$s")
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomPlansView(
    customPlans: List<CustomPlanEntity>,
    onCreateNew: () -> Unit,
    onEdit: (CustomPlanEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDuplicate: (CustomPlanEntity) -> Unit,
    onStart: (CustomPlanEntity) -> Unit
) {
    val weekdays = listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onCreateNew,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_custom_plan_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Yangi shaxsiy reja tuzish", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (customPlans.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "Hali shaxsiy reja yaratilmagan. Yuqoridagi tugma orqali o‘zingizga mos mashqlar to‘plamini tuzing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(customPlans, key = { it.id }) { plan ->
                val items = remember(plan.itemsJson) { FitnessRepository.decodeCustomItems(plan.itemsJson) }
                val dayLabels = remember(plan.assignedDaysCsv) {
                    plan.assignedDaysCsv.split(",")
                        .mapNotNull { it.toIntOrNull()?.let { idx -> weekdays.getOrNull(idx) } }
                        .joinToString(", ")
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = plan.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${items.size} ta mashq · ${items.sumOf { it.sets }} set" +
                                        if (dayLabels.isNotBlank()) " · Kunlar: $dayLabels" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onEdit(plan) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Tahrirlash")
                                }
                                IconButton(
                                    onClick = { onDuplicate(plan) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Nusxalash")
                                }
                                IconButton(
                                    onClick = { onDelete(plan.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "O‘chirish",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { onStart(plan) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("start_custom_plan_${plan.id}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Rejani boshlash", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesView(
    favoriteIds: Set<String>,
    onOpenExerciseDetail: (Exercise) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val favExercises = remember(favoriteIds) {
        ExerciseCatalog.allExercises.filter { it.id in favoriteIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (favExercises.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "Sevimli mashqlar ro‘yxati bo‘sh. Mashqlar bo‘limidan kerakli mashqlarni sevimlilarga qo‘shing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(favExercises, key = { it.id }) { ex ->
                ExerciseSummaryCard(
                    exercise = ex,
                    isFavorite = true,
                    onClick = { onOpenExerciseDetail(ex) },
                    onToggleFavorite = { onToggleFavorite(ex.id) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomPlanEditorDialog(
    existing: CustomPlanEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, String, List<Int>, List<CustomPlanItemModel>) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "Kechki shaxsiy reja") }
    val selectedDays = remember {
        mutableStateListOf<Int>().apply {
            existing?.assignedDaysCsv?.split(",")
                ?.mapNotNull { it.toIntOrNull() }
                ?.let { addAll(it) }
        }
    }
    val planItems = remember {
        mutableStateListOf<CustomPlanItemModel>().apply {
            if (existing != null) {
                addAll(FitnessRepository.decodeCustomItems(existing.itemsJson))
            } else {
                add(CustomPlanItemModel("pushup_standard", 3, 15, 75, BandResistance.NONE, 90))
                add(CustomPlanItemModel("band_bent_over_row", 3, 12, 75, BandResistance.MEDIUM, 90))
                add(CustomPlanItemModel("plank", 3, 40, 60, BandResistance.NONE, 60))
            }
        }
    }
    var showPicker by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    val weekdays = listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existing == null) "Yangi reja konstruktori" else "Rejani tahrirlash",
                    style = MaterialTheme.typography.headlineSmall
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Reja nomi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_plan_name_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Hafta kunlariga biriktirish", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weekdays.forEachIndexed { idx, label ->
                            val active = idx in selectedDays
                            FilterChip(
                                selected = active,
                                onClick = {
                                    if (active) selectedDays.remove(idx) else selectedDays.add(idx)
                                },
                                label = { Text(label) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }

                planItems.forEachIndexed { idx, item ->
                    val ex = ExerciseCatalog.getById(item.exerciseId)
                    val repStep = if (ex?.unit == ExerciseUnit.SECONDS) 5 else 1
                    val repsLabel = when (ex?.unit) {
                        ExerciseUnit.SECONDS -> "Davomiyligi (soniya)"
                        ExerciseUnit.MINUTES -> "Davomiyligi (daqiqa)"
                        ExerciseUnit.REPS_PER_SIDE -> "Takror (har tomon)"
                        else -> "Takrorlar soni"
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                Text(
                                    text = "${idx + 1}. ${ex?.nameUz ?: item.exerciseId}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val moved = planItems.removeAt(idx)
                                            planItems.add(idx - 1, moved)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Yuqoriga")
                                    }
                                    IconButton(
                                        enabled = idx < planItems.lastIndex,
                                        onClick = {
                                            val moved = planItems.removeAt(idx)
                                            planItems.add(idx + 1, moved)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Pastga")
                                    }
                                    IconButton(
                                        onClick = { planItems.removeAt(idx) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Olib tashlash",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            // Row 1: Sets & Reps/Duration
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StepperChip(
                                    title = "Setlar soni",
                                    valueText = "${item.sets} ta",
                                    onMinus = {
                                        planItems[idx] = item.copy(sets = (item.sets - 1).coerceAtLeast(1))
                                    },
                                    onPlus = {
                                        planItems[idx] = item.copy(sets = (item.sets + 1).coerceAtMost(10))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                StepperChip(
                                    title = repsLabel,
                                    valueText = if (ex != null) {
                                        "${item.reps} ${WorkoutFormatters.formatUnitShort(ex)}"
                                    } else "${item.reps}",
                                    onMinus = {
                                        planItems[idx] = item.copy(reps = (item.reps - repStep).coerceAtLeast(1))
                                    },
                                    onPlus = {
                                        planItems[idx] = item.copy(reps = (item.reps + repStep).coerceAtMost(180))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Row 2: Set rest & Between-exercise rest
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StepperChip(
                                    title = "Setlar orasida dam",
                                    valueText = "${item.restSeconds} s",
                                    onMinus = {
                                        planItems[idx] = item.copy(restSeconds = (item.restSeconds - 15).coerceAtLeast(15))
                                    },
                                    onPlus = {
                                        planItems[idx] = item.copy(restSeconds = (item.restSeconds + 15).coerceAtMost(240))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                StepperChip(
                                    title = "Mashqlar orasida dam",
                                    valueText = "${item.betweenExerciseRestSeconds} s",
                                    onMinus = {
                                        planItems[idx] = item.copy(
                                            betweenExerciseRestSeconds = (item.betweenExerciseRestSeconds - 15).coerceAtLeast(15)
                                        )
                                    },
                                    onPlus = {
                                        planItems[idx] = item.copy(
                                            betweenExerciseRestSeconds = (item.betweenExerciseRestSeconds + 15).coerceAtMost(300)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Row 3: Band Resistance selector
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Rezina tasma qarshiligi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BandResistance.entries.forEach { res ->
                                        FilterChip(
                                            selected = item.bandResistance == res,
                                            onClick = {
                                                planItems[idx] = item.copy(bandResistance = res)
                                            },
                                            label = { Text(res.labelUz, maxLines = 1) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showPicker = !showPicker },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("custom_plan_add_exercise_toggle")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Kutubxonadan mashq qo‘shish")
                }

                if (showPicker) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Mashq qidirish...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val choices = remember(search) {
                        ExerciseCatalog.allExercises.filter {
                            search.isBlank() || it.nameUz.contains(search, ignoreCase = true)
                        }.take(12)
                    }
                    choices.forEach { ex ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    planItems.add(
                                        CustomPlanItemModel(
                                            exerciseId = ex.id,
                                            sets = ex.defaultSets,
                                            reps = ex.defaultReps,
                                            restSeconds = ex.defaultRestSeconds,
                                            bandResistance = if (ex.usesBand) BandResistance.MEDIUM else BandResistance.NONE,
                                            betweenExerciseRestSeconds = 90
                                        )
                                    )
                                    showPicker = false
                                },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = "+ ${ex.nameUz} (${ex.category.titleUz})",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Bekor qilish")
                    }
                    Button(
                        onClick = {
                            onSave(existing?.id ?: 0L, name.trim(), selectedDays.toList(), planItems.toList())
                        },
                        enabled = planItems.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("custom_plan_save_button")
                    ) {
                        Text("Saqlash")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperChip(
    title: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onMinus)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Kamaytirish", modifier = Modifier.size(20.dp))
                    }
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onPlus)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Oshirish", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
