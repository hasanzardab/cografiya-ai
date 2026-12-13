package az.cografiya.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.ui.components.MessageBubble

private val SUGGESTIONS = listOf(
    "Litosfer nədir?", "Miqyas necə hesablanır?", "Saat qurşaqları necə işləyir?", "MİQ-ə necə hazırlaşım?",
)

/** AI Mentor — tam çat ekranı. */
@Composable
fun MentorScreen(vm: AppViewModel, onMakeTest: (String) -> Unit, onOpenTopic: (String) -> Unit) {
    val session = vm.mentor
    val msgs by session.msgs.collectAsStateWithLifecycle()
    val busy by session.busy.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(msgs.size, msgs.lastOrNull()?.text?.length) {
        if (msgs.isNotEmpty()) listState.scrollToItem(msgs.lastIndex)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("AI Mentor", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Coğrafiya üzrə sual-cavab", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (msgs.isNotEmpty()) IconButton(onClick = { session.clear() }) { Icon(Icons.Filled.Delete, "Söhbəti təmizlə") }
        }
        if (msgs.isEmpty()) {
            Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Nə öyrənmək istəyirsən?", style = MaterialTheme.typography.titleMedium)
                SUGGESTIONS.forEach { s -> SuggestionChip(onClick = { session.ask(s) }, label = { Text(s) }) }
            }
        } else {
            LazyColumn(
                Modifier.weight(1f), state = listState,
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(msgs, key = { it.id }) { m ->
                    MessageBubble(
                        m, onMakeTest = onMakeTest, onOpenTopic = onOpenTopic,
                        onRelated = { title -> session.ask("$title haqqında qısa izah et") },
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                placeholder = { Text("Sual yaz…") }, maxLines = 4, shape = MaterialTheme.shapes.large,
            )
            if (busy) {
                FilledIconButton(onClick = { session.stop() }) { Icon(Icons.Filled.Stop, "Dayandır") }
            } else {
                FilledIconButton(onClick = { session.ask(input); input = "" }, enabled = input.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.Send, "Göndər")
                }
            }
        }
    }
}
