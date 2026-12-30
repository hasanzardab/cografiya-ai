package az.cografiya.ai.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.News
import az.cografiya.ai.logic.DailyFact
import az.cografiya.ai.logic.Games
import az.cografiya.ai.logic.HomeLayout
import az.cografiya.ai.notify.NotifPrefs
import az.cografiya.ai.ui.components.GeoArt
import az.cografiya.ai.ui.components.TileData
import az.cografiya.ai.ui.components.TileRow
import java.time.LocalTime

private val CardShape = RoundedCornerShape(24.dp)
private val Side = Modifier.padding(horizontal = 16.dp).fillMaxWidth()

private val BLOCK_NAMES = mapOf(
    "search" to "Axtarış", "continue" to "Oxumağa davam et", "tests" to "Testlər", "knowledge" to "Mövzular",
    "maps" to "Xəritələr", "games" to "Oyunlar", "simulations" to "Simulyasiyalar", "mistakes" to "Səhv dəftəri", "exam" to "İmtahan mərkəzi",
    "progress" to "Nəticələrim",
)

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onMistakes: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onAllGames: () -> Unit,
    onTests: () -> Unit,
    onKnowledge: () -> Unit,
    onMaps: () -> Unit,
    onExam: () -> Unit,
    onSettings: () -> Unit,
    onSimulations: () -> Unit,
    onLink: (String) -> Unit,
) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { News.refresh() }
    val st by vm.state.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val c = content ?: return
    val openMistakes = st.mistakes.count { !it.mastered }
    val unfinished = st.readProgress.entries.lastOrNull { it.value in 0.05f..0.95f && it.key in c.topicById }
    val first = st.username.trim().split(Regex("\\s+")).firstOrNull().orEmpty()

    val prefs = remember { ctx.getSharedPreferences("cg_home", Context.MODE_PRIVATE) }
    var order by remember { mutableStateOf(HomeLayout.parse(prefs.getString("order", null) ?: az.cografiya.ai.logic.Cfg.homeOrder.joinToString(","))) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    fun save(v: List<String>) { order = v; prefs.edit().putString("order", v.joinToString(",")).apply() }

    val q = query.trim().lowercase()
    val found = remember(c, q) {
        if (q.isEmpty()) emptyList()
        else c.topics.filter { it.title.lowercase().contains(q) || it.summary.lowercase().contains(q) }.take(20)
    }

    az.cografiya.ai.data.AssetSync.version.intValue

    // Admin paneldə blok əlavə olunanda və ya silinəndə siyahı yenilənir.
    val blocks = HomeLayout.parse(order.joinToString(","))
    val custom = az.cografiya.ai.logic.Cfg.homeCustom.associateBy { it.id }

    fun tile(id: String): TileData = when (id) {
        "tests" -> TileData("Testlər", "${c.tests.size} test · ${c.tests.sumOf { it.questions.size }} sual", GeoArt.TEST, onClick = onTests)
        "knowledge" -> TileData("Mövzular", "${c.topics.size} mövzu", GeoArt.BOOK, onClick = onKnowledge)
        "maps" -> TileData("Xəritələr", "${c.maps.count { it.src != null }} xəritə", GeoArt.MAP, onClick = onMaps)
        "games" -> TileData("Oyunlar", "${Games.all.size + az.cografiya.ai.data.AssetSync.newGames(ctx).size} oyun", GeoArt.GLOBE, onClick = onAllGames)
        "simulations" -> TileData("Simulyasiyalar", "${az.cografiya.ai.data.AssetSync.simulations(ctx).size} simulyasiya", GeoArt.GLOBE, onClick = onSimulations)
        "mistakes" -> TileData("Səhv dəftəri", "$openMistakes sual", GeoArt.NOTE, onClick = onMistakes)
        else -> TileData("İmtahan mərkəzi", "Kodla yarış", GeoArt.CUP, onClick = onExam)
    }

    val visible = blocks.filter {
        if (it in az.cografiya.ai.logic.Cfg.homeHidden) false else when (it) {
            "continue" -> unfinished != null
            "progress" -> st.results.isNotEmpty()
            else -> true
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp + az.cografiya.ai.ui.components.LocalNavBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") { HomeHeader(first, onSettings) }
        val cfg = az.cografiya.ai.logic.Cfg
        if (cfg.noticeText.isNotBlank()) item(key = "notice") {
            Card(Side) {
                Column(Modifier.padding(16.dp)) {
                    Text(cfg.noticeTitle, style = MaterialTheme.typography.titleMedium)
                    Text(cfg.noticeText)
                }
            }
        }
        if (editing) {
            item(key = "edit-title") {
                Row(Side, verticalAlignment = Alignment.CenterVertically) {
                    Text("Blokların sırası", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { save(HomeLayout.DEFAULT) }) { Text("Sıfırla") }
                    Button(onClick = { editing = false }) { Text("Hazır") }
                }
            }
            itemsIndexed(blocks, key = { _, id -> "edit-$id" }) { i, id ->
                Card(Side, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                    Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(BLOCK_NAMES[id] ?: custom[id]?.title.orEmpty(), Modifier.weight(1f))
                        IconButton(onClick = { save(HomeLayout.move(blocks, id, -1)) }, enabled = i > 0) {
                            Icon(Icons.Filled.KeyboardArrowUp, "Yuxarı")
                        }
                        IconButton(onClick = { save(HomeLayout.move(blocks, id, 1)) }, enabled = i < blocks.lastIndex) {
                            Icon(Icons.Filled.KeyboardArrowDown, "Aşağı")
                        }
                    }
                }
            }
        } else {
            items(HomeLayout.rows(visible), key = { it.joinToString("+") }) { row ->
                when (row.first()) {
                    "search" -> Column(Side, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                            leadingIcon = { Icon(Icons.Filled.Search, null) }, placeholder = { Text("Mövzu axtar") },
                            shape = CircleShape,
                        )
                        found.forEach { t -> TopicCard(t, st.readProgress[t.id] ?: 0f, onClick = { onOpenTopic(t.id) }) }
                        if (q.isNotEmpty() && found.isEmpty()) Text("Heç nə tapılmadı.")
                    }
                    "continue" -> if (unfinished != null) {
                        ContinueReading(c.topicById.getValue(unfinished.key), unfinished.value) { onOpenTopic(unfinished.key) }
                    }
                    "progress" -> ProgressStrip(st)
                    in custom -> custom.getValue(row.first()).let { b ->
                        Card(Side.clickable(enabled = b.link.isNotBlank()) { onLink(b.link) }) {
                            Column(Modifier.padding(16.dp)) {
                                Text(b.title, style = MaterialTheme.typography.titleMedium)
                                if (b.text.isNotBlank()) Text(b.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    else -> TileRow(row.map { tile(it) }, Modifier.padding(horizontal = 16.dp))
                }
            }
            item(key = "edit-button") {
                TextButton(onClick = { editing = true }, modifier = Side) { Text("Blokların yerini dəyiş") }
            }
        }
    }
}


@Composable
internal fun FactCard(text: String) {
    Column(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().shadow(8.dp, CardShape, ambientColor = AccentA, spotColor = AccentA).clip(CardShape)
            .background(Brush.linearGradient(listOf(AccentA, AccentB))).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Public, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text("Bilirsinizmi?", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            Text(DailyFact.label(), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
        }
        Text(text, color = Color.White, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun HomeHeader(first: String, onSettings: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Side, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "Coğrafiya.org",
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val hello = when (LocalTime.now().hour) { in 5..11 -> "Sabahın xeyir"; in 12..17 -> "Günortan xeyir"; in 18..22 -> "Axşamın xeyir"; else -> "Gecən xeyrə" }
            Text(if (first.isEmpty()) "Coğrafiyanı kəşf etməyə başla" else "$hello, $first!", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(colors.surfaceContainerLowest).clickable(onClick = onSettings),
            contentAlignment = Alignment.Center,
        ) {
            if (first.isNotEmpty()) Text(first.first().uppercase(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            else Icon(Icons.Filled.Person, "Profil və sazlamalar")
        }
    }
}
