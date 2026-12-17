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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.Topic
import az.cografiya.ai.logic.KnowledgeGroups

/**
 * Məlumat bazası: qruplar alt-alta → qrupun mövzuları → mövzu.
 * Axtarışa yazanda qruplar yox, bütün uyğun mövzular düz siyahı ilə göstərilir.
 */
@Composable
fun KnowledgeScreen(vm: AppViewModel, onOpen: (String) -> Unit, onOpenGroup: (String) -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val c = content ?: return
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()
    val found = remember(c, q) {
        if (q.isEmpty()) emptyList()
        else c.topics.filter { it.title.lowercase().contains(q) || it.summary.lowercase().contains(q) }
    }
    // Boş "Materiklər və regionlar" qrupu gizlədilir; digər qruplar boş olsa da "Tezliklə" ilə görünür.
    val groups = KnowledgeGroups.ALL.filter { g -> g.key != KnowledgeGroups.OTHER || KnowledgeGroups.topicsIn(c.topics, g.key).isNotEmpty() }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text("MƏLUMAT BAZASI", fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Black, color = BlueA)
                Text("Mövzular (${c.topics.size})", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Text("Bölməni seçin və ya mövzu axtarın.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) }, placeholder = { Text("Mövzu axtar…") },
                shape = MaterialTheme.shapes.large,
            )
        }
        if (q.isNotEmpty()) {
            items(found, key = { it.id }) { t -> TopicCard(t, st.readProgress[t.id] ?: 0f, onClick = { onOpen(t.id) }) }
            if (found.isEmpty()) item { Text("Heç nə tapılmadı.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(groups, key = { it.key }) { g ->
                val n = KnowledgeGroups.topicsIn(c.topics, g.key).size
                ExamCard(Modifier.fillMaxWidth(), onClick = { onOpenGroup(g.key) }) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        IconTile(g.emoji)
                        Text(g.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            if (n == 0) "Tezliklə" else "$n mövzu",
                            fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            color = if (n == 0) MaterialTheme.colorScheme.onSurfaceVariant else BlueA,
                        )
                        Text("›", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Bir mövzunun kartı (qrup ekranında və axtarış nəticələrində). */
@Composable
internal fun TopicCard(t: Topic, progress: Float, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${t.section}${if (t.grade.isNotBlank()) " · ${t.grade}" else ""} · ${t.readMin} dəq", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(t.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (t.summary.isNotBlank()) Text(t.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (progress > 0f) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.weight(1f))
                    Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
