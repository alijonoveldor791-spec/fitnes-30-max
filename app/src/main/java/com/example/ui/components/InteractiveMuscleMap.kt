package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.ExerciseCatalog
import com.example.data.catalog.MediaCatalog
import com.example.data.local.WorkoutSessionEntity
import com.example.domain.model.Exercise
import com.example.domain.model.MuscleGroup

private data class AnatomicalTapZone(
    val muscle: MuscleGroup,
    val rectNorm: Rect
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveMuscleMap(
    sessions: List<WorkoutSessionEntity>,
    onExerciseClick: (Exercise) -> Unit,
    onCreateMusclePlan: (MuscleGroup, List<Exercise>) -> Unit,
    modifier: Modifier = Modifier
) {
    var isBackView by remember { mutableStateOf(false) }
    var selectedMuscle by remember { mutableStateOf(MuscleGroup.CHEST) }

    val frontZones = remember {
        listOf(
            AnatomicalTapZone(MuscleGroup.SHOULDERS, Rect(0.24f, 0.19f, 0.40f, 0.28f)),
            AnatomicalTapZone(MuscleGroup.SHOULDERS, Rect(0.60f, 0.19f, 0.76f, 0.28f)),
            AnatomicalTapZone(MuscleGroup.CHEST, Rect(0.37f, 0.21f, 0.63f, 0.32f)),
            AnatomicalTapZone(MuscleGroup.BICEPS, Rect(0.18f, 0.28f, 0.34f, 0.40f)),
            AnatomicalTapZone(MuscleGroup.BICEPS, Rect(0.66f, 0.28f, 0.82f, 0.40f)),
            AnatomicalTapZone(MuscleGroup.FOREARMS, Rect(0.10f, 0.40f, 0.28f, 0.53f)),
            AnatomicalTapZone(MuscleGroup.FOREARMS, Rect(0.72f, 0.40f, 0.90f, 0.53f)),
            AnatomicalTapZone(MuscleGroup.ABS, Rect(0.39f, 0.32f, 0.61f, 0.50f)),
            AnatomicalTapZone(MuscleGroup.QUADS, Rect(0.33f, 0.51f, 0.49f, 0.74f)),
            AnatomicalTapZone(MuscleGroup.QUADS, Rect(0.51f, 0.51f, 0.67f, 0.74f))
        )
    }

    val backZones = remember {
        listOf(
            AnatomicalTapZone(MuscleGroup.SHOULDERS, Rect(0.24f, 0.19f, 0.40f, 0.28f)),
            AnatomicalTapZone(MuscleGroup.SHOULDERS, Rect(0.60f, 0.19f, 0.76f, 0.28f)),
            AnatomicalTapZone(MuscleGroup.BACK, Rect(0.35f, 0.18f, 0.65f, 0.37f)),
            AnatomicalTapZone(MuscleGroup.TRICEPS, Rect(0.18f, 0.28f, 0.34f, 0.40f)),
            AnatomicalTapZone(MuscleGroup.TRICEPS, Rect(0.66f, 0.28f, 0.82f, 0.40f)),
            AnatomicalTapZone(MuscleGroup.LOWER_BACK, Rect(0.40f, 0.37f, 0.60f, 0.47f)),
            AnatomicalTapZone(MuscleGroup.GLUTES, Rect(0.34f, 0.47f, 0.66f, 0.58f)),
            AnatomicalTapZone(MuscleGroup.HAMSTRINGS, Rect(0.33f, 0.58f, 0.49f, 0.74f)),
            AnatomicalTapZone(MuscleGroup.HAMSTRINGS, Rect(0.51f, 0.58f, 0.67f, 0.74f)),
            AnatomicalTapZone(MuscleGroup.CALVES, Rect(0.34f, 0.74f, 0.49f, 0.92f)),
            AnatomicalTapZone(MuscleGroup.CALVES, Rect(0.51f, 0.74f, 0.66f, 0.92f))
        )
    }

    val activeZones = if (isBackView) backZones else frontZones
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline

    val selectedIds = remember(selectedMuscle, isBackView) {
        val allowed = if (isBackView) MediaCatalog.backMuscleIds else MediaCatalog.frontMuscleIds
        MediaCatalog.wgerIdsForMuscleGroup(selectedMuscle).filter { it in allowed }
    }

    val matchingExercises = remember(selectedMuscle) {
        ExerciseCatalog.allExercises.filter {
            selectedMuscle in it.primaryMuscles || selectedMuscle in it.secondaryMuscles
        }
    }

    val matchingSessions = remember(selectedMuscle, sessions) {
        sessions.filter { it.musclesWorked.contains(selectedMuscle.titleUz, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // View switcher (Old / Orqa)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(false to "Old ko‘rinish", true to "Orqa ko‘rinish").forEach { (back, title) ->
                val selected = isBackView == back
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .testTag(if (back) "muscle_map_back" else "muscle_map_front")
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            isBackView = back
                            selectedMuscle = if (back) MuscleGroup.BACK else MuscleGroup.CHEST
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) primaryColor else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (selected) primaryColor else outlineColor)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp)
                    )
                }
            }
        }

        // Real Anatomical SVG Interactive Selector
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, outlineColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Anatomik xaritadan mushakni bosing yoki pastdan tanlang",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AnatomicalBodyFigure(
                    isFront = !isBackView,
                    primaryIds = selectedIds,
                    secondaryIds = emptyList(),
                    modifier = Modifier.height(300.dp),
                    onNormalizedTap = { nx, ny ->
                        val hit = activeZones.firstOrNull { zone ->
                            nx in zone.rectNorm.left..zone.rectNorm.right &&
                                ny in zone.rectNorm.top..zone.rectNorm.bottom
                        }
                        if (hit != null) {
                            selectedMuscle = hit.muscle
                        }
                    }
                )

                val visibleMuscles = remember(isBackView) {
                    activeZones.map { it.muscle }.distinct()
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleMuscles.forEach { m ->
                        val sel = m == selectedMuscle
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedMuscle = m },
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) MusclePrimaryRed.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (sel) MusclePrimaryRed else outlineColor)
                        ) {
                            Text(
                                text = m.titleUz,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) MusclePrimaryRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Selected Muscle Details Card
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedMuscle.titleUz,
                        style = MaterialTheme.typography.headlineSmall,
                        color = primaryColor
                    )
                    Text(
                        text = "Tarix: ${matchingSessions.size} marta",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Vazifasi: ${selectedMuscle.roleUz}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val lastWorkoutTitle = matchingSessions.firstOrNull()?.title
                    ?: "Hali alohida mashg‘ulot qayd etilmagan"
                Text(
                    text = "Oxirgi mashg‘ulot: $lastWorkoutTitle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        onCreateMusclePlan(selectedMuscle, matchingExercises.take(5))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_muscle_plan_button")
                ) {
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("«${selectedMuscle.titleUz}» uchun shaxsiy reja yaratish")
                }

                Text(
                    text = "Mos mashqlar (${matchingExercises.size} ta):",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                matchingExercises.take(5).forEach { ex ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onExerciseClick(ex) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.nameUz,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${ex.difficulty.labelUz} · ${ex.defaultSets}×${ex.defaultReps} ${ex.unit.suffixUz}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Ochish",
                                tint = primaryColor
                            )
                        }
                    }
                }
            }
        }
    }
}
