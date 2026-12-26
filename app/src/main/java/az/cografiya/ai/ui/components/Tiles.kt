package az.cografiya.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** İllüstrasiyanın bir qatı (64x64 sahədə SVG yolu). [stroke] 0-dırsa içi rənglənir. */
class ArtLayer(val path: String, val color: Long, val stroke: Float = 0f, val alpha: Float = 1f)

object GeoArt {
    val TEST = listOf(
        ArtLayer("M21 8h26a7 7 0 0 1 7 7v38a7 7 0 0 1 -7 7h-26a7 7 0 0 1 -7 -7v-38a7 7 0 0 1 7 -7z", 0xFFE2E8F0),
        ArtLayer("M28 3h12a4 4 0 0 1 4 4v3a4 4 0 0 1 -4 4h-12a4 4 0 0 1 -4 -4v-3a4 4 0 0 1 4 -4z", 0xFFF59E0B),
        ArtLayer("M22 27l4 4 8-8M22 45l4 4 8-8", 0xFF16A34A, stroke = 4f),
        ArtLayer("M39 29h8M39 47h8", 0xFF64748B, stroke = 4f),
    )
    val BOOK = listOf(
        ArtLayer("M6 14q14-6 26 4v40q-12-9-26-4z", 0xFF34D399),
        ArtLayer("M58 14q-14-6-26 4v40q12-9 26-4z", 0xFF059669),
        ArtLayer("M12 24q8-2 14 3M12 34q8-2 14 3M38 27q6-5 14-3", 0xFFECFDF5, stroke = 2.5f),
    )
    val MAP = listOf(
        ArtLayer("M5 14l18-7 18 7 18-7v43l-18 7-18-7-18 7z", 0xFFFDE68A),
        ArtLayer("M23 7v43l18 7V14z", 0xFFFBBF24),
        ArtLayer("M42 16a9 9 0 0 1 9 9c0 8-9 16-9 16s-9-8-9-16a9 9 0 0 1 9-9z", 0xFFEF4444),
        ArtLayer("M38.5 25a3.5 3.5 0 1 0 7.0 0a3.5 3.5 0 1 0 -7.0 0z", 0xFFFFFFFF),
    )
    val GLOBE = listOf(
        ArtLayer("M5 32a27 27 0 1 0 54 0a27 27 0 1 0 -54 0z", 0xFF3B82F6),
        ArtLayer("M14 18q10-12 24-10l-4 9 8 6-9 8-10-3-6 6zM38 38l13-2 3 8-10 11-7-7z", 0xFF4ADE80),
        ArtLayer("M17 20a6 6 0 1 0 12 0a6 6 0 1 0 -12 0z", 0xFFFFFFFF, alpha = 0.25f),
    )
    val NOTE = listOf(
        ArtLayer("M19 6h30a6 6 0 0 1 6 6v40a6 6 0 0 1 -6 6h-30a6 6 0 0 1 -6 -6v-40a6 6 0 0 1 6 -6z", 0xFFF87171),
        ArtLayer("M17 6h2a4 4 0 0 1 4 4v44a4 4 0 0 1 -4 4h-2a4 4 0 0 1 -4 -4v-44a4 4 0 0 1 4 -4z", 0xFFB91C1C),
        ArtLayer("M31 24l16 16M47 24L31 40", 0xFFFFFFFF, stroke = 5f),
    )
    val CUP = listOf(
        ArtLayer("M18 8h28v16a14 14 0 0 1-28 0z", 0xFFFBBF24),
        ArtLayer("M18 13H8q0 14 13 16M46 13h10q0 14-13 16", 0xFFF59E0B, stroke = 5f),
        ArtLayer("M28 37h8v12h-8zM19 49h26v9H19z", 0xFFD97706),
    )
    val BAG = listOf(
        ArtLayer("M22 16v-4a10 8 0 0 1 20 0v4", 0xFFB91C1C, stroke = 5f),
        ArtLayer("M25 14h14a14 14 0 0 1 14 14v18a14 14 0 0 1 -14 14h-14a14 14 0 0 1 -14 -14v-18a14 14 0 0 1 14 -14z", 0xFFEF4444),
        ArtLayer("M24 34h16a6 6 0 0 1 6 6v6a6 6 0 0 1 -6 6h-16a6 6 0 0 1 -6 -6v-6a6 6 0 0 1 6 -6z", 0xFFB91C1C),
    )
    val TEACHER = listOf(
        ArtLayer("M10 8h44a5 5 0 0 1 5 5v26a5 5 0 0 1 -5 5h-44a5 5 0 0 1 -5 -5v-26a5 5 0 0 1 5 -5z", 0xFF047857),
        ArtLayer("M13 20h22M13 30h14", 0xFFD1FAE5, stroke = 4f),
        ArtLayer("M36 36a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", 0xFFFBBF24),
        ArtLayer("M29 60q2-14 16-14t16 14z", 0xFF3B82F6),
    )
    val VOLCANO = listOf(
        ArtLayer("M4 58L24 24h16l20 34z", 0xFF92400E),
        ArtLayer("M24 24h16l5 10-7-3-4 10-5-11-9 4z", 0xFFF97316),
        ArtLayer("M22 13a6 6 0 1 0 12 0a6 6 0 1 0 -12 0z", 0xFF94A3B8),
        ArtLayer("M31 9a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z", 0xFFCBD5E1),
    )
    val WEATHER = listOf(
        ArtLayer("M10 22a14 14 0 1 0 28 0a14 14 0 1 0 -28 0z", 0xFFFBBF24),
        ArtLayer("M20 52a11 11 0 0 1 2-22 15 15 0 0 1 28 4 9 9 0 0 1 0 18z", 0xFFE2E8F0),
    )
    val WAVE = listOf(
        ArtLayer("M5 32a27 27 0 1 0 54 0a27 27 0 1 0 -54 0z", 0xFF0369A1),
        ArtLayer("M8 30q8-9 16 0t16 0 16 0M9 43q8-8 15 0t16 0 14 0", 0xFF7DD3FC, stroke = 5f),
    )
    val LEAF = listOf(
        ArtLayer("M10 52C6 22 28 8 56 8c2 30-16 50-46 44z", 0xFF22C55E),
        ArtLayer("M8 57L42 22", 0xFF166534, stroke = 4f),
    )
    val STARS = listOf(
        ArtLayer("M18 32a14 14 0 1 0 28 0a14 14 0 1 0 -28 0z", 0xFFA78BFA),
        ArtLayer("M4.75 41.92a29 9 -20 1 0 54.5 -19.84a29 9 -20 1 0 -54.5 19.84z", 0xFFFDE68A, stroke = 4f),
        ArtLayer("M7 11a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z", 0xFF94A3B8),
        ArtLayer("M51.5 54a2.5 2.5 0 1 0 5.0 0a2.5 2.5 0 1 0 -5.0 0z", 0xFF94A3B8),
    )
    val COMPASS = listOf(
        ArtLayer("M5 32a27 27 0 1 0 54 0a27 27 0 1 0 -54 0z", 0xFFCBD5E1),
        ArtLayer("M11 32a21 21 0 1 0 42 0a21 21 0 1 0 -42 0z", 0xFF1E293B),
        ArtLayer("M42 18L36 36 28 28z", 0xFFEF4444),
        ArtLayer("M22 46l6-18 8 8z", 0xFFF8FAFC),
    )
}

