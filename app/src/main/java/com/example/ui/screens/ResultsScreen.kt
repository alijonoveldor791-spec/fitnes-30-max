package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.BodyMeasurementEntity
import com.example.data.local.ProgressPhotoEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.ui.components.TrendLineChart
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResultsScreen(
    measurements: List<BodyMeasurementEntity>,
    sessions: List<WorkoutSessionEntity>,
    progressPhotos: List<ProgressPhotoEntity>,
    onSaveMeasurement: (Float, Float, Float, Float, Float, Int, Int) -> Unit,
    onAddProgressPhoto: (Uri, String, String) -> Unit,
    onDeleteProgressPhoto: (ProgressPhotoEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedMetric by remember { mutableIntStateOf(0) } // 0 weight, 1 waist, 2 pushups, 3 plank
    var showMonthly by remember { mutableStateOf(false) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingPhotoLabel by remember { mutableStateOf("Oldindan") }
    var pendingPhotoNote by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingPhotoUri = uri
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd.MM", Locale.getDefault()) }
    val fullDateFormatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    val latest = measurements.lastOrNull()
    val totalMinutes = remember(sessions) { sessions.sumOf { it.durationSeconds } / 60 }
    val totalSets = remember(sessions) { sessions.sumOf { it.totalSets } }
    val totalReps = remember(sessions) { sessions.sumOf { it.totalReps } }

    val windowedMeasurements = remember(measurements, showMonthly) {
        if (showMonthly) measurements.takeLast(30) else measurements.takeLast(7)
    }

    val chartValues = remember(windowedMeasurements, selectedMetric) {
        windowedMeasurements.map { m ->
            when (selectedMetric) {
                0 -> m.weightKg
                1 -> m.waistCm
                2 -> m.maxPushUps.toFloat()
                else -> m.maxPlankSec.toFloat()
            }
        }
    }
    val chartLabels = remember(windowedMeasurements, dateFormatter) {
        windowedMeasurements.map { dateFormatter.format(Date(it.dateMillis)) }
    }
    val chartSuffix = when (selectedMetric) {
        0 -> "kg"
        1 -> "sm"
        2 -> "marta"
        else -> "s"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Natijalar va tahlil", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Barcha ko‘rsatkichlar faqat qurilmangizda saqlanadi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("results_add_measurement_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("O‘lchov")
                }
            }
        }

        // Totals grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile("Mashg‘ulotlar", "${sessions.size}", "ta", Modifier.weight(1f))
                MetricTile("Jami vaqt", "$totalMinutes", "daq", Modifier.weight(1f))
                MetricTile("Set / Takror", "$totalSets/$totalReps", "", Modifier.weight(1f))
            }
        }

        // Current Body Metrics card
        if (latest != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("So‘nggi tana o‘lchovlari", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Vazn: ${latest.weightKg} kg", style = MaterialTheme.typography.bodyMedium)
                            Text("Bel: ${latest.waistCm} sm", style = MaterialTheme.typography.bodyMedium)
                            Text("Ko‘krak: ${latest.chestCm} sm", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Qo‘l: ${latest.armCm} sm", style = MaterialTheme.typography.bodyMedium)
                            Text("Son: ${latest.thighCm} sm", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Max otjimaniya: ${latest.maxPushUps} ta",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Max plank: ${latest.maxPlankSec} s",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Weekly / Monthly Progress Chart
        item {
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("O‘sish dinamikasi", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !showMonthly,
                                onClick = { showMonthly = false },
                                label = { Text("Haftalik") }
                            )
                            FilterChip(
                                selected = showMonthly,
                                onClick = { showMonthly = true },
                                label = { Text("Oylik") }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Vazn", "Bel", "Otjimaniya", "Plank").forEachIndexed { idx, title ->
                            FilterChip(
                                selected = selectedMetric == idx,
                                onClick = { selectedMetric = idx },
                                label = { Text(title) }
                            )
                        }
                    }

                    TrendLineChart(
                        values = chartValues,
                        labels = chartLabels,
                        unitSuffix = chartSuffix
                    )
                }
            }
        }

        // Private Local Progress Photos + Before / After comparison
        item {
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Shaxsiy rivojlanish suratlari", style = MaterialTheme.typography.titleMedium)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "Faqat qurilma xotirasida saqlanadi, internetga yuborilmaydi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("results_add_photo_button")
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Surat")
                        }
                    }

                    if (progressPhotos.size >= 2) {
                        val firstPhoto = progressPhotos.last()
                        val latestPhoto = progressPhotos.first()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Compare,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Oldin va Keyin taqqoslash", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ComparePhotoCard(
                                title = "Oldin · ${dateFormatter.format(Date(firstPhoto.dateMillis))}",
                                photo = firstPhoto,
                                modifier = Modifier.weight(1f)
                            )
                            ComparePhotoCard(
                                title = "Keyin · ${dateFormatter.format(Date(latestPhoto.dateMillis))}",
                                photo = latestPhoto,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (progressPhotos.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(progressPhotos, key = { it.id }) { photo ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .width(120.dp)
                                            .padding(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        AsyncImage(
                                            model = File(photo.filePath),
                                            contentDescription = photo.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                                .clip(MaterialTheme.shapes.small)
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = photo.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                            IconButton(
                                                onClick = { onDeleteProgressPhoto(photo) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "O‘chirish",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.error
                                                )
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

        // Workout History
        item {
            Text("Mashg‘ulotlar tarixi", style = MaterialTheme.typography.titleMedium)
        }
        if (sessions.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "Hali yakunlangan mashg‘ulotlar yo‘q. Bosh sahifadan birinchi mashg‘ulotni boshlang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(sessions, key = { it.id }) { s ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = fullDateFormatter.format(Date(s.dateMillis)) +
                                    if (s.musclesWorked.isNotBlank()) " · ${s.musclesWorked}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${(s.durationSeconds / 60).coerceAtLeast(1)} daq",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${s.totalSets} set · ${s.totalReps} takror",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddMeasurementDialog(
            initial = latest,
            onDismiss = { showAddDialog = false },
            onSave = { w, waist, chest, arm, thigh, pushups, plank ->
                onSaveMeasurement(w, waist, chest, arm, thigh, pushups, plank)
                showAddDialog = false
            }
        )
    }

    if (pendingPhotoUri != null) {
        AlertDialog(
            onDismissRequest = { pendingPhotoUri = null },
            title = { Text("Suratni saqlash") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Oldindan", "Yondan", "Orqadan").forEach { tag ->
                            FilterChip(
                                selected = pendingPhotoLabel == tag,
                                onClick = { pendingPhotoLabel = tag },
                                label = { Text(tag) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = pendingPhotoNote,
                        onValueChange = { pendingPhotoNote = it },
                        label = { Text("Izoh (ixtiyoriy)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPhotoUri?.let { uri ->
                            onAddProgressPhoto(uri, pendingPhotoLabel, pendingPhotoNote.trim())
                        }
                        pendingPhotoUri = null
                        pendingPhotoNote = ""
                    }
                ) { Text("Saqlash") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPhotoUri = null }) { Text("Bekor qilish") }
            }
        )
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = if (unit.isNotBlank()) "$value $unit" else value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ComparePhotoCard(
    title: String,
    photo: ProgressPhotoEntity,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AsyncImage(
            model = File(photo.filePath),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(MaterialTheme.shapes.medium)
        )
        Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AddMeasurementDialog(
    initial: BodyMeasurementEntity?,
    onDismiss: () -> Unit,
    onSave: (Float, Float, Float, Float, Float, Int, Int) -> Unit
) {
    var weight by remember { mutableStateOf((initial?.weightKg ?: 70f).toString()) }
    var waist by remember { mutableStateOf((initial?.waistCm ?: 84f).toString()) }
    var chest by remember { mutableStateOf((initial?.chestCm ?: 98f).toString()) }
    var arm by remember { mutableStateOf((initial?.armCm ?: 34f).toString()) }
    var thigh by remember { mutableStateOf((initial?.thighCm ?: 55f).toString()) }
    var pushups by remember { mutableStateOf((initial?.maxPushUps ?: 30).toString()) }
    var plank by remember { mutableStateOf((initial?.maxPlankSec ?: 60).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yangi o‘lchov kiritish") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumberField("Vazn (kg)", weight) { weight = it }
                NumberField("Bel aylanasi (sm)", waist) { waist = it }
                NumberField("Ko‘krak aylanasi (sm)", chest) { chest = it }
                NumberField("Qo‘l aylanasi (sm)", arm) { arm = it }
                NumberField("Son aylanasi (sm)", thigh) { thigh = it }
                NumberField("Max otjimaniya (marta)", pushups) { pushups = it }
                NumberField("Max plank (soniya)", plank) { plank = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        weight.toFloatOrNull() ?: 70f,
                        waist.toFloatOrNull() ?: 84f,
                        chest.toFloatOrNull() ?: 98f,
                        arm.toFloatOrNull() ?: 34f,
                        thigh.toFloatOrNull() ?: 55f,
                        pushups.toIntOrNull() ?: 30,
                        plank.toIntOrNull() ?: 60
                    )
                },
                modifier = Modifier.testTag("save_measurement_confirm_button")
            ) { Text("Saqlash") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Bekor qilish") }
        }
    )
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}
