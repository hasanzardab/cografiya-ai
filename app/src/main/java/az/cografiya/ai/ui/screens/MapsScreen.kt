package az.cografiya.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.MapItem
import az.cografiya.ai.ui.components.ColorCard

internal fun mapEmoji(m: MapItem): String = when (m.icon) {
    "mountain" -> "🌋"
    "pickaxe" -> "⛏️"
    "chart-pie" -> "📊"
    "map", "map-pin" -> "🗺️"
    "sun-snow", "calendar", "sun" -> "🌦️"
    "orbit", "globe" -> "🪐"
    "moon" -> "🌙"
    else -> "🗺️"
}

/** Xəritələr siyahısı (test siyahısı kimi kartlar). Kartı açanda baxış ekranı açılır. */
@Composable
fun MapsScreen(vm: AppViewModel, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val content by vm.content.collectAsStateWithLifecycle()
    val maps = content?.maps ?: return

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("İNTERAKTİV XƏRİTƏLƏR", fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Black, color = BlueA)
                Text("Xəritələr (${maps.count { it.src != null }})", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Text("Aç, böyüt, yüklə və paylaş. Şəkil xəritələri internetsiz də açılır.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (maps.isEmpty()) item { Text("Xəritə siyahısı boşdur.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(maps, key = { it.id }) { m ->
            val isLink = m.src == null && m.local == null && !m.url.isNullOrBlank()
            val label = listOf(m.tag, if (m.src != null) "oflayn" else "").filter { it.isNotBlank() }.joinToString(" · ").uppercase()
            ColorCard(
                seed = m.id, emoji = mapEmoji(m), label = label, title = m.title,
                meta = if (isLink) "Saytda aç ↗" else "Aç →",
                modifier = Modifier.fillMaxWidth(), description = m.description,
                onClick = {
                    if (isLink) runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://cografiya.org/" + m.url.orEmpty().trimStart('/')))) }
                    else onOpen(m.id)
                },
            )
        }
    }
}