/** Plitənin məlumatı. [art] yoxdursa [emoji] göstərilir. */
class TileData(
    val title: String,
    val sub: String,
    val art: List<ArtLayer>?,
    val emoji: String = "",
    val onClick: () -> Unit,
)

@Composable
private fun Art(layers: List<ArtLayer>, modifier: Modifier) {
    val paths: List<Pair<ArtLayer, Path>> = remember(layers) { layers.map { it to PathParser().parsePathString(it.path).toPath() } }
    Canvas(modifier) {
        scale(size.width / 64f, size.height / 64f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            paths.forEach { (layer, path) ->
                val color = Color(layer.color).copy(alpha = layer.alpha)
                if (layer.stroke > 0f) drawPath(path, color, style = Stroke(layer.stroke, cap = StrokeCap.Round))
                else drawPath(path, color)
            }
        }
    }
}

/** Künclərində relyef xətləri olan plitə. */
@Composable
fun GeoTile(tile: TileData, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    val line = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
    Box(
        modifier.shadow(4.dp, shape).clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .drawBehind {
                for (i in 0..2) {
                    val start = size.width * (0.35f + 0.18f * i)
                    val end = size.height * (0.35f + 0.18f * i)
                    val curve = Path().apply {
                        moveTo(start, size.height)
                        cubicTo(start + (size.width - start) * 0.1f, end, size.width - (size.width - start) * 0.4f, size.height - (size.height - end) * 0.4f, size.width, end)
                    }
                    drawPath(curve, line, style = Stroke(1.dp.toPx()))
                }
            }
            .clickable(onClick = tile.onClick)
            .heightIn(min = 140.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 72.dp)) {
            Text(tile.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(tile.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val corner = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 8.dp)
        if (tile.art != null) Art(tile.art, corner.size(56.dp)) else Text(tile.emoji, corner, fontSize = 40.sp)
    }
}

/** Bir sətirdə iki plitə; tək qalan plitə yarım en tutur. */
@Composable
fun TileRow(tiles: List<TileData>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.forEach { GeoTile(it, Modifier.weight(1f).fillMaxHeight()) }
        if (tiles.size == 1) Spacer(Modifier.weight(1f))
    }
}
