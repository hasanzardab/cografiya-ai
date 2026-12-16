package az.cografiya.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.logic.TestEngine
import az.cografiya.ai.logic.Txt
import az.cografiya.ai.ui.components.FigureViewer
import az.cografiya.ai.ui.components.MdText
import az.cografiya.ai.ui.components.formatClock

private val Ok = Color(0xFF059669)
private val Bad = Color(0xFFE11D48)

/** Nəticə (saytdakı kimi): nişan, bal, keçid mesajı, «Yenidən cəhd et», cavabların təhlili. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(vm: AppViewModel, resultId: String, onHome: () -> Unit, onRetry: () -> Unit, onMistakes: () -> Unit, onTests: () -> Unit = onHome) {
    val st by vm.state.collectAsStateWithLifecycle()
    val content by vm.content.collectAsStateWithLifecycle()
    val c = content
    val r = st.results.firstOrNull { it.id == resultId }
    if (c == null || r == null) {
        LaunchedEffect(Unit) { onHome() }
        return
    }
    val test = c.tests.firstOrNull { it.id == r.testId }
    val passed = TestEngine.isPassed(test, r)
    val wrong = r.answers.filter { !it.correct }
    var onlyWrong by rememberSaveable(resultId) { mutableStateOf(wrong.isNotEmpty()) }
    val shown = r.answers.withIndex().filter { !onlyWrong || !it.value.correct }
    val pass = test?.passScore?.takeIf { it > 0 }

    fun retry() {
        val started = when {
            test != null -> vm.startTest(test, false, test.timeSec > 0)
            wrong.isNotEmpty() -> vm.startFromQuestions(wrong.map { it.questionId }, "Səhvlərin təkrarı")
            else -> false
        }
        if (started) onRetry() else onTests()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nəticə") },
                navigationIcon = { IconButton(onClick = onHome) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Ana səhifə") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = Color.Transparent,
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                ExamCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier.size(80.dp).clip(CircleShape).background((if (passed) Ok else Bad).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) { Text(if (passed) "🏆" else "📚", fontSize = 38.sp) }
                        Spacer(Modifier.height(6.dp))
                        Text("${test?.code ?: "Test"} · ${r.title}".uppercase(), fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Black, color = BlueA, textAlign = TextAlign.Center)
                        Text(
                            if (passed) "Keçid balını topladın!" else "Bu dəfə keçid balına çatmadı",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                        )
                        Text("${r.correct} / ${r.total}", fontSize = 48.sp, fontWeight = FontWeight.Black, color = if (passed) Ok else Bad)
                        Text(
                            "${r.percent}%" + (pass?.let { " · keçid balı $it" } ?: "") + " · sərf olunan vaxt ${formatClock(r.durationSec)}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                        )
                        Text(
                            if (passed) "Təbrik edirik! Biliyin yaxşıdır. Növbəti addım olaraq digər testlərə keçib özünü sına."
                            else "Səhv etdiyin mövzuları Məlumat bölməsində təkrar edib yenidən cəhd et.",
                            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
                        )
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = ::retry, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = BlueA, contentColor = Color.White)) { Text("Yenidən cəhd et") }
                            OutlinedButton(onClick = onTests, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Bütün testlər") }
                        }
                        if (wrong.isNotEmpty()) TextButton(onClick = onMistakes) { Text("Səhv dəftəri") }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cavabların təhlili", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    FilterChip(selected = !onlyWrong, onClick = { onlyWrong = false }, label = { Text("Hamısı") })
                    FilterChip(selected = onlyWrong, onClick = { onlyWrong = true }, label = { Text("Səhvlər (${wrong.size})") })
                }
            }
            if (shown.isEmpty()) {
                item { Text("Səhv cavab yoxdur. Əla nəticə!", color = Ok, fontWeight = FontWeight.SemiBold) }
            }
            items(shown, key = { it.value.questionId + it.index }) { (i, a) ->
                val q = c.questionIndex[a.questionId] ?: return@items
                val tone = if (a.correct) Ok else Bad
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tone.copy(alpha = 0.08f)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        (if (a.correct) "✓ Düzgün" else if (a.chosen < 0) "✕ Cavabsız" else "✕ Yanlış") + " · Sual ${i + 1}",
                        color = tone, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    )
                    MdText(q.text, style = MaterialTheme.typography.titleSmall)
                    q.figure?.let { FigureViewer(it) }
                    if (!a.correct && a.chosen >= 0) {
                        Text("Sənin cavabın: ${Txt.optionLabel(a.chosen)}) ${q.options.getOrNull(a.chosen).orEmpty()}", color = Bad, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("Düzgün cavab: ${Txt.optionLabel(q.answer)}) ${q.options[q.answer]}", color = Ok, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    q.explanation?.let { MdText(it, style = MaterialTheme.typography.bodySmall) }
                    TextButton(onClick = { vm.openPanel(vm.questionPanel(q, a.chosen, true)) }) { Text("Niyə belədir? (AI)") }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
