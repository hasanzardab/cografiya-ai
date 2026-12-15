package az.cografiya.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lightbulb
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
    onWeakTopic: (String) -> Unit,
    onOpenResult: (String) -> Unit,
    onMistakes: () -> Unit,
    onOpenTopic: (String) -> Unit,
    onAllTopics: () -> Unit,
    onSettings: () -> Unit,
) {
    val st by vm.state.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val c = content ?: return
    val stats = remember(st.results) { Analytics.topicStats(st.results) }
    val weak = remember(stats) { Analytics.weakest(stats) }
    val today = LocalDate.now()
    val streak = Analytics.streak(st.activeDays, today)
    val doneToday = today.toString() in st.activeDays
    val openMistakes = st.mistakes.count { !it.mastered }
    val fact = remember(c) { DailyFact.pick(c.facts) }
    // «Davam et»: son oxunan yarımçıq mövzu, yoxdursa ilk oxunmamış mövzu
    val resume = remember(c, st.lastTopicId, st.readProgress) {
        c.topicById[st.lastTopicId]?.takeIf { (st.readProgress[it.id] ?: 0f) < 0.99f }
            ?: c.topics.firstOrNull { (st.readProgress[it.id] ?: 0f) < 0.99f }
            ?: c.topics.firstOrNull()
    }
    val first = st.username.trim().split(Regex("\\s+")).firstOrNull().orEmpty()

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Başlıq + profil
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (first.isNotEmpty()) "Xoş gəlmisiniz, $first" else "Xoş gəlmisiniz",
                        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text("Coğrafiyanı kəşf etməyə başla", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box(
                    Modifier.size(48.dp).shadow(6.dp, CircleShape).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(BlueA, BlueB))).clickable(onClick = onSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    if (first.isNotEmpty()) Text(first.first().uppercase(), color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    else Icon(Icons.Filled.Person, "Profil və sazlamalar", tint = Color.White)
                }
            }
        }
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
        // Davam et
        if (resume != null) item {
            val p = st.readProgress[resume.id] ?: 0f
            SoftCard(Modifier.fillMaxWidth(), onClick = { onOpenTopic(resume.id) }) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (p > 0f) "Davam et" else "Oxumağa başla", style = MaterialTheme.typography.labelLarge, color = BlueA)
                        Text(resume.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${resume.section} · ${resume.readMin} dəq", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (p > 0f) LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), color = BlueA)
                    }
                    Box(Modifier.size(42.dp).background(Brush.linearGradient(listOf(BlueA, BlueB)), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowForward, null, tint = Color.White)
                    }
                }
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
        // Hədəf
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionTitle("Hədəf")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("MİQ", "KSQ", "BSQ").forEach { g ->
                        FilterChip(selected = st.goal == g, onClick = { vm.setGoal(g) }, label = { Text(g) })
                    }
                }
            }
        }
        // Zəif mövzu
        item {
            SoftCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Lightbulb, null, tint = MaterialTheme.colorScheme.tertiary)
                        Text("Zəif mövzu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (weak == null) {
                        Text("Zəif mövzunu müəyyən etmək üçün bir neçə test həll et.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text("${c.categoryTitle(weak.topic)} — dəqiqlik ${(weak.accuracy * 100).toInt()}% (${weak.correct}/${weak.total})", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { onWeakTopic(weak.topic) }) { Text("Sürətli təkrar (5 sual)") }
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
        item { SectionTitle("Son testlər") }
        if (st.results.isEmpty()) {
            item { Text("Hələ test həll edilməyib.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(st.results.take(5), key = { it.id }) { r ->
            SoftCard(Modifier.fillMaxWidth(), onClick = { onOpenResult(r.id) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatDate(r.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${r.percent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BlueA)
                }
            }
        }
    }
}
