package az.cografiya.ai.ui.screens

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.logic.DailyFact
import az.cografiya.ai.logic.DailyQuestion
import java.time.LocalTime
import az.cografiya.ai.logic.Games
import az.cografiya.ai.ui.components.ColorCard
import az.cografiya.ai.ui.components.SectionTitle

private val CardShape = RoundedCornerShape(24.dp)

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onMistakes: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onAllTopics: () -> Unit,
    onOpenGame: (String) -> Unit,
    onAllGames: () -> Unit,
    onSettings: () -> Unit,
) {
    val st by vm.state.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val c = content ?: return
    val openMistakes = st.mistakes.count { !it.mastered }
    val fact = remember(c) { DailyFact.pick(c.facts) }
    val question = remember(c) { DailyQuestion.pick(c.allQuestions, DailyFact.today()) }
    val unfinished = st.readProgress.entries.lastOrNull { it.value in 0.05f..0.95f && it.key in c.topicById }
    val first = st.username.trim().split(Regex("\\s+")).firstOrNull().orEmpty()

    Column(Modifier.fillMaxSize()) {
    WaveHeader(first, onSettings)
    LazyColumn(
        Modifier.weight(1f).fillMaxWidth().fadingEdges(top = 24.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (st.results.isNotEmpty()) item { ProgressStrip(st) }
        if (unfinished != null) item {
            ContinueReading(c.topicById.getValue(unfinished.key), unfinished.value) { onOpenTopic(unfinished.key) }
        }
        if (question != null) item(key = "daily-question") { DailyQuestionCard(question) }
        // Bilirsinizmi?
        if (fact != null) item {
            Column(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().shadow(8.dp, CardShape, ambientColor = BlueA, spotColor = BlueA).clip(CardShape)
                    .background(Brush.linearGradient(listOf(BlueA, BlueB))).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Public, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("Bilirsinizmi?", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.weight(1f))
                    Text(DailyFact.label(), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                }
                Text(fact.text, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
        }
        // Mövzu kartları
        item {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Mövzular", Modifier.weight(1f))
                Text("Hamısı", color = BlueA, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onAllTopics))
            }
        }
        item {
            LazyRow(Modifier.fadingEdges(side = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 10.dp)) {
                items(c.topics.take(12), key = { it.id }) { t ->
                    val p = st.readProgress[t.id] ?: 0f
                    ColorCard(
                        t.section, "📘", "${t.section}${if (t.grade.isNotBlank()) " · ${t.grade}" else ""}", t.title,
                        "${t.readMin} dəq oxu" + if (p > 0f) " · ${(p * 100).toInt()}%" else "", Modifier.width(200.dp),
                    ) { onOpenTopic(t.id) }
                }
            }
        }
        // Oyunlar
        item {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Oyunlar", Modifier.weight(1f))
                Text("Hamısı", color = BlueA, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onAllGames))
            }
        }
        item {
            LazyRow(Modifier.fadingEdges(side = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 10.dp)) {
                items(Games.featured, key = { it.id }) { g ->
                    ColorCard(g.id, g.emoji, g.kind, g.title, g.meta, Modifier.width(200.dp)) { onOpenGame(g.id) }
                }
            }
        }
        if (openMistakes > 0) {
            item {
                Card(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().clickable(onClick = onMistakes), shape = CardShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Səhv dəftəri: $openMistakes sual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Təkrarla və ya mini-test yarat", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
    }
}

/** Kənarlarda məzmunu kəskin kəsmək əvəzinə tədricən şəffaflaşdırır. */
private fun Modifier.fadingEdges(top: Dp = 0.dp, side: Dp = 0.dp) =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val clear = listOf(Color.Transparent, Color.Black)
        if (top > 0.dp) drawRect(Brush.verticalGradient(clear, 0f, top.toPx()), blendMode = BlendMode.DstIn)
        if (side > 0.dp) {
            val f = side.toPx() / size.width
            drawRect(Brush.horizontalGradient(0f to Color.Transparent, f to Color.Black, 1f - f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }
    }

@Composable
private fun WaveHeader(first: String, onSettings: () -> Unit) {
    val accent = MaterialTheme.colorScheme.tertiary
    Row(
        Modifier.fillMaxWidth()
            .drawBehind {
                val w = size.width
                val h = size.height
                val back = Path().apply {
                    moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h * 0.80f)
                    cubicTo(w * 0.70f, h * 1.00f, w * 0.35f, h * 0.62f, 0f, h * 0.92f); close()
                }
                val front = Path().apply {
                    moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h * 0.68f)
                    cubicTo(w * 0.65f, h * 0.92f, w * 0.30f, h * 0.50f, 0f, h * 0.80f); close()
                }
                drawPath(back, accent)
                drawPath(front, Brush.horizontalGradient(listOf(BlueA, BlueB)))
            }
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Coğrafiya.org",
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold,
                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val hello = when (LocalTime.now().hour) { in 5..11 -> "Sabahın xeyir"; in 12..17 -> "Günortan xeyir"; in 18..22 -> "Axşamın xeyir"; else -> "Gecən xeyrə" }
            Text(if (first.isEmpty()) "Coğrafiyanı kəşf etməyə başla" else "$hello, $first!", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
        }
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)).clickable(onClick = onSettings),
            contentAlignment = Alignment.Center,
        ) {
            if (first.isNotEmpty()) Text(first.first().uppercase(), color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            else Icon(Icons.Filled.Person, "Profil və sazlamalar", tint = Color.White)
        }
    }
}
