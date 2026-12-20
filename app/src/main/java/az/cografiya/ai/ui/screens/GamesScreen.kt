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
import az.cografiya.ai.logic.Games
import az.cografiya.ai.ui.components.ChipRow

/** Bütün oyun kartları: "Hamısı" / Dağlar / Düzənliklər filtri ilə. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(onBack: () -> Unit, onOpenGame: (String) -> Unit) {
    var kind by remember { mutableStateOf<String?>(null) }
    val list = Games.all.filter { kind == null || it.kind == kind }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Oyunlar", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } },
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { ChipRow(Games.kinds, kind, { kind = it }) }
            items(list, key = { it.id }) { g ->
                Card(onClick = { onOpenGame(g.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${g.emoji} OYUN · ${g.kind.uppercase()}", style = MaterialTheme.typography.labelSmall, color = BlueA)
                        Text(g.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${g.count} ${g.unit} · internetsiz", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
