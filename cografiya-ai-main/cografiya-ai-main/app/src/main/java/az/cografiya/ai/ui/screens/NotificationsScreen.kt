package az.cografiya.ai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.BuildConfig
import az.cografiya.ai.data.AppUpdate
import az.cografiya.ai.data.News
import az.cografiya.ai.data.fetchUpdate
import az.cografiya.ai.logic.DailyFact
import az.cografiya.ai.logic.Games
import az.cografiya.ai.notify.NotifPrefs

/** Zəng bölməsi: günün «Bilirsinizmi?» faktı, tətbiq yeniləməsi və saytdakı yeniliklər. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(vm: AppViewModel, onBack: () -> Unit, onOpenGame: (String) -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val uri = LocalUriHandler.current
    val fact = remember(content) { content?.let { DailyFact.pick(it.facts) } }
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    val seen = remember { NotifPrefs.seenNews(ctx) }
    LaunchedEffect(Unit) { News.refresh(); update = fetchUpdate(BuildConfig.VERSION_CODE) }
    LaunchedEffect(News.items, fact) {
        NotifPrefs.setSeenNews(ctx, NotifPrefs.seenNews(ctx) + News.items.map { it.id } + "fact:${DailyFact.today()}")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bildirişlər", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } },
            )
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (fact != null) item { FactCard(fact.text) }
            update?.let { u ->
                item { NewsRow("⬆️ Yeni versiya var", "Yükləmək üçün toxun", true) { uri.openUri(u.url) } }
            }
            News.items.groupBy { it.group }.forEach { (group, list) ->
                item { Text(group, Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                items(list, key = { it.id }) { n ->
                    NewsRow(n.title, n.date.split("-").reversed().joinToString("."), n.id !in seen) {
                        val game = Games.byId(n.url.substringAfterLast('/').removeSuffix(".html"))
                        if (game != null) onOpenGame(game.id) else runCatching { uri.openUri(n.url) }
                    }
                }
            }
            if (News.items.isEmpty()) item { Text("Yeniliklər internet olanda görünəcək.", Modifier.padding(horizontal = 20.dp)) }
        }
    }
}

@Composable
private fun NewsRow(title: String, sub: String, fresh: Boolean, onClick: () -> Unit) {
    Card(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp)) {
            Text((if (fresh) "🔵 " else "") + title, style = MaterialTheme.typography.titleSmall)
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
