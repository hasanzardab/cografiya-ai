package az.cografiya.ai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.logic.KnowledgeGroups
import az.cografiya.ai.ui.components.ChipRow

/** Qrupun mövzuları. Qrupda bir neçə alt-bölmə varsa (məs. Avropa / Avrasiya), yuxarıda filtr göstərilir. */
@Composable
fun KnowledgeGroupScreen(vm: AppViewModel, key: String, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val group = KnowledgeGroups.byKey(key)
    val c = content
    if (group == null) { LaunchedEffect(Unit) { onBack() }; return }
    if (c == null) return

    val inGroup = KnowledgeGroups.topicsIn(c.topics, key)
    val sections = inGroup.map { it.section }.distinct()
    var section by rememberSaveable(key) { mutableStateOf<String?>(null) }
    val shown = if (section == null) inGroup else inGroup.filter { it.section == section }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("← Bütün bölmələr", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onBack).padding(vertical = 6.dp))
                Text(group.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                if (sections.size > 1) ChipRow(sections, section, { section = it })
            }
        }
        if (shown.isEmpty()) {
            item {
                Text(
                    "Bu bölmənin mövzuları tezliklə əlavə olunacaq.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(shown, key = { it.id }) { t -> TopicCard(t, st.readProgress[t.id] ?: 0f, onClick = { onOpen(t.id) }) }
    }
}
