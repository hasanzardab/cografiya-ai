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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import az.cografiya.ai.ui.components.GeoArt
import az.cografiya.ai.ui.components.TileData
import az.cografiya.ai.ui.components.TileRow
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

    val openMistakes = st.mistakes.count { !it.mastered }
    val sections = TestSections.ALL.map { sec ->
        val inSection = TestSections.testsIn(tests, sec.key)
        val passed = inSection.count { t -> st.results.any { it.testId == t.id && TestEngine.isPassed(t, it) } }
        val count = if (inSection.isEmpty()) "Tezliklə" else "${inSection.size} test · ${inSection.sumOf { it.questions.size }} sual"
        TileData(
            sec.title, if (passed > 0) "$count\n✓ $passed keçilib" else count,
            when (sec.key) { TestSections.GENERAL -> GeoArt.TEST; TestSections.MIQ -> GeoArt.CUP; else -> GeoArt.BAG },
        ) { onOpenSection(sec.key) }
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + az.cografiya.ai.ui.components.LocalNavBarSpace.current),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Heading("İMTAHAN YARAT", MaterialTheme.typography.headlineMedium) }
        item {
            TileRow(
                listOf(
                    TileData("Müəllim üçün", "Yarış yarat", GeoArt.TEACHER, onClick = onTeacher),
                    TileData("Şagird üçün", "Kodla qoşul", GeoArt.BAG, onClick = onStudent),
                ),
            )
        }
        item { Heading("Testlər", MaterialTheme.typography.titleLarge) }
        item {
            Text("Cəmi: ${tests.size} test · ${tests.sumOf { it.questions.size }} sual", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        if (openMistakes > 0) item {
            Button(
                onClick = onMistakes, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentB, contentColor = Color.White),
            ) { Text("Səhv dəftəri · $openMistakes sual") }
        }
        item { Text("Siniflər", style = MaterialTheme.typography.titleMedium) }
        items(sections.chunked(2)) { TileRow(it) }
    }
}

@Composable
private fun Heading(text: String, style: TextStyle) {
    Text(text, Modifier.fillMaxWidth(), style = style, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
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
                    Text("${t.code} · ${t.kind}".uppercase(), fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Black, color = AccentA)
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
                Text("İmtahana bax →", color = AccentA, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
