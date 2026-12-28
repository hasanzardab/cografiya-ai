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
import az.cografiya.ai.ui.components.ColorCard

/** Bütün oyun kartları: "Hamısı" / Dağlar / Düzənliklər filtri ilə. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(onBack: () -> Unit, onOpenGame: (String) -> Unit) {
    var kind by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val v = az.cografiya.ai.data.AssetSync.version.intValue
    val extra = remember(v) { az.cografiya.ai.data.AssetSync.newGames(context) }
    val list = (Games.all + extra).filter { kind == null || it.kind == kind }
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
                ColorCard(g.id, g.emoji, g.kind, g.title, g.meta, Modifier.fillMaxWidth()) { onOpenGame(g.id) }
            }
        }
    }
}
