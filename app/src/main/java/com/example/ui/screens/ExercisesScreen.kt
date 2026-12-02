package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.ExerciseCatalog
import com.example.data.catalog.ProgramCatalog
import com.example.data.local.SkillStageProgressEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.domain.model.BandResistance
import com.example.domain.model.Exercise
import com.example.domain.model.MuscleGroup
import com.example.ui.components.InteractiveMuscleMap

private enum class EquipmentFilter(val labelUz: String) {
    ALL("Barchasi"),
    BODYWEIGHT("Jihozsiz"),
    BAND("Rezina tasma")
}

@Composable
fun ExercisesScreen(
    favoriteIds: Set<String>,
    skillProgress: List<SkillStageProgressEntity>,
    sessions: List<WorkoutSessionEntity>,
    onOpenExerciseDetail: (Exercise) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onUpdateSkillStage: (String, Int, Boolean, Boolean) -> Unit,
    onCreateMusclePlan: (MuscleGroup, List<Exercise>) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val subTabs = listOf(
        "Kutubxona (${ExerciseCatalog.allExercises.size})",
        "Otjimaniya (${ExerciseCatalog.getPushUps().size})",
        "Sport mahorati",
        "Rezina tasma",
        "Mushak xaritasi"
    )

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedSubTab,
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            subTabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    modifier = Modifier.testTag("exercises_subtab_$idx"),
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        when (selectedSubTab) {
            0 -> EncyclopediaList(
                exercises = ExerciseCatalog.allExercises,
                favoriteIds = favoriteIds,
                onOpenDetail = onOpenExerciseDetail,
                onToggleFavorite = onToggleFavorite
            )
            1 -> PushUpHubList(
                favoriteIds = favoriteIds,
                onOpenDetail = onOpenExerciseDetail,
                onToggleFavorite = onToggleFavorite
            )
            2 -> SkillMasteryAcademy(
                skillProgress = skillProgress,
                onUpdateSkillStage = onUpdateSkillStage,
                onOpenExerciseDetail = onOpenExerciseDetail
            )
            3 -> BandHubList(
                favoriteIds = favoriteIds,
                onOpenDetail = onOpenExerciseDetail,
                onToggleFavorite = onToggleFavorite
            )
            4 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp)
            ) {
                item {
                    InteractiveMuscleMap(
                        sessions = sessions,
                        onExerciseClick = onOpenExerciseDetail,
                        onCreateMusclePlan = onCreateMusclePlan
                    )
                }
            }
        }
    }
}

@Composable
private fun EncyclopediaList(
    exercises: List<Exercise>,
    favoriteIds: Set<String>,
    onOpenDetail: (Exercise) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MuscleGroup?>(null) }
    var equipmentFilter by remember { mutableStateOf(EquipmentFilter.ALL) }

    val filtered = remember(exercises, query, selectedCategory, equipmentFilter) {
        exercises.filter { ex ->
            val matchQuery = query.isBlank() ||
                ex.nameUz.contains(query, ignoreCase = true) ||
                ex.nameEn.contains(query, ignoreCase = true) ||
                ex.category.titleUz.contains(query, ignoreCase = true)
            val matchCat = selectedCategory == null || ex.category == selectedCategory
            val matchEq = when (equipmentFilter) {
                EquipmentFilter.ALL -> true
                EquipmentFilter.BODYWEIGHT -> !ex.usesBand
                EquipmentFilter.BAND -> ex.usesBand
            }
            matchQuery && matchCat && matchEq
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Mashq qidirish (masalan: otjimaniya, press...)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exercises_search_input")
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EquipmentFilter.entries.forEach { eq ->
                    FilterChip(
                        selected = equipmentFilter == eq,
                        onClick = { equipmentFilter = eq },
                        label = { Text(eq.labelUz) },
                        modifier = Modifier.testTag("equipment_filter_${eq.name}")
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("Barcha guruhlar") },
                    modifier = Modifier.testTag("cat_filter_all")
                )
                MuscleGroup.entries.forEach { group ->
                    FilterChip(
                        selected = selectedCategory == group,
                        onClick = {
                            selectedCategory = if (selectedCategory == group) null else group
                        },
                        label = { Text(group.titleUz) },
                        modifier = Modifier.testTag("cat_filter_${group.name}")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = "Topildi: ${filtered.size} ta mashq",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(filtered, key = { it.id }) { ex ->
                ExerciseSummaryCard(
                    exercise = ex,
                    isFavorite = ex.id in favoriteIds,
                    onClick = { onOpenDetail(ex) },
                    onToggleFavorite = { onToggleFavorite(ex.id) }
                )
            }
        }
    }
}

@Composable
private fun PushUpHubList(
    favoriteIds: Set<String>,
    onOpenDetail: (Exercise) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val pushUps = remember { ExerciseCatalog.getPushUps() }
    var filterAdvanced by remember { mutableStateOf<Boolean?>(null) }

    val shown = remember(pushUps, filterAdvanced) {
        when (filterAdvanced) {
            null -> pushUps
            false -> pushUps.filter { !it.isAdvanced }
            true -> pushUps.filter { it.isAdvanced }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Otjimaniyalar akademiyasi (${pushUps.size} xil)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Murakkab turlar (bir qo‘l, qarsakli, pseudo planche) boshlang‘ich 30 kunlik dasturga avtomatik qo‘shilmaydi — ularni texnika tayyor bo‘lgach o‘zingiz mashq qilasiz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filterAdvanced == null,
                            onClick = { filterAdvanced = null },
                            label = { Text("Barchasi (${pushUps.size})") }
                        )
                        FilterChip(
                            selected = filterAdvanced == false,
                            onClick = { filterAdvanced = false },
                            label = { Text("Baza va o‘rta") }
                        )
                        FilterChip(
                            selected = filterAdvanced == true,
                            onClick = { filterAdvanced = true },
                            label = { Text("Murakkab") }
                        )
                    }
                }
            }
        }
        items(shown, key = { it.id }) { ex ->
            ExerciseSummaryCard(
                exercise = ex,
                isFavorite = ex.id in favoriteIds,
                onClick = { onOpenDetail(ex) },
                onToggleFavorite = { onToggleFavorite(ex.id) }
            )
        }
    }
}

