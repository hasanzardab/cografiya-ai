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
import az.cografiya.ai.ui.components.ColorCard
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
                ColorCard(g.key, g.emoji, if (n == 0) "Tezliklə" else "$n mövzu", g.title, "Bölməni aç ›", Modifier.fillMaxWidth()) { onOpenGroup(g.key) }
            }
        }
    }
}

/** Bir mövzunun kartı (qrup ekranında və axtarış nəticələrində). */
@Composable
internal fun TopicCard(t: Topic, progress: Float, onClick: () -> Unit) {
    ColorCard(
        t.section, "📘", "${t.section}${if (t.grade.isNotBlank()) " · ${t.grade}" else ""}", t.title,
        "${t.readMin} dəq oxu" + if (progress > 0f) " · ${(progress * 100).toInt()}% oxunub" else "",
        Modifier.fillMaxWidth(), onClick = onClick,
    )
}
