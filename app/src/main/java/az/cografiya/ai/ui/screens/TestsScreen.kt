package az.cografiya.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.TestDef
import az.cografiya.ai.logic.TestEngine
import az.cografiya.ai.ui.components.SectionTitle

/** İmtahan portalı (saytdakı quizzes.html kimi): test kartları → giriş səhifəsi → imtahan. */
@Composable
fun TestsScreen(vm: AppViewModel, onOpen: (TestDef) -> Unit, onMistakes: () -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val c = content ?: return
    val tests = c.tests

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("KSQ · BSQ · MİQ", fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Black, color = BlueA)
                Text("Testlər (${tests.size})", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Text("Rəsmi formatlı testləri vaxtla həll edin.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            val open = st.mistakes.count { !it.mastered }
            if (open > 0) OutlinedButton(onClick = onMistakes, modifier = Modifier.fillMaxWidth()) { Text("Səhv dəftəri ($open)") }
        }
        items(tests, key = { it.id }) { t ->
            val mine = st.results.filter { it.testId == t.id }
            val best = mine.maxByOrNull { it.correct }
            val passed = mine.any { TestEngine.isPassed(t, it) }
            ExamCard(Modifier.fillMaxWidth(), onClick = { onOpen(t) }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconTile(testIcon(t))
                        Column(Modifier.weight(1f)) {
                            Text("${t.code} · ${t.kind}".uppercase(), fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Black, color = BlueA)
                            Text(t.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        LevelBadge(t.level)
                    }
                    if (t.desc.isNotBlank()) {
                        Text(t.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("${t.questions.size}", "sual", Modifier.weight(1f))
                        StatTile(limitLabel(t.timeSec), "vaxt", Modifier.weight(1f))
                        StatTile("${t.passScore}/${t.questions.size}", "keçid balı", Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (best != null) {
                            Text(
                                (if (passed) "✓ Keçid balı əldə edilib · " else "") + "Ən yaxşı: ${best.correct}/${best.total} · ${mine.size} cəhd",
                                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                                color = if (passed) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else Spacer(Modifier.weight(1f))
                        Text("İmtahana bax →", color = BlueA, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
