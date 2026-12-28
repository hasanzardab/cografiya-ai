package az.cografiya.ai.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import az.cografiya.ai.data.AssetSync

@Composable
fun SimulationsScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val v = AssetSync.version.intValue
    val list = remember(v) { AssetSync.simulations(ctx) }
    BackHandler { onBack() }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Simulyasiyalar", style = MaterialTheme.typography.headlineSmall) }
        if (list.isEmpty()) item { Text("Hələ simulyasiya yoxdur. Yeniləmək üçün aşağı çəkin.") }
        items(list) { (id, title) ->
            Card(onClick = { onOpen("sim:$id") }, modifier = Modifier.fillMaxWidth()) { Text(title, Modifier.padding(16.dp)) }
        }
    }
}
