package az.cografiya.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.Block
import az.cografiya.ai.data.Topic
import az.cografiya.ai.ui.components.MdText
import coil.compose.AsyncImage

/** Oxu ekranı: mövzu başlığı, tərəqqi zolağı, A-/A+ və bloklar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicScreen(vm: AppViewModel, topicId: String, onBack: () -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val topic: Topic = content?.topicById?.get(topicId) ?: run {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val scale = st.fontScale
    val listState = rememberLazyListState()
    val progress by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            if (info.totalItemsCount == 0) 0f
            else ((info.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1f) / info.totalItemsCount
        }
    }
    LaunchedEffect(progress) { vm.setReadProgress(topic.id, progress) }

    val body = TextStyle(fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp)

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(topic.title, maxLines = 1) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") } },
                    actions = {
                        TextButton(onClick = { vm.setFontScale(scale - 0.1f) }) { Text("A-") }
                        TextButton(onClick = { vm.setFontScale(scale + 0.1f) }) { Text("A+", fontWeight = FontWeight.Bold) }
                    },
                )
                LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            }
        },
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad), state = listState,
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(topic.blocks) { _, b -> BlockView(b, body, scale) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun BlockView(b: Block, body: TextStyle, scale: Float) {
    when (b.type) {
        "h" -> Text(b.text.orEmpty(), style = MaterialTheme.typography.titleLarge.copy(fontSize = (20 * scale).sp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
        "p" -> MdText(b.text.orEmpty(), style = body)
        "list" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            b.items.orEmpty().forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•", style = body)
                    MdText(item, Modifier.weight(1f), style = body)
                }
            }
        }
        "term" -> Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(14.dp).fillMaxWidth()) {
                Text(b.term.orEmpty(), style = body, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                MdText(b.definition.orEmpty(), style = body)
            }
        }
        "table" -> TableBlock(b, body)
        "image" -> if (!b.src.isNullOrBlank()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AsyncImage(model = b.src, contentDescription = b.alt ?: b.caption, modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
            if (!b.caption.isNullOrBlank()) Text(b.caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TableBlock(b: Block, body: TextStyle) {
    // Köhnə yazılarda qalmış kənar "|" boş sütunlarını və "|---|" sətrini təmizləyir
    val raw = (listOf(b.headers.orEmpty()) + b.rows.orEmpty())
        .filterNot { r -> r.isNotEmpty() && r.all { it.matches(Regex(":?-*:?")) } && r.any { "---" in it } }
    val outerPipes = raw.isNotEmpty() && raw.all { it.size > 2 && it.first().isBlank() && it.last().isBlank() }
    val table = if (outerPipes) raw.map { it.subList(1, it.size - 1) } else raw
    val headers = table.firstOrNull().orEmpty()
    val rows = table.drop(1)
    val columns = table.maxOfOrNull { it.size } ?: 0
    val small = body.copy(fontSize = body.fontSize * 0.9f, lineHeight = body.lineHeight * 0.9f)
    // Sütunun eni mətnin uzunluğuna görə bölünür
    val weights = List(columns) { c ->
        table.maxOf { it.getOrNull(c)?.length ?: 0 }.coerceIn(12, 40).toFloat()
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val total = weights.sum()
            val widths = weights.map { (maxWidth * (it / total)).coerceAtLeast(100.dp) }
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                if (headers.isNotEmpty()) {
                    Row(Modifier.height(IntrinsicSize.Min).background(MaterialTheme.colorScheme.primaryContainer)) {
                        widths.forEachIndexed { c, w -> Box(Modifier.width(w).fillMaxHeight().padding(8.dp)) { Text(headers.getOrElse(c) { "" }, style = small, fontWeight = FontWeight.Bold) } }
                    }
                }
                rows.forEachIndexed { i, r ->
                    Row(Modifier.height(IntrinsicSize.Min).background(if (i % 2 == 0) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                        widths.forEachIndexed { c, w -> Box(Modifier.width(w).fillMaxHeight().padding(8.dp)) { MdText(r.getOrElse(c) { "" }, style = small) } }
                    }
                }
            }
        }
        if (!b.caption.isNullOrBlank()) Text(b.caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
