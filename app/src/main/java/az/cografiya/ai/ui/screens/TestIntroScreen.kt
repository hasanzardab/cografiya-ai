package az.cografiya.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.TestDef
import az.cografiya.ai.logic.TestEngine

/** Testin giriş səhifəsi (saytdakı intro): məlumat, qaydalar, «Testə başla». */
@Composable
fun TestIntroScreen(vm: AppViewModel, testId: String, onBack: () -> Unit, onStart: (TestDef) -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val t = content?.tests?.firstOrNull { it.id == testId }
    if (t == null) { LaunchedEffect(Unit) { onBack() }; return }
    val mine = st.results.filter { it.testId == t.id }
    val best = mine.maxByOrNull { it.effectiveEarnedPoints }
    val hasImg = t.questions.any { it.figure != null }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("← Geri", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onBack).padding(vertical = 6.dp))

        ExamCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    IconTile(testIcon(t), 56.dp)
                    Column(Modifier.weight(1f)) {
                        Text("${t.code} · ${t.kind}".uppercase(), fontSize = 10.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Black, color = AccentA)
                        Text(t.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                    }
                }
                if (t.desc.isNotBlank()) Text(t.desc, style = MaterialTheme.typography.bodyMedium)
                if (t.author.isNotBlank()) Text("Müəllif: ${t.author}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("${t.questions.size}", "Sual sayı", Modifier.weight(1f))
                    StatTile(limitLabel(t.timeSec), "Vaxt limiti", Modifier.weight(1f))
                    StatTile("${t.passScore} bal", "Keçid balı", Modifier.weight(1f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Cavabı test bitənə qədər dəyişə bilərsən; düzgün cavablar yalnız sonda göstərilir.",
                        "Sualları keçib sonra qayıtmaq üçün nömrə lövhəsindən istifadə et.",
                        if (t.timeSec > 0) "Vaxt bitəndə test avtomatik tamamlanır." else "Bu testdə vaxt limiti yoxdur.",
                    ).forEach { Text("•  $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                if (best != null) Text("Əvvəlki ən yaxşı nəticən: ${best.effectiveEarnedPoints} / ${best.effectiveMaxPoints} bal (${mine.size} cəhd)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (hasImg) Text("Qeyd: bəzi suallar xəritə, diaqram və ya şəkil əsasındadır.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        val shape = RoundedCornerShape(30.dp)
        Box(
            Modifier.fillMaxWidth().height(56.dp).shadow(12.dp, shape, ambientColor = AccentA, spotColor = AccentA).clip(shape)
                .background(Brush.horizontalGradient(listOf(AccentA, AccentB))).clickable { onStart(t) },
            contentAlignment = Alignment.Center,
        ) { Text("Testə başla →", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
    }
}
