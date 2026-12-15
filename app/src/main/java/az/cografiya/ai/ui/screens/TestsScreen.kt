package az.cografiya.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.TestDef
import az.cografiya.ai.ui.components.SectionTitle

/** Test mərkəzi: yığcam test kartları. */
@Composable
fun TestsScreen(vm: AppViewModel, onStart: (TestDef, Boolean, Boolean) -> Unit, onMistakes: () -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val c = content ?: return
    // Rejim, vaxt, çətinlik və növ seçimləri ləğv edildi: həmişə məşq rejimi, vaxtsız, bütün testlər.
    val practice = true
    val timed = false
    val tests = c.tests

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            val open = st.mistakes.count { !it.mastered }
            if (open > 0) OutlinedButton(onClick = onMistakes, modifier = Modifier.fillMaxWidth()) { Text("Səhv dəftəri ($open)") }
        }
        item { SectionTitle("Testlər (${tests.size})") }
        items(tests, key = { it.id }) { t ->
            val best = st.results.filter { it.testId == t.id }.maxOfOrNull { it.percent }
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(onClick = {}, label = { Text(t.kind, style = MaterialTheme.typography.labelMedium) }, modifier = Modifier.height(28.dp))
                        AssistChip(onClick = {}, label = { Text(t.level, style = MaterialTheme.typography.labelMedium) }, modifier = Modifier.height(28.dp))
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { onStart(t, practice, timed) },
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp),
                        ) { Text("Başla") }
                    }
                    Text(t.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    val min = if (t.timeSec > 0) "${t.timeSec / 60} dəq" else "vaxtsız"
                    Text("${t.questions.size} sual · $min" + (best?.let { " · ən yaxşı: $it%" } ?: ""), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
