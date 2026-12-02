package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.catalog.ExerciseMediaEntry
import com.example.data.catalog.MediaCatalog
import com.example.domain.model.Exercise
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanRecovery
import com.example.ui.theme.PitchBlack
import kotlinx.coroutines.delay

private enum class MediaViewportMode(val labelUz: String) {
    VIDEO("Video"),
    PHOTOS("Rasmlar"),
    ANATOMY_FRONT("Old ko‘rinish"),
    ANATOMY_BACK("Orqa ko‘rinish")
}

@Composable
fun ExerciseMediaPlayerCard(
    exercise: Exercise,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val media = remember(exercise.id) {
        MediaCatalog.getForExercise(context, exercise.id)
    }

    val hasVideo = media?.hasVideoAnimation == true
    val hasStartPhoto = media?.hasStartPhoto == true
    val hasFinishPhoto = media?.hasFinishPhoto == true

    val initialMode = remember(exercise.id, hasVideo, hasStartPhoto) {
        when {
            hasVideo -> MediaViewportMode.VIDEO
            hasStartPhoto -> MediaViewportMode.PHOTOS
            else -> MediaViewportMode.ANATOMY_FRONT
        }
    }

    var viewportMode by remember(exercise.id) { mutableStateOf(initialMode) }
    var isPlaying by remember(exercise.id) { mutableStateOf(true) }
    var hasStartedOnce by remember(exercise.id) { mutableStateOf(true) }
    var hasEnded by remember(exercise.id) { mutableStateOf(false) }
    var speed by remember(exercise.id) { mutableFloatStateOf(1f) }
    var autoLoop by remember(exercise.id) { mutableStateOf(true) }
    var showFinishFrame by remember(exercise.id) { mutableStateOf(false) }
    var isFullscreen by remember(exercise.id) { mutableStateOf(false) }
    var zoomedAssetPath by remember { mutableStateOf<String?>(null) }

    // ExoPlayer for verified local 720p MP4 animations
    val exoPlayer = remember(exercise.id, media?.animationAsset) {
        val assetPath = media?.animationAsset
        if (assetPath.isNullOrBlank()) {
            null
        } else {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.parse("asset:///$assetPath")))
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = true
                prepare()
            }
        }
    }

    DisposableEffect(exoPlayer) {
        if (exoPlayer == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        hasEnded = true
                        isPlaying = false
                    } else if (playbackState == Player.STATE_READY) {
                        hasEnded = false
                    }
                }
            }
            exoPlayer.addListener(listener)
            onDispose {
                exoPlayer.removeListener(listener)
                exoPlayer.release()
            }
        }
    }

    LaunchedEffect(exoPlayer, isPlaying, speed, autoLoop, viewportMode) {
        val player = exoPlayer ?: return@LaunchedEffect
        player.repeatMode = if (autoLoop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.playbackParameters = PlaybackParameters(speed)
        if (viewportMode == MediaViewportMode.VIDEO && isPlaying) {
            player.play()
        } else {
            player.pause()
        }
    }

    // Smooth Start <-> Finish frame stepping when viewing real athletic photo pairs
    LaunchedEffect(exercise.id, viewportMode, isPlaying, speed, autoLoop, hasStartPhoto, hasFinishPhoto) {
        if (viewportMode != MediaViewportMode.PHOTOS || !hasStartPhoto || !hasFinishPhoto || !isPlaying) {
            return@LaunchedEffect
        }
        val stepMs = (1350f / speed).toLong().coerceIn(500L, 3200L)
        while (isPlaying && viewportMode == MediaViewportMode.PHOTOS) {
            delay(stepMs)
            val nextIsFinish = !showFinishFrame
            showFinishFrame = nextIsFinish
            if (!nextIsFinish && !autoLoop) {
                isPlaying = false
                hasEnded = true
                break
            }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val borderColor = MaterialTheme.colorScheme.outline

    val primaryIds = remember(media, exercise.primaryMuscles) {
        media?.primaryMuscleIds ?: exercise.primaryMuscles
            .flatMap { MediaCatalog.wgerIdsForMuscleGroup(it) }
            .distinct()
    }
    val secondaryIds = remember(media, exercise.secondaryMuscles, primaryIds) {
        (media?.secondaryMuscleIds ?: exercise.secondaryMuscles
            .flatMap { MediaCatalog.wgerIdsForMuscleGroup(it) }
            .distinct())
            .filter { it !in primaryIds }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("exercise_media_player_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Viewport Box on pure black / dark backdrop for crisp athletic & anatomical contrast
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 195.dp else 250.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(PitchBlack)
            ) {
                if (!isFullscreen) {
                    MediaViewportContent(
                        exercise = exercise,
                        media = media,
                        mode = viewportMode,
                        exoPlayer = exoPlayer,
                        showFinishFrame = showFinishFrame,
                        primaryIds = primaryIds,
                        secondaryIds = secondaryIds
                    )
                }

                // Top-left active badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = PitchBlack.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    val badgeLabel = when (viewportMode) {
                        MediaViewportMode.VIDEO -> "720p Real Video"
                        MediaViewportMode.PHOTOS -> if (showFinishFrame && hasFinishPhoto) "Yakuniy holat" else "Boshlang‘ich holat"
                        MediaViewportMode.ANATOMY_FRONT -> "Anatomiya · Old"
                        MediaViewportMode.ANATOMY_BACK -> "Anatomiya · Orqa"
                    }
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Top-right Fullscreen button & Band badge
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (exercise.usesBand) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AmberAccent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "Rezina tasma",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PitchBlack.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .testTag("media_fullscreen_button")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { isFullscreen = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "To‘liq ekran",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(20.dp)
                        )
                    }
                }
            }

            // Honest compact notice when MP4 animation isn't available from open-licensed packs
            if (!hasVideo) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = CyanRecovery,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (hasStartPhoto) {
                            "Real holat rasmlari va anatomik xarita"
                        } else {
                            "Anatomik mushak xaritasi"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // View switcher row (Video / Rasmlar / Old ko‘rinish / Orqa ko‘rinish)
            val availableModes = remember(hasVideo, hasStartPhoto) {
                buildList {
                    if (hasVideo) add(MediaViewportMode.VIDEO)
                    if (hasStartPhoto) add(MediaViewportMode.PHOTOS)
                    add(MediaViewportMode.ANATOMY_FRONT)
                    add(MediaViewportMode.ANATOMY_BACK)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableModes.forEach { mode ->
                    val selected = viewportMode == mode
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else borderColor),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("media_view_${mode.name.lowercase()}")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewportMode = mode }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = mode.labelUz,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Playback controls (Boshlash, Pauza, Davom ettirish, Qayta boshlash, 0.5x, 1x, 1.5x, Avto-takrorlash)
            if (viewportMode == MediaViewportMode.VIDEO || (viewportMode == MediaViewportMode.PHOTOS && hasFinishPhoto)) {
                Spacer(Modifier.height(8.dp))
                MediaControlBar(
                    isPlaying = isPlaying,
                    hasStartedOnce = hasStartedOnce,
                    hasEnded = hasEnded,
                    speed = speed,
                    autoLoop = autoLoop,
                    onTogglePlayPause = {
                        hasStartedOnce = true
                        if (hasEnded) {
                            hasEnded = false
                            exoPlayer?.seekTo(0)
                            showFinishFrame = false
                            isPlaying = true
                        } else {
                            isPlaying = !isPlaying
                        }
                    },
                    onRestart = {
                        hasStartedOnce = true
                        hasEnded = false
                        showFinishFrame = false
                        exoPlayer?.seekTo(0)
                        isPlaying = true
                    },
                    onSpeedChange = { speed = it },
                    onToggleLoop = { autoLoop = !autoLoop }
                )
            }

            // Source & License attribution line
            val attributionText = media?.attributions?.joinToString(" · ")
                ?: "Anatomical muscles: wger.de (CC-BY-SA 4.0)"
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Manba: $attributionText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (isFullscreen) {
        Dialog(
            onDismissRequest = { isFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = PitchBlack
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exercise.nameUz,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = viewportMode.labelUz,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanRecovery
                            )
                        }
                        IconButton(
                            onClick = { isFullscreen = false },
                            modifier = Modifier.testTag("media_fullscreen_close")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Yopish",
                                tint = Color.White
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MediaViewportContent(
                            exercise = exercise,
                            media = media,
                            mode = viewportMode,
                            exoPlayer = exoPlayer,
                            showFinishFrame = showFinishFrame,
                            primaryIds = primaryIds,
                            secondaryIds = secondaryIds
                        )
                    }

                    if (viewportMode == MediaViewportMode.VIDEO || (viewportMode == MediaViewportMode.PHOTOS && hasFinishPhoto)) {
                        MediaControlBar(
                            isPlaying = isPlaying,
                            hasStartedOnce = hasStartedOnce,
                            hasEnded = hasEnded,
                            speed = speed,
                            autoLoop = autoLoop,
                            onTogglePlayPause = {
                                hasStartedOnce = true
                                if (hasEnded) {
                                    hasEnded = false
                                    exoPlayer?.seekTo(0)
                                    showFinishFrame = false
                                    isPlaying = true
                                } else {
                                    isPlaying = !isPlaying
                                }
                            },
                            onRestart = {
                                hasStartedOnce = true
                                hasEnded = false
                                showFinishFrame = false
                                exoPlayer?.seekTo(0)
                                isPlaying = true
                            },
                            onSpeedChange = { speed = it },
                            onToggleLoop = { autoLoop = !autoLoop }
                        )
                    }
                }
            }
        }
    }

    if (zoomedAssetPath != null) {
        Dialog(
            onDismissRequest = { zoomedAssetPath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = PitchBlack
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data("file:///android_asset/${zoomedAssetPath}")
                            .build(),
                        contentDescription = exercise.nameUz,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { zoomedAssetPath = null },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Yopish", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaViewportContent(
    exercise: Exercise,
    media: ExerciseMediaEntry?,
    mode: MediaViewportMode,
    exoPlayer: ExoPlayer?,
    showFinishFrame: Boolean,
    primaryIds: List<Int>,
    secondaryIds: List<Int>
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when (mode) {
            MediaViewportMode.VIDEO -> {
                if (exoPlayer != null) {
                    ContentFrame(
                        player = exoPlayer,
                        modifier = Modifier.fillMaxSize(),
                        surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                        contentScale = ContentScale.Fit
                    )
                }
            }

            MediaViewportMode.PHOTOS -> {
                val activePath = when {
                    showFinishFrame && !media?.finishImageAsset.isNullOrBlank() -> media?.finishImageAsset
                    !media?.startImageAsset.isNullOrBlank() -> media?.startImageAsset
                    else -> null
                }
                if (activePath != null) {
                    Crossfade(
                        targetState = activePath,
                        animationSpec = tween(durationMillis = 320),
                        label = "exercise_photo_crossfade"
                    ) { path ->
                        AsyncImage(
                            model = remember(path) {
                                ImageRequest.Builder(context)
                                    .data("file:///android_asset/$path")
                                    .crossfade(false)
                                    .build()
                            },
                            contentDescription = "${exercise.nameUz} texnika rasmi",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            MediaViewportMode.ANATOMY_FRONT -> {
                AnatomicalBodyFigure(
                    isFront = true,
                    primaryIds = primaryIds.filter { it in MediaCatalog.frontMuscleIds },
                    secondaryIds = secondaryIds.filter { it in MediaCatalog.frontMuscleIds },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                )
            }

            MediaViewportMode.ANATOMY_BACK -> {
                AnatomicalBodyFigure(
                    isFront = false,
                    primaryIds = primaryIds.filter { it in MediaCatalog.backMuscleIds },
                    secondaryIds = secondaryIds.filter { it in MediaCatalog.backMuscleIds },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun MediaControlBar(
    isPlaying: Boolean,
    hasStartedOnce: Boolean,
    hasEnded: Boolean,
    speed: Float,
    autoLoop: Boolean,
    onTogglePlayPause: () -> Unit,
    onRestart: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onToggleLoop: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val borderColor = MaterialTheme.colorScheme.outline

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val playLabel = when {
                    isPlaying -> "Pauza"
                    !hasStartedOnce || hasEnded -> "Boshlash"
                    else -> "Davom ettirish"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .testTag("media_play_pause")
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onTogglePlayPause)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = playLabel,
                            tint = primaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = playLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .testTag("media_restart")
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onRestart)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = "Qayta boshlash",
                            tint = CyanRecovery,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Qayta",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Speed pills: 0.5x, 1x, 1.5x
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(0.5f to "0,5x", 1f to "1x", 1.5f to "1,5x").forEach { (spd, label) ->
                    val selected = speed == spd
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) primaryColor else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .testTag("media_speed_$label")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSpeedChange(spd) }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Auto-loop toggle row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (autoLoop) primaryColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, if (autoLoop) primaryColor else borderColor),
                modifier = Modifier
                    .testTag("media_loop_toggle")
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleLoop)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = "Avtomatik takrorlash",
                        tint = if (autoLoop) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (autoLoop) "Avtomatik takrorlash: Yoqilgan" else "Avtomatik takrorlash: O‘chirilgan",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (autoLoop) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ExerciseStartFinishPhotosSection(
    exercise: Exercise,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val media = remember(exercise.id) { MediaCatalog.getForExercise(context, exercise.id) }
    val startPath = media?.startImageAsset
    val finishPath = media?.finishImageAsset
    var fullscreenPath by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("start_finish_photos_section"),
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
            Text(
                text = "Boshlang‘ich va yakuniy holat rasmlari",
                style = MaterialTheme.typography.titleMedium
            )

            if (!startPath.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StartFinishPhotoTile(
                        title = "Boshlang‘ich holat",
                        assetPath = startPath,
                        contentDescription = "${exercise.nameUz} boshlang‘ich holat",
                        onClick = { fullscreenPath = startPath },
                        modifier = Modifier.weight(1f)
                    )
                    if (!finishPath.isNullOrBlank()) {
                        StartFinishPhotoTile(
                            title = "Yakuniy holat",
                            assetPath = finishPath,
                            contentDescription = "${exercise.nameUz} yakuniy holat",
                            onClick = { fullscreenPath = finishPath },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Text(
                    text = "Ushbu mashq uchun alohida boshlang‘ich/yakuniy rasm ochiq litsenziyali to‘plamda mavjud emas; quyidagi anatomik xarita va bosqichma-bosqich texnikadan foydalaning.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (fullscreenPath != null) {
        Dialog(
            onDismissRequest = { fullscreenPath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = PitchBlack
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data("file:///android_asset/$fullscreenPath")
                            .build(),
                        contentDescription = exercise.nameUz,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { fullscreenPath = null },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Yopish", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun StartFinishPhotoTile(
    title: String,
    assetPath: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = PitchBlack,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AsyncImage(
                model = remember(assetPath) {
                    ImageRequest.Builder(context)
                        .data("file:///android_asset/$assetPath")
                        .build()
                },
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(125.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp)
            )
        }
    }
}
