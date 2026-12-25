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
import az.cografiya.ai.logic.TestSections

/**
 * İmtahan portalı: bölmələr (6-cı sinif … 11-ci sinif, Ümumiləşdirici testlər, MİQ) alt-alta →
 * bölmə ekranı (sinif bölmələrində KSQ/BSQ/DQ filtri) → giriş səhifəsi → imtahan.
 */
@Composable
fun TestsScreen(vm: AppViewModel, onOpenSection: (String) -> Unit, onMistakes: () -> Unit, onTeacher: () -> Unit, onStudent: () -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val c = content ?: return
    val tests = c.tests

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text("SİNİF · ÜMUMİLƏŞDİRİCİ · MİQ", fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Black, color = BlueA)
                Text("Testlər (${tests.size})", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Text("Bölməni seçin, sonra testi vaxtla həll edin.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            ExamCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("İmtahan mərkəzi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = BlueA)
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionTile("👩‍🏫", "Müəllim üçün", "Yarış yarat, kodu paylaş, nəticəni izlə", listOf(Color(0xFF047857), Color(0xFF0F766E)), Modifier.weight(1f).fillMaxHeight(), onTeacher)
                        ActionTile("🎒", "Şagird üçün", "Müəllimin verdiyi 6 rəqəmli kodla qoşul", listOf(Color(0xFF0E7490), Color(0xFF1D4ED8)), Modifier.weight(1f).fillMaxHeight(), onStudent)
                    }
                }
            }
        }
        item {
            val open = st.mistakes.count { !it.mastered }
            if (open > 0) OutlinedButton(onClick = onMistakes, modifier = Modifier.fillMaxWidth()) { Text("Səhv dəftəri ($open)") }
        }
        items(TestSections.ALL, key = { it.key }) { s ->
            val inSection = TestSections.testsIn(tests, s.key)
            val passed = inSection.count { t -> st.results.any { it.testId == t.id && TestEngine.isPassed(t, it) } }
            ExamCard(Modifier.fillMaxWidth(), onClick = { onOpenSection(s.key) }) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    IconTile(s.emoji)
                    Column(Modifier.weight(1f)) {
                        Text(s.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(s.hint, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            if (inSection.isEmpty()) "Tezliklə" else "${inSection.size} test",
                            fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            color = if (inSection.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else BlueA,
                        )
                        if (passed > 0) Text("✓ $passed keçilib", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF059669))
                    }
                    Text("›", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Bir testin kartı (bölmə ekranında istifadə olunur). */
@Composable
internal fun TestCard(t: TestDef, mine: List<az.cografiya.ai.data.TestResult>, onClick: () -> Unit) {
    val best = mine.maxByOrNull { it.effectiveEarnedPoints }
    val passed = mine.any { TestEngine.isPassed(t, it) }
    ExamCard(Modifier.fillMaxWidth(), onClick = onClick) {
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
            if (t.author.isNotBlank()) {
                Text("Müəllif: ${t.author}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("${t.questions.size}", "sual", Modifier.weight(1f))
                StatTile(limitLabel(t.timeSec), "vaxt", Modifier.weight(1f))
                StatTile("${t.passScore} bal", "keçid balı", Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (best != null) {
                    Text(
                        (if (passed) "✓ Keçid balı əldə edilib · " else "") + "Ən yaxşı: ${best.effectiveEarnedPoints}/${best.effectiveMaxPoints} bal · ${mine.size} cəhd",
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                        color = if (passed) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else Spacer(Modifier.weight(1f))
                Text("İmtahana bax →", color = BlueA, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
