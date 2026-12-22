package az.cografiya.ai.ui.screens

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import az.cografiya.ai.data.Question
import az.cografiya.ai.data.Topic
import az.cografiya.ai.data.UserState
import az.cografiya.ai.logic.Analytics
import java.time.LocalDate

private val Side = Modifier.padding(horizontal = 20.dp).fillMaxWidth()

/** Test seriyası, orta nəticə və cavablanan sual sayı. Heç test işlənməyibsə göstərilmir. */
@Composable
fun ProgressStrip(st: UserState) {
    if (st.results.isEmpty()) return
    Card(Side, shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Row(Modifier.padding(vertical = 14.dp)) {
            Stat("🔥 ${Analytics.streak(st.activeDays, LocalDate.now())}", "gün ardıcıl")
            Stat("${Analytics.averagePercent(st.results)}%", "orta nəticə")
            Stat("${Analytics.totalAnswered(st.results)}", "sual")
        }
    }
}

@Composable
private fun RowScope.Stat(value: String, label: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Yarımçıq qalmış mövzuya bir toxunuşla qayıdış. */
@Composable
fun ContinueReading(topic: Topic, progress: Float, onOpen: () -> Unit) {
    Card(Side.clickable(onClick = onOpen), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Oxumağa davam et · ${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
            Text(topic.title, style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Günün sualı: cavab seçiləndə dərhal düz/səhv və izah göstərilir. */
@Composable
fun DailyQuestionCard(q: Question) {
    // Cavab yadda saxlanılır ki, tətbiq yenidən açılanda da kart yığılmış qalsın.
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cg_daily", Context.MODE_PRIVATE) }
    val key = "${LocalDate.now()}:${q.id}"
    var picked by remember(key) { mutableStateOf(if (prefs.getString("key", "") == key) prefs.getInt("picked", -1) else -1) }
    var expanded by rememberSaveable(key) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Card(Side, shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest)) {
        Column(Modifier.animateContentSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (picked >= 0) {
                Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (picked == q.answer) "✅ Günün sualı: düz cavab" else "❌ Günün sualı: səhv cavab",
                        Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    Text(if (expanded) "▴" else "▾", color = colors.primary)
                }
            } else Text("Günün sualı", style = MaterialTheme.typography.labelLarge, color = colors.primary)
            if (picked < 0 || expanded) {
            Text(q.text, style = MaterialTheme.typography.titleMedium)
            q.options.forEachIndexed { i, option ->
                val done = picked >= 0
                val right = done && i == q.answer
                val wrong = done && i == picked && i != q.answer
                Surface(
                    Modifier.fillMaxWidth().clickable(enabled = !done) { picked = i; prefs.edit().putString("key", key).putInt("picked", i).apply() },
                    shape = MaterialTheme.shapes.medium,
                    color = when { right -> colors.primaryContainer; wrong -> colors.errorContainer; else -> Color.Transparent },
                    border = BorderStroke(1.dp, colors.outlineVariant),
                ) {
                    Text((if (right) "✓ " else if (wrong) "✗ " else "") + option, Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        fontWeight = if (right) FontWeight.Bold else FontWeight.Normal)
                }
            }
            if (picked >= 0) {
                Text(if (picked == q.answer) "Əla, düzdür! Sabah yeni sual gələcək." else "Bu dəfə alınmadı. Sabah yeni sual gələcək.",
                    fontWeight = FontWeight.SemiBold)
                q.explanation?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant) }
            }
            }
        }
    }
}