@Composable
private fun SkillMasteryAcademy(
    skillProgress: List<SkillStageProgressEntity>,
    onUpdateSkillStage: (String, Int, Boolean, Boolean) -> Unit,
    onOpenExerciseDetail: (Exercise) -> Unit
) {
    val progressMap = remember(skillProgress) {
        skillProgress.associateBy { "${it.skillId}-${it.stageIndex}" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(ProgramCatalog.skillMasteryPaths, key = { it.id }) { path ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = path.titleUz,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = path.subtitleUz,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = path.safetyRuleUz,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    path.stages.forEachIndexed { idx, stage ->
                        val prevCompleted = idx == 0 || (progressMap["${path.id}-${idx - 1}"]?.completed == true)
                        val record = progressMap["${path.id}-$idx"]
                        val painFree = record?.painFreeChecked == true
                        val techOk = record?.techChecked == true
                        val stageDone = record?.completed == true
                        val stageExercise = ExerciseCatalog.getById(stage.exerciseId)

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (stageDone) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (stageDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${stage.stageNumber}-bosqich: ${stage.titleUz}",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (!prevCompleted) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = "Oldingi bosqichni tugating",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Maqsad: ${stage.targetSets}×${stage.targetReps} · ${stage.criteriaUz}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Maslahat: ${stage.tipUz}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                if (stageExercise != null) {
                                    Text(
                                        text = "Mashq texnikasi va animatsiyasini ko‘rish →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .clickable { onOpenExerciseDetail(stageExercise) }
                                            .padding(vertical = 4.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = painFree,
                                            enabled = prevCompleted,
                                            onCheckedChange = { checked ->
                                                onUpdateSkillStage(path.id, idx, checked, techOk)
                                            }
                                        )
                                        Text("Og‘riqsiz", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = techOk,
                                            enabled = prevCompleted,
                                            onCheckedChange = { checked ->
                                                onUpdateSkillStage(path.id, idx, painFree, checked)
                                            }
                                        )
                                        Text("Toza texnika", style = MaterialTheme.typography.bodySmall)
                                    }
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
private fun BandHubList(
    favoriteIds: Set<String>,
    onOpenDetail: (Exercise) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val bandExercises = remember { ExerciseCatalog.getBandExercises() }
    var selectedResistance by remember { mutableStateOf(BandResistance.MEDIUM) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Rezina tasma xavfsizligi va darajasi",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            BandResistance.LIGHT,
                            BandResistance.MEDIUM,
                            BandResistance.HEAVY
                        ).forEach { level ->
                            FilterChip(
                                selected = selectedResistance == level,
                                onClick = { selectedResistance = level },
                                label = { Text(level.labelUz) }
                            )
                        }
                    }
                    Text(
                        text = "${selectedResistance.labelUz}: ${selectedResistance.multiplierText}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ProgramCatalog.bandSafetyRules.forEach { rule ->
                        Text(
                            text = "• $rule",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(bandExercises, key = { it.id }) { ex ->
            ExerciseSummaryCard(
                exercise = ex,
                isFavorite = ex.id in favoriteIds,
                onClick = { onOpenDetail(ex) },
                onToggleFavorite = { onToggleFavorite(ex.id) }
            )
        }
    }
}

@Composable
fun ExerciseSummaryCard(
    exercise: Exercise,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("exercise_card_${exercise.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = if (exercise.usesBand) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.nameUz,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${exercise.category.titleUz} · ${exercise.difficulty.labelUz} · " +
                        if (exercise.usesBand) "Rezina tasma" else "Jihozsiz",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_toggle_${exercise.id}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Sevimli",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
