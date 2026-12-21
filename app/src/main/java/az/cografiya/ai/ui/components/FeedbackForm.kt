package az.cografiya.ai.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import az.cografiya.ai.BuildConfig
import az.cografiya.ai.data.SupabaseAuth
import android.net.Uri
import kotlinx.coroutines.launch

/** Xəta, təklif və rəy göndərmə forması. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackForm(defaultContact: String) {
    var kind by rememberSaveable { mutableStateOf("Xəta") }
    var message by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf(defaultContact) }
    var sending by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Xəta", "Təklif", "Rəy", "Digər").forEach { k ->
            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k) })
        }
    }
    OutlinedTextField(
        value = message, onValueChange = { message = it.take(2000); status = null },
        label = { Text("Mesajınız") }, minLines = 4, modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = contact, onValueChange = { contact = it.take(120) },
        label = { Text("E-poçt (cavab üçün, istəyə bağlı)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = {
            sending = true; status = null; failed = false
            scope.launch {
                SupabaseAuth.sendFeedback(kind, message.trim(), contact.trim(), BuildConfig.VERSION_NAME)
                    .onSuccess { message = ""; status = "Göndərildi. Təşəkkür edirik!" }
                    .onFailure { failed = true; status = it.message }
                sending = false
            }
        },
        enabled = !sending && message.trim().length >= 3,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(if (sending) "Göndərilir…" else "Göndər") }
    status?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
    }
    if (failed) {
        TextButton(onClick = {
            uri.openUri("mailto:info@cografiya.org?subject=" + Uri.encode(kind) + "&body=" + Uri.encode(message))
        }) { Text("E-poçtla göndər") }
    }
}
