package az.cografiya.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PALETTE = listOf(
    0xFF0F766E to 0xFF155E75, 0xFF1D4ED8 to 0xFF1E3A8A, 0xFFB91C1C to 0xFF7F1D1D, 0xFFB45309 to 0xFF7C2D12,
    0xFF6D28D9 to 0xFF4C1D95, 0xFF0369A1 to 0xFF0C4A6E, 0xFF15803D to 0xFF14532D, 0xFFBE185D to 0xFF831843,
)

internal fun cardGradient(seed: String): List<Color> {
    val (from, to) = PALETTE[Math.floorMod(seed.hashCode(), PALETTE.size)]
    return listOf(Color(from), Color(to))
}

/** Saytdakı kimi rəngli gradient kart. Rəng [seed] açarından seçilir, ona görə hər dəfə eyni qalır. */
@Composable
fun ColorCard(
    seed: String,
    emoji: String,
    label: String,
    title: String,
    meta: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    onClick: () -> Unit,
) {
    val (from, to) = PALETTE[Math.floorMod(seed.hashCode(), PALETTE.size)]
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier.shadow(8.dp, shape).clip(shape)
            .background(Brush.linearGradient(listOf(Color(from), Color(to))))
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.align(Alignment.TopEnd).offset(x = 28.dp, y = (-28).dp).size(100.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(emoji, fontSize = 28.sp)
            Text(label, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(title, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!description.isNullOrBlank()) {
                Text(description, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Text(meta, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/** Yığcam blok (təqribən 1 sm): yalnız ikon, ad və «Aç». */
@Composable
fun SlimCard(seed: String, emoji: String, title: String, modifier: Modifier = Modifier, action: String = "Aç ›", onClick: () -> Unit) {
    val (from, to) = PALETTE[Math.floorMod(seed.hashCode(), PALETTE.size)]
    val shape = RoundedCornerShape(16.dp)
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth().shadow(4.dp, shape).clip(shape)
            .background(Brush.linearGradient(listOf(Color(from), Color(to))))
            .clickable(onClick = onClick)
            .heightIn(min = 63.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(emoji, fontSize = 24.sp)
        Text(title, Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(action, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}
