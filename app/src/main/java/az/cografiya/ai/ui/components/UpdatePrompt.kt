package az.cografiya.ai.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import az.cografiya.ai.BuildConfig
import az.cografiya.ai.data.AppUpdate
import az.cografiya.ai.data.fetchUpdate

@Composable
fun UpdatePrompt() {
    val ctx = LocalContext.current
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var dismissed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { update = fetchUpdate(BuildConfig.VERSION_CODE) }
    val u = update
    if (u != null && !dismissed) {
        AlertDialog(
            onDismissRequest = { dismissed = true },
            title = { Text("Yeni versiya mövcuddur") },
            text = { Text(if (u.notes.isBlank()) "Tətbiqin yeni versiyasını yükləyin." else u.notes.trim()) },
            confirmButton = {
                TextButton(onClick = {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.url)))
                    dismissed = true
                }) { Text("Yenilə") }
            },
            dismissButton = { TextButton(onClick = { dismissed = true }) { Text("Sonra") } },
        )
    }
}
