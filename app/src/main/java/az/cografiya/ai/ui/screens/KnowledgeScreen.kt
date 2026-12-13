package az.cografiya.ai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.ui.components.ChipRow

/** Məlumat bazası: axtarış + bölmə filtri + mövzu kartları. */
@Composable
fun KnowledgeScreen(vm: AppViewModel, onOpen: (String) -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val c = content ?: return
    var query by rememberSaveable { mutableStateOf("") }
    var section by rememberSaveable { mutableStateOf<String?>(null) }
    val topics = remember(c, query, section) {
        val q = query.trim().lowercase()
        c.topics.filter { t ->
            (section == null || t.section == section) &&
                (q.isEmpty() || t.title.lowercase().contains(q) || t.summary.lowercase().contains(q))
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Məlumat bazası", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) }, placeholder = { Text("Mövzu axtar…") },
                shape = MaterialTheme.shapes.large,
            )
        }
        item { ChipRow(c.topics.map { it.section }.distinct(), section, { section = it }) }
        items(topics, key = { it.id }) { t ->
            val p = st.readProgress[t.id] ?: 0f
            Card(Modifier.fillMaxWidth().clickable { onOpen(t.id) }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${t.section}${if (t.grade.isNotBlank()) " · ${t.grade}" else ""} · ${t.readMin} dəq", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(t.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (t.summary.isNotBlank()) Text(t.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (p > 0f) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LinearProgressIndicator(progress = { p }, modifier = Modifier.weight(1f))
                            Text("${(p * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        if (topics.isEmpty()) item { Text("Heç nə tapılmadı.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
