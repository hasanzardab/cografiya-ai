package az.cografiya.ai.ui.screens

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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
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
import az.cografiya.ai.logic.Analytics
import az.cografiya.ai.logic.DailyFact
import az.cografiya.ai.logic.Games
import az.cografiya.ai.ui.components.SectionTitle
import az.cografiya.ai.ui.components.formatDate
import java.time.LocalDate

private val CardShape = RoundedCornerShape(24.dp)

/** Yumşaq, qabarıq kart (giriş ekranı üslubu). */
@Composable
private fun SoftCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val color = MaterialTheme.colorScheme.surfaceContainerLowest
    val base = modifier.shadow(6.dp, CardShape).clip(CardShape).background(color)
    Column(if (onClick != null) base.clickable(onClick = onClick) else base, content = content)
}

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onQuick: () -> Unit,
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
    val today = LocalDate.now()
    val streak = Analytics.streak(st.activeDays, today)
    val doneToday = today.toString() in st.activeDays
    val openMistakes = st.mistakes.count { !it.mastered }
    val fact = remember(c) { DailyFact.pick(c.facts) }
    val first = st.username.trim().split(Regex("\\s+")).firstOrNull().orEmpty()

    Column(Modifier.fillMaxSize()) {
    WaveHeader(first, onSettings)
    LazyColumn(
        Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Seriya
        item {
            SoftCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.LocalFireDepartment, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(34.dp))
                    Column {
                        Text("$streak gün ardıcıl", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (doneToday) "Bu gün məşq tamamlandı" else "Bu gün bir məşq et və seriyanı qoru",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        // Günün faktı
        if (fact != null) item {
            Column(
                Modifier.fillMaxWidth().shadow(10.dp, CardShape, ambientColor = BlueA, spotColor = BlueA).clip(CardShape)
                    .background(Brush.linearGradient(listOf(BlueA, BlueB))).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Public, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Text("Günün coğrafi faktı", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.weight(1f))
                    Text(DailyFact.label(), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                }
                Text(fact.text, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                if (fact.tag.isNotBlank()) Text(fact.tag.uppercase(), color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.5.sp)
            }
        }
        // Mövzu kartları
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Mövzular", Modifier.weight(1f))
                Text("Hamısı", color = BlueA, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onAllTopics))
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 10.dp)) {
                items(c.topics.take(12), key = { it.id }) { t ->
                    val p = st.readProgress[t.id] ?: 0f
                    SoftCard(Modifier.width(220.dp), onClick = { onOpenTopic(t.id) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${t.section}${if (t.grade.isNotBlank()) " · ${t.grade}" else ""}",
                                style = MaterialTheme.typography.labelSmall, color = BlueA, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(t.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, minLines = 2)
                            Text("${t.readMin} dəq oxu", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (p > 0f) LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth(), color = BlueA)
                        }
                    }
                }
            }
        }
        // Oyunlar
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Oyunlar", Modifier.weight(1f))
                Text("Hamısı", color = BlueA, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onAllGames))
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 10.dp)) {
                items(Games.featured, key = { it.id }) { g ->
                    SoftCard(Modifier.width(220.dp), onClick = { onOpenGame(g.id) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${g.emoji} OYUN · ${g.kind.uppercase()}",
                                style = MaterialTheme.typography.labelSmall, color = BlueA, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(g.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, minLines = 2)
                            Text("${g.count} ${g.unit} · internetsiz", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        // Sürətli 10 sual
        item {
            val shape = RoundedCornerShape(30.dp)
            Row(
                Modifier.fillMaxWidth().height(58.dp).shadow(12.dp, shape, ambientColor = BlueA, spotColor = BlueA).clip(shape)
                    .background(Brush.horizontalGradient(listOf(BlueA, BlueB))).clickable(onClick = onQuick),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Filled.Bolt, null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Sürətli 10 sual (${st.goal})", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        if (openMistakes > 0) {
            item {
                Card(
                    Modifier.fillMaxWidth().clickable(onClick = onMistakes), shape = CardShape,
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
                if (first.isNotEmpty()) "Xoş gəlmisiniz, $first" else "Xoş gəlmisiniz",
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold,
                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text("Coğrafiyanı kəşf etməyə başla", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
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
