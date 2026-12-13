package az.cografiya.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.logic.TestEngine
import az.cografiya.ai.logic.Txt
import az.cografiya.ai.ui.components.MdText
import az.cografiya.ai.ui.components.SectionTitle
import az.cografiya.ai.ui.components.formatClock

/** Nəticə: bal/faiz, mövzu dəqiqliyi, səhvlərin təhlili, səhvləri təkrarla. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(vm: AppViewModel, resultId: String, onHome: () -> Unit, onRetry: () -> Unit, onMistakes: () -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val c = content
    val r = st.results.firstOrNull { it.id == resultId }
    if (c == null || r == null) {
        LaunchedEffect(Unit) { onHome() }
        return
    }
    val test = c.tests.firstOrNull { it.id == r.testId }
    val passed = TestEngine.isPassed(test, r)
    val wrong = r.answers.filter { !it.correct }
    val byTopic = r.answers.groupBy { it.topic }.map { (k, v) -> Triple(k, v.count { it.correct }, v.size) }.sortedBy { it.second.toFloat() / it.third }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nəticə") },
                navigationIcon = { IconButton(onClick = onHome) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Ana səhifə") } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = if (passed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(progress = { r.percent / 100f }, modifier = Modifier.size(120.dp), strokeWidth = 10.dp)
                        Text("${r.percent}%", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    }
                    Text("${r.correct} / ${r.total} düzgün · ${formatClock(r.durationSec)}", style = MaterialTheme.typography.titleMedium)
                    Text(if (passed) "Keçid balı toplandı" else "Keçid balı toplanmadı", fontWeight = FontWeight.SemiBold)
                    Text(r.title, style = MaterialTheme.typography.labelMedium)
                }
            }

            SectionTitle("Mövzu üzrə dəqiqlik")
            byTopic.forEach { (topic, ok, total) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row {
                        Text(c.categoryTitle(topic), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("$ok/$total", style = MaterialTheme.typography.labelMedium)
                    }
                    LinearProgressIndicator(progress = { ok.toFloat() / total }, modifier = Modifier.fillMaxWidth())
                }
            }

            if (wrong.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { if (vm.startFromQuestions(wrong.map { it.questionId }, "Səhvlərin təkrarı")) onRetry() },
                        modifier = Modifier.weight(1f),
                    ) { Text("Səhvləri təkrarla") }
                    OutlinedButton(onClick = onMistakes, modifier = Modifier.weight(1f)) { Text("Səhv dəftəri") }
                }
                SectionTitle("Səhvlərin təhlili (${wrong.size})")
                wrong.forEach { a ->
                    val q = c.questionIndex[a.questionId] ?: return@forEach
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MdText(q.text, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (a.chosen >= 0) "Sənin cavabın: ${Txt.optionLabel(a.chosen)}) ${q.options.getOrNull(a.chosen).orEmpty()}" else "Cavab verilməyib",
                                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                            )
                            Text("Düzgün cavab: ${Txt.optionLabel(q.answer)}) ${q.options[q.answer]}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            q.explanation?.let { MdText(it, style = MaterialTheme.typography.bodySmall) }
                            TextButton(onClick = { vm.openPanel(vm.questionPanel(q, a.chosen, true)) }) { Text("Niyə belədir? (AI)") }
                        }
                    }
                }
            } else {
                Text("Əla! Bütün cavablar düzgündür.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
