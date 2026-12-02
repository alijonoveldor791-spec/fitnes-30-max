package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.ExerciseCatalog
import com.example.data.local.ActiveSessionEntity
import com.example.data.local.DaySetProgressEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.domain.model.DayWorkout
import com.example.domain.model.ReadinessCheck
import com.example.domain.model.UserProfile
import com.example.ui.components.ProgressRing
import com.example.ui.components.WeeklyActivityChart
import com.example.ui.theme.LocalFitnessColors
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    profile: UserProfile,
    program30: List<DayWorkout>,
    daySetProgress: List<DaySetProgressEntity>,
    sessions: List<WorkoutSessionEntity>,
    activeSession: ActiveSessionEntity?,
    isDayCompleted: (Int) -> Boolean,
    onStartDayWithReadiness: (Int, ReadinessCheck) -> Unit,
    onStartQuickWorkout: (Int) -> Unit,
    onResumeLastSession: () -> Unit,
    onDiscardResume: () -> Unit,
    onOpenPlanTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showReadiness by remember { mutableStateOf(false) }

    val currentDayIndex = profile.currentDayIndex.coerceIn(0, (program30.size - 1).coerceAtLeast(0))
    val todayWorkout = program30.getOrNull(currentDayIndex)

    val completedDaysCount = remember(program30, daySetProgress) {
        program30.indices.count { isDayCompleted(it) }
    }

    val todayMuscles = remember(todayWorkout) {
        todayWorkout?.items
            ?.mapNotNull { ExerciseCatalog.getById(it.exerciseId) }
            ?.flatMap { it.primaryMuscles }
            ?.filter { it.isBodyRegion }
            ?.distinct()
            ?.take(5)
            ?: emptyList()
    }

    // 7-day weekly activity values (Mon..Sun minutes/sets)
    val weeklyValues = remember(sessions, program30, daySetProgress) {
        val buckets = MutableList(7) { 0f }
        // Show recent 7 days of sessions mapped to weekday Mon(0)..Sun(6)
        val cal = Calendar.getInstance()
        val now = System.currentTimeMillis()
        val weekMs = 7L * 24L * 3600L * 1000L
        sessions.filter { now - it.dateMillis <= weekMs }.forEach { s ->
            cal.timeInMillis = s.dateMillis
            val dow = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
            buckets[dow] += (s.durationSeconds / 60f).coerceAtLeast(10f)
        }
        // Also reflect completed days inside the current week block of 30-day plan
        val weekStart = (currentDayIndex / 7) * 7
        for (i in 0..6) {
            val d = weekStart + i
            if (d < program30.size && isDayCompleted(d)) {
                buckets[i] = maxOf(buckets[i], program30[d].estimatedMinutes.toFloat())
            }
        }
        buckets
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Brand Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "FITNESS 30 MAX",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = profile.trainingTimeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        text = "${currentDayIndex + 1}/30 KUN",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Resume unfinished workout card
        if (activeSession != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tugallanmagan mashg‘ulot bor",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "${activeSession.title} · ${activeSession.elapsedSeconds / 60} daq",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onResumeLastSession,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_resume_button")
                        ) {
                            Text("Davom etish")
                        }
                        IconButton(
                            onClick = onDiscardResume,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_discard_resume_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Bekor qilish")
                        }
                    }
                }
            }
        }

        // Today's Workout Hero Card
        if (todayWorkout != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        todayWorkout.isRestDay -> Icons.Default.Hotel
                                        todayWorkout.isRecoveryDay -> Icons.Default.DirectionsWalk
                                        else -> Icons.Default.CalendarToday
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Bugun · ${todayWorkout.dayIndex + 1}-kun (${todayWorkout.weekdayTitleUz})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "~${todayWorkout.estimatedMinutes} daqiqa",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = todayWorkout.focusTitleUz,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (todayMuscles.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                todayMuscles.forEach { muscle ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = muscle.titleUz,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (todayWorkout.isRestDay) {
                                "Dam olish va yengil cho‘zilish kuni."
                            } else {
                                "${todayWorkout.items.size} ta mashq · ${todayWorkout.items.sumOf { it.sets }} set"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showReadiness = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("home_start_workout_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (todayWorkout.isRestDay) "Yengil cho‘zilish"
                                    else "Mashg‘ulotni boshlash",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenPlanTab,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("home_view_day_plan_button")
                            ) {
                                Text("Reja")
                            }
                        }
                    }
                }
            }
        }

        // 30-day progress & completed workouts summary
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProgressRing(
                        progress = completedDaysCount / 30f,
                        centerTitle = "$completedDaysCount/30",
                        centerSubtitle = "kun bajarildi",
                        size = 104.dp,
                        activeColor = LocalFitnessColors.current.completed
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "30 kunlik dastur holati",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = LocalFitnessColors.current.completed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Bajarilgan mashg‘ulotlar: ${sessions.size} ta",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Text(
                            text = "Asosiy ko‘rsatkich: ${profile.weightKg.toInt()} kg · Max otjimaniya: ${profile.maxPushUpsBaseline} ta",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Weekly Activity Chart + Recovery schedule
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Haftalik faollik (daqiqa)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Ch/Ju — tiklanish · Ya — dam",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    WeeklyActivityChart(
                        dayValues = weeklyValues,
                        activeDayIndex = currentDayIndex % 7
                    )
                }
            }
        }

        // Quick 15 / 20 / 30 / 45 min modes
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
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
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tezkor mashg‘ulot",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 20, 30, 45).forEach { mins ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { onStartQuickWorkout(mins) }
                                    .testTag("home_quick_$mins"),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "$mins daq",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReadiness && todayWorkout != null) {
        ReadinessDialog(
            dayLabel = "${todayWorkout.dayIndex + 1}-kun · ${todayWorkout.focusTitleUz}",
            defaultMinutes = todayWorkout.estimatedMinutes,
            onDismiss = { showReadiness = false },
            onConfirm = { readiness ->
                showReadiness = false
                onStartDayWithReadiness(todayWorkout.dayIndex, readiness)
            }
        )
    }
}
