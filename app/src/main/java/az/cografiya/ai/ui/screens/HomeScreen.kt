package az.cografiya.ai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.logic.Analytics
import az.cografiya.ai.ui.components.SectionTitle
import az.cografiya.ai.ui.components.StatCard
import az.cografiya.ai.ui.components.formatDate
import java.time.LocalDate

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onQuick: () -> Unit,
    onWeakTopic: (String) -> Unit,
    onOpenResult: (String) -> Unit,
    onMistakes: () -> Unit,
) {
    val st by vm.state.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val c = content ?: return
    val stats = remember(st.results) { Analytics.topicStats(st.results) }
    val weak = remember(stats) { Analytics.weakest(stats) }
    val today = LocalDate.now()
    val streak = Analytics.streak(st.activeDays, today)
    val doneToday = today.toString() in st.activeDays
    val openMistakes = st.mistakes.count { !it.mastered }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Coğrafiya AI", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("İmtahana hazırlıq paneli", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionTitle("Hədəf")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("MİQ", "KSQ", "BSQ").forEach { g ->
                        FilterChip(selected = st.goal == g, onClick = { vm.setGoal(g) }, label = { Text(g) })
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.LocalFireDepartment, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(36.dp))
                    Column {
                        Text("$streak gün ardıcıl", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (doneToday) "Bu gün məşq tamamlandı" else "Bu gün bir məşq et və seriyanı qoru",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Lightbulb, null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Zəif mövzu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (weak == null) {
                        Text("Zəif mövzunu müəyyən etmək üçün bir neçə test həll et.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("${c.categoryTitle(weak.topic)} — dəqiqlik ${(weak.accuracy * 100).toInt()}% (${weak.correct}/${weak.total})", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { onWeakTopic(weak.topic) }) { Text("Sürətli təkrar (5 sual)") }
                    }
                }
            }
        }
        item {
            Button(onClick = onQuick, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Icon(Icons.Filled.Bolt, null)
                Spacer(Modifier.width(8.dp))
                Text("Sürətli 10 sual (${st.goal})", style = MaterialTheme.typography.titleMedium)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("${st.results.size}", "Test", Modifier.weight(1f))
                StatCard("${Analytics.averagePercent(st.results)}%", "Orta bal", Modifier.weight(1f))
                StatCard("${Analytics.totalAnswered(st.results)}", "Sual", Modifier.weight(1f))
            }
        }
        if (openMistakes > 0) {
            item {
                Card(Modifier.fillMaxWidth().clickable(onClick = onMistakes), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Səhv dəftəri: $openMistakes sual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Təkrarla və ya mini-test yarat", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item { SectionTitle("Son testlər") }
        if (st.results.isEmpty()) {
            item { Text("Hələ test həll edilməyib.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(st.results.take(5), key = { it.id }) { r ->
            Card(Modifier.fillMaxWidth().clickable { onOpenResult(r.id) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(formatDate(r.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${r.percent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
