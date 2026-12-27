package az.cografiya.ai.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.logic.TestEngine
import az.cografiya.ai.logic.Txt
import az.cografiya.ai.ui.components.FigureViewer
import az.cografiya.ai.ui.components.MdText
import az.cografiya.ai.ui.components.formatClock
import kotlinx.coroutines.delay

private enum class OptState { Idle, Selected, Correct, Wrong, Dimmed }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunnerScreen(vm: AppViewModel, onFinished: (String) -> Unit, onExit: () -> Unit) {
    val s by vm.session.collectAsStateWithLifecycle()
    var done by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    val session = s
    if (session == null) {
        if (!done) LaunchedEffect(Unit) { onExit() }
        return
    }
    val finish = { done = true; vm.finish(onFinished) }

    fun remaining() = TestEngine.secondsLeft(session.timeSec, session.startedAt, System.currentTimeMillis())
    var left by remember(session.startedAt) { mutableIntStateOf(remaining()) }
    if (session.timeSec > 0) {
        LaunchedEffect(session.startedAt) {
            while (remaining() > 0) { left = remaining(); delay(250) }
            left = 0
            finish()
        }
    }

    // İmtahan rejimi (saytdakı kimi): cavablar yalnız sonda göstərilir
    if (!session.instant) {
        ExamRunner(vm, session, left, finish, onExit)
        return
    }

    BackHandler { confirmExit = true }

    val q = session.current
    val chosen = session.chosen[session.index]
    val revealed = session.instant && chosen != null
    val scroll = rememberScrollState()
    LaunchedEffect(session.index) { scroll.scrollTo(0) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(q.id, revealed) {
        if (revealed) haptic.performHapticFeedback(
            if (chosen == q.answer) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${session.index + 1} / ${session.questions.size}") },
                navigationIcon = { IconButton(onClick = { confirmExit = true }) { Icon(Icons.Filled.Close, "Çıx") } },
                actions = {
                    if (session.timeSec > 0) {
                        Text(formatClock(left), fontWeight = FontWeight.Bold, color = if (left < 60) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!session.instant && session.index > 0) {
                        OutlinedButton(onClick = { vm.previous() }) { Text("Geri") }
                    }
                    Button(
                        onClick = { if (session.isLast) finish() else vm.advance(onFinished) },
                        enabled = !session.instant || chosen != null,
                        modifier = Modifier.weight(1f),
                    ) { Text(if (session.isLast) "Testi bitir" else "Növbəti sual") }
                }
            }
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(scroll).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val prog by animateFloatAsState((session.index + 1f) / session.questions.size, label = "progress")
            LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth())
            MdText(q.text, style = MaterialTheme.typography.titleMedium)
            q.figure?.let { FigureViewer(it) }
            session.optionOrders[session.index].forEachIndexed { pos, i ->
                val opt = q.options[i]
                val state = when {
                    revealed && i == q.answer -> OptState.Correct
                    revealed && i == chosen -> OptState.Wrong
                    revealed -> OptState.Dimmed
                    chosen == i -> OptState.Selected
                    else -> OptState.Idle
                }
                OptionCard(Txt.optionLabel(pos), opt, state, enabled = !revealed) { vm.choose(i) }
            }
            if (revealed) {
                q.explanation?.takeIf { it.isNotBlank() }?.let { ex ->
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("İzah", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            MdText(ex, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Testi dayandırmaq istəyirsən?") },
            text = { Text("İstəsən indiyə qədərki nəticəni saxlayıb bitirə, ya da çıxa bilərsən.") },
            confirmButton = {
                Row {
                    TextButton(onClick = { confirmExit = false }) { Text("Davam et") }
                    if (session.chosen.isNotEmpty()) TextButton(onClick = { confirmExit = false; finish() }) { Text("Bitir") }
                }
            },
            dismissButton = { TextButton(onClick = { confirmExit = false; vm.discardSession(); onExit() }) { Text("Çıx") } },
        )
    }
}

@Composable
private fun OptionCard(label: String, text: String, state: OptState, enabled: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val containerTarget = when (state) {
        OptState.Correct -> cs.primaryContainer
        OptState.Wrong -> cs.errorContainer
        OptState.Selected -> cs.secondaryContainer
        else -> cs.surface
    }
    val borderTarget = when (state) {
        OptState.Correct -> cs.primary
        OptState.Wrong -> cs.error
        OptState.Selected -> cs.secondary
        else -> cs.outlineVariant
    }
    val container by animateColorAsState(containerTarget, label = "optContainer")
    val border by animateColorAsState(borderTarget, label = "optBorder")
    Card(
        onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, disabledContainerColor = container),
        border = BorderStroke(if (state == OptState.Idle || state == OptState.Dimmed) 1.dp else 2.dp, border),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = MaterialTheme.shapes.small, color = if (state == OptState.Idle || state == OptState.Dimmed) cs.surfaceVariant else border) {
                Text(
                    label, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold,
                    color = if (state == OptState.Idle || state == OptState.Dimmed) cs.onSurfaceVariant else cs.surface,
                )
            }
            MdText(text, Modifier.weight(1f), color = if (state == OptState.Dimmed) cs.onSurfaceVariant else cs.onSurface)
        }
    }
}
