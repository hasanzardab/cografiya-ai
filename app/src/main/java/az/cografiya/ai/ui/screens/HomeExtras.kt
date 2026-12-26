package az.cografiya.ai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import az.cografiya.ai.data.Topic
import az.cografiya.ai.data.UserState
import az.cografiya.ai.logic.Analytics
import java.time.LocalDate

private val Side = Modifier.padding(horizontal = 16.dp).fillMaxWidth()

/** Test seriyası, orta nəticə və cavablanan sual sayı. Heç test işlənməyibsə göstərilmir. */
@Composable
fun ProgressStrip(st: UserState) {
    if (st.results.isEmpty()) return
    Card(Side, shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Row(Modifier.padding(vertical = 14.dp)) {
            Stat("🔥 ${Analytics.streak(st.activeDays, LocalDate.now())}", "gün ardıcıl")
            Stat("${Analytics.averagePercent(st.results)}%", "orta nəticə")
            Stat("${Analytics.totalAnswered(st.results)}", "sual")
        }
    }
}

@Composable
private fun RowScope.Stat(value: String, label: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Yarımçıq qalmış mövzuya bir toxunuşla qayıdış. */
@Composable
fun ContinueReading(topic: Topic, progress: Float, onOpen: () -> Unit) {
    Card(Side.clickable(onClick = onOpen), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Oxumağa davam et · ${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
            Text(topic.title, style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
    }
}
