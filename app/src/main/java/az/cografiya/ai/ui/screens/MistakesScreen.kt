package az.cografiya.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.logic.Txt
import az.cografiya.ai.ui.components.MdText

/** Səhv dəftəri: yanlış cavablanmış suallar; təkrar və yeni mini-test yaratma. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MistakesScreen(vm: AppViewModel, onBack: () -> Unit, onStart: () -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val c = content
    if (c == null) { LaunchedEffect(Unit) { onBack() }; return }
    val open = st.mistakes.filter { !it.mastered }.sortedByDescending { it.lastWrong }
    val mastered = st.mistakes.count { it.mastered }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Səhv dəftəri") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } },
            )
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${open.size} açıq səhv · $mastered mənimsənilib", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = { if (vm.startMistakeQuiz(10)) onStart() },
                        enabled = open.isNotEmpty(), modifier = Modifier.fillMaxWidth(),
                    ) { Text("Səhvlərdən mini-test yarat (10)") }
                }
            }
            if (open.isEmpty()) item { Text("Səhv dəftəri boşdur. Bir neçə test həll et!", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(open, key = { it.questionId }) { m ->
                val q = c.questionIndex[m.questionId] ?: return@items
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${c.categoryTitle(q.topic)} · ${m.count} dəfə səhv", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        MdText(q.text, style = MaterialTheme.typography.titleSmall)
                        Text("Düzgün cavab: ${Txt.optionLabel(q.answer)}) ${q.options[q.answer]}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        q.explanation?.let { MdText(it, style = MaterialTheme.typography.bodySmall) }
                        TextButton(onClick = { vm.openPanel(vm.questionPanel(q, null, true)) }) { Text("AI-yə soruş") }
                    }
                }
            }
        }
    }
}
