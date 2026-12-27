package az.cografiya.ai.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.Session
import az.cografiya.ai.logic.Txt
import az.cografiya.ai.ui.components.FigureViewer
import az.cografiya.ai.ui.components.MdText
import az.cografiya.ai.ui.components.formatClock

/** İmtahan ekranı (saytdakı exams.js kimi): üst sətir, irəliləyiş, variantlar, əvvəlki/növbəti, nömrə lövhəsi. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamRunner(vm: AppViewModel, s: Session, left: Int, onFinish: () -> Unit, onExit: () -> Unit) {
    var confirmFinish by remember { mutableStateOf(false) }
    var confirmQuit by remember { mutableStateOf(false) }
    BackHandler { confirmQuit = true }

    val total = s.questions.size
    val answered = s.chosen.size
    val q = s.current
    val chosen = s.chosen[s.index]
    val scroll = rememberScrollState()
    LaunchedEffect(s.index) { scroll.scrollTo(0) }

    Scaffold(
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { vm.goTo(s.index - 1) }, enabled = s.index > 0, shape = RoundedCornerShape(14.dp)) { Text("← Əvvəlki") }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { if (s.isLast) confirmFinish = true else vm.goTo(s.index + 1) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (s.isLast) AccentB else AccentA, contentColor = Color.White),
                    ) { Text(if (s.isLast) "Bitir" else "Növbəti →", fontWeight = FontWeight.Bold) }
                }
            }
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).statusBarsPadding().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // üst sətir
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    (if (s.code.isNotBlank()) "${s.code} · " else "") + "Sual ${s.index + 1} / $total",
                    fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                )
                Text("Cavablanıb: $answered/$total", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (s.timeSec > 0) {
                    val (bg, fg) = when {
                        left <= 60 -> Color(0x33E11D48) to Color(0xFFE11D48)
                        left <= 180 -> Color(0x33D97706) to Color(0xFFD97706)
                        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface
                    }
                    Text(formatClock(left), color = fg, fontWeight = FontWeight.Black, fontSize = 12.sp,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
            LinearProgressIndicator(
                progress = { answered.toFloat() / total }, color = AccentA, trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            )

            ExamCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MdText(q.text, style = MaterialTheme.typography.titleMedium)
                    q.figure?.let { FigureViewer(it) }
                    s.optionOrders[s.index].forEachIndexed { pos, i ->
                        val opt = q.options[i]
                        val on = chosen == i
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(if (on) AccentA.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { vm.choose(i) }.padding(14.dp),
                            verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier.size(26.dp).clip(CircleShape).background(if (on) AccentA else MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) { Text(Txt.optionLabel(pos), fontSize = 12.sp, fontWeight = FontWeight.Black, color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant) }
                            MdText(opt, Modifier.weight(1f))
                        }
                    }
                }
            }

            // nömrə lövhəsi
            Text("SUALLAR", fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until total) {
                    val cur = i == s.index
                    val done = s.chosen.containsKey(i)
                    Box(
                        Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (cur) AccentA else if (done) AccentA.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { vm.goTo(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${i + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (cur) Color.White else if (done) AccentA else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(
                "Testdən çıx (nəticə hesablanmayacaq)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { confirmQuit = true }.padding(vertical = 6.dp),
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmFinish) {
        val left2 = total - answered
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Testi bitirmək istəyirsən?") },
            text = { Text(if (left2 > 0) "$left2 sual cavabsız qalıb. Yenə də testi bitirmək istəyirsən?" else "Bütün suallar cavablanıb.") },
            confirmButton = { TextButton(onClick = { confirmFinish = false; onFinish() }) { Text("Bəli, bitir") } },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Davam et") } },
        )
    }
    if (confirmQuit) {
        AlertDialog(
            onDismissRequest = { confirmQuit = false },
            title = { Text("Testdən çıxmaq istəyirsən?") },
            text = { Text("Çıxsan, cavabların itəcək və nəticə hesablanmayacaq.") },
            confirmButton = { TextButton(onClick = { confirmQuit = false; vm.discardSession(); onExit() }) { Text("Çıx") } },
            dismissButton = { TextButton(onClick = { confirmQuit = false }) { Text("Davam et") } },
        )
    }
}
