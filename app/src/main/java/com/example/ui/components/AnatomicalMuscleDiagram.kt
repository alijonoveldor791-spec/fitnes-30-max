package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.example.data.catalog.MediaCatalog
import com.example.domain.model.MuscleGroup
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap

val MusclePrimaryRed = Color(0xFFFF3B30)
val MuscleSecondaryOrange = Color(0xFFFF8C00)
val MuscleInactiveGray = Color(0xFF5A6370)

internal object SvgAssetCache {
    @Volatile
    private var imageLoader: ImageLoader? = null

    private val rawAssetCache = ConcurrentHashMap<String, String>()
    private val tintedByteCache = ConcurrentHashMap<String, ByteArray>()

    fun getImageLoader(context: Context): ImageLoader {
        imageLoader?.let { return it }
        synchronized(this) {
            imageLoader?.let { return it }
            val loader = ImageLoader.Builder(context.applicationContext)
                .components { add(SvgDecoder.Factory()) }
                .build()
            imageLoader = loader
            return loader
        }
    }

    private fun readAssetSvg(context: Context, path: String): String? {
        rawAssetCache[path]?.let { return it }
        val text = runCatching {
            context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return null
        rawAssetCache[path] = text
        return text
    }

    fun getBaseBodyBytes(context: Context, isFront: Boolean): ByteArray? {
        val key = "base_${if (isFront) "front" else "back"}"
        tintedByteCache[key]?.let { return it }
        val path = if (isFront) "muscles/muscular_system_front.svg" else "muscles/muscular_system_back.svg"
        val raw = readAssetSvg(context, path) ?: return null
        // Harmonize outer silhouette highlight into clean anatomical gray (#5A6370 family)
        val toned = raw
            .replace("#cfcfcf", "#76808E", ignoreCase = true)
            .replace("#afafaf", "#5A6370", ignoreCase = true)
            .replace("#9f9f9f", "#4B5360", ignoreCase = true)
        val bytes = toned.toByteArray(Charsets.UTF_8)
        tintedByteCache[key] = bytes
        return bytes
    }

    fun getMuscleOverlayBytes(
        context: Context,
        muscleId: Int,
        hexColor: String,
        opacity: String
    ): ByteArray? {
        val key = "m_${muscleId}_${hexColor}_$opacity"
        tintedByteCache[key]?.let { return it }
        val raw = readAssetSvg(context, "muscles/muscle_$muscleId.svg") ?: return null
        val recolored = raw
            .replace("#fc0000", hexColor, ignoreCase = true)
            .replace("#ff0000", hexColor, ignoreCase = true)
            .replace(Regex("""opacity:\s*[0-9.]+"""), "opacity:$opacity")
        val bytes = recolored.toByteArray(Charsets.UTF_8)
        tintedByteCache[key] = bytes
        return bytes
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnatomicalMuscleDiagram(
    primaryMuscles: List<MuscleGroup>,
    secondaryMuscles: List<MuscleGroup>,
    primaryMuscleIds: List<Int>? = null,
    secondaryMuscleIds: List<Int>? = null,
    modifier: Modifier = Modifier,
    showLegend: Boolean = true
) {
    val computedPrimaryIds = remember(primaryMuscles, primaryMuscleIds) {
        primaryMuscleIds ?: primaryMuscles
            .flatMap { MediaCatalog.wgerIdsForMuscleGroup(it) }
            .distinct()
    }
    val computedSecondaryIds = remember(secondaryMuscles, secondaryMuscleIds, computedPrimaryIds) {
        (secondaryMuscleIds ?: secondaryMuscles
            .flatMap { MediaCatalog.wgerIdsForMuscleGroup(it) }
            .distinct())
            .filter { it !in computedPrimaryIds }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("anatomical_muscle_diagram"),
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
                text = "Anatomik mushak xaritasi",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnatomicalBodyFigureCard(
                    title = "Old ko‘rinish",
                    isFront = true,
                    primaryIds = computedPrimaryIds.filter { it in MediaCatalog.frontMuscleIds },
                    secondaryIds = computedSecondaryIds.filter { it in MediaCatalog.frontMuscleIds },
                    modifier = Modifier.weight(1f)
                )
                AnatomicalBodyFigureCard(
                    title = "Orqa ko‘rinish",
                    isFront = false,
                    primaryIds = computedPrimaryIds.filter { it in MediaCatalog.backMuscleIds },
                    secondaryIds = computedSecondaryIds.filter { it in MediaCatalog.backMuscleIds },
                    modifier = Modifier.weight(1f)
                )
            }

            if (showLegend) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LegendDotItem(color = MusclePrimaryRed, label = "Qizil — asosiy mushaklar")
                    LegendDotItem(color = MuscleSecondaryOrange, label = "To‘q sariq — yordamchi")
                    LegendDotItem(color = MuscleInactiveGray, label = "Kulrang — passiv")
                }
            }

            if (primaryMuscles.isNotEmpty()) {
                Text(
                    text = "Asosiy: ${primaryMuscles.joinToString(", ") { it.titleUz }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MusclePrimaryRed,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (secondaryMuscles.isNotEmpty()) {
                Text(
                    text = "Yordamchi: ${secondaryMuscles.joinToString(", ") { it.titleUz }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MuscleSecondaryOrange,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun AnatomicalBodyFigure(
    isFront: Boolean,
    primaryIds: List<Int>,
    secondaryIds: List<Int>,
    modifier: Modifier = Modifier,
    onNormalizedTap: ((Float, Float) -> Unit)? = null
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { SvgAssetCache.getImageLoader(context) }

    val baseBytes = remember(context, isFront) {
        SvgAssetCache.getBaseBodyBytes(context, isFront)
    }
    val secondaryOverlays = remember(context, secondaryIds) {
        secondaryIds.mapNotNull { id ->
            SvgAssetCache.getMuscleOverlayBytes(context, id, "#FF8C00", "0.84")
        }
    }
    val primaryOverlays = remember(context, primaryIds) {
        primaryIds.mapNotNull { id ->
            SvgAssetCache.getMuscleOverlayBytes(context, id, "#FF3B30", "0.90")
        }
    }

    val tapModifier = if (onNormalizedTap != null) {
        Modifier.pointerInput(isFront) {
            detectTapGestures { offset ->
                if (size.width > 0 && size.height > 0) {
                    onNormalizedTap(offset.x / size.width, offset.y / size.height)
                }
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(200f / 369f)
            .then(tapModifier),
        contentAlignment = Alignment.Center
    ) {
        if (baseBytes != null) {
            AsyncImage(
                model = remember(baseBytes) {
                    ImageRequest.Builder(context)
                        .data(ByteBuffer.wrap(baseBytes))
                        .build()
                },
                imageLoader = imageLoader,
                contentDescription = if (isFront) "Inson tanasining old anatomik xaritasi" else "Inson tanasining orqa anatomik xaritasi",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        secondaryOverlays.forEach { bytes ->
            AsyncImage(
                model = remember(bytes) {
                    ImageRequest.Builder(context)
                        .data(ByteBuffer.wrap(bytes))
                        .build()
                },
                imageLoader = imageLoader,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        primaryOverlays.forEach { bytes ->
            AsyncImage(
                model = remember(bytes) {
                    ImageRequest.Builder(context)
                        .data(ByteBuffer.wrap(bytes))
                        .build()
                },
                imageLoader = imageLoader,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun AnatomicalBodyFigureCard(
    title: String,
    isFront: Boolean,
    primaryIds: List<Int>,
    secondaryIds: List<Int>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnatomicalBodyFigure(
                isFront = isFront,
                primaryIds = primaryIds,
                secondaryIds = secondaryIds,
                modifier = Modifier
                    .height(190.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
