package az.cografiya.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.TestDef
import az.cografiya.ai.logic.TestEngine
import az.cografiya.ai.ui.components.ChipRow
import az.cografiya.ai.ui.components.SectionTitle

/** Test mərkəzi: rejim / çətinlik / vaxt filtrləri və test kartları. */
@Composable
fun TestsScreen(vm: AppViewModel, onStart: (TestDef, Boolean, Boolean) -> Unit, onMistakes: () -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val c = content ?: return
    var practice by rememberSaveable { mutableStateOf(true) }   // true = Məşq (dərhal izah), false = İmtahan
    var timed by rememberSaveable { mutableStateOf(false) }
    var level by rememberSaveable { mutableStateOf<String?>(null) }
    var kind by rememberSaveable { mutableStateOf<String?>(null) }

    val tests = remember(c, level, kind) {
        TestEngine.filterTests(c.tests, level).filter { kind == null || it.kind == kind }
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Test mərkəzi", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Rejim", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = practice, onClick = { practice = true }, label = { Text("Məşq (dərhal izah)") })
                    FilterChip(selected = !practice, onClick = { practice = false }, label = { Text("İmtahan") })
                }
                Text("Vaxt", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !timed, onClick = { timed = false }, label = { Text("Limitsiz") })
                    FilterChip(selected = timed, onClick = { timed = true }, label = { Text("Vaxtlı") })
                }
                Text("Çətinlik", style = MaterialTheme.typography.labelLarge)
                ChipRow(c.tests.map { it.level }.distinct(), level, { level = it })
                Text("Növ", style = MaterialTheme.typography.labelLarge)
                ChipRow(c.tests.map { it.kind }.distinct(), kind, { kind = it })
            }
        }
        item {
            val open = st.mistakes.count { !it.mastered }
            if (open > 0) OutlinedButton(onClick = onMistakes, modifier = Modifier.fillMaxWidth()) { Text("Səhv dəftəri ($open)") }
        }
        item { SectionTitle("Testlər (${tests.size})") }
        items(tests, key = { it.id }) { t ->
            val best = st.results.filter { it.testId == t.id }.maxOfOrNull { it.percent }
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(onClick = {}, label = { Text(t.kind) })
                        AssistChip(onClick = {}, label = { Text(t.level) })
                    }
                    Text(t.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val min = if (t.timeSec > 0) "${t.timeSec / 60} dəq" else "vaxtsız"
                    Text("${t.questions.size} sual · $min" + (best?.let { " · ən yaxşı: $it%" } ?: ""), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (t.desc.isNotBlank()) Text(t.desc, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                    Button(onClick = { onStart(t, practice, timed) }) { Text(if (practice) "Məşqə başla" else "İmtahana başla") }
                }
            }
        }
    }
}
