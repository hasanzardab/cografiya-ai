package az.cografiya.ai.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel

/**
 * Kontekstli Sual Paneli: test/oxu içində açılan yarım-ekran AI paneli.
 * Sual, seçilmiş variant və ya mövzu mətni avtomatik kontekstdə serverə göndərilir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskSheetHost(vm: AppViewModel, onMakeTest: (String) -> Unit, onOpenTopic: (String) -> Unit) {
    val ctx by vm.panelContext.collectAsStateWithLifecycle()
    val c = ctx ?: return
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val msgs by vm.panel.msgs.collectAsStateWithLifecycle()
    val busy by vm.panel.busy.collectAsStateWithLifecycle()
    var input by remember(c) { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(msgs.size, msgs.lastOrNull()?.text?.length) {
        if (msgs.isNotEmpty()) listState.scrollToItem(msgs.lastIndex)
    }

    ModalBottomSheet(onDismissRequest = { vm.closePanel() }, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.7f).imePadding().navigationBarsPadding()) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                Text("AI Mentor", style = MaterialTheme.typography.titleMedium)
            }
            AssistChip(onClick = {}, label = { Text(c.label, maxLines = 1) }, modifier = Modifier.padding(horizontal = 12.dp))
            if (msgs.isEmpty()) {
                Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    c.suggestions.forEach { s -> SuggestionChip(onClick = { vm.askPanel(s) }, label = { Text(s) }) }
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f), state = listState,
                    contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(msgs, key = { it.id }) { m ->
                        MessageBubble(
                            m, onMakeTest = onMakeTest, onOpenTopic = onOpenTopic,
                            onRelated = { title -> vm.askPanel("$title haqqında qısa izah et") },
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                    placeholder = { Text("Sual yaz…") }, maxLines = 3, shape = MaterialTheme.shapes.large,
                )
                if (busy) {
                    FilledIconButton(onClick = { vm.panel.stop() }) { Icon(Icons.Filled.Stop, "Dayandır") }
                } else {
                    FilledIconButton(onClick = { vm.askPanel(input); input = "" }, enabled = input.isNotBlank()) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Göndər")
                    }
                }
            }
        }
    }
}
