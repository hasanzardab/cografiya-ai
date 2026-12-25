package az.cografiya.ai.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import az.cografiya.ai.BuildConfig
import az.cografiya.ai.data.Chat
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val Blue = Color(0xFF1D4ED8)
private val Cyan = Color(0xFF06B6D4)

/** Seçilmiş «A» ikonu: söhbət qabarcığı və qlobus. */
@Composable
private fun ChatIcon(modifier: Modifier) {
    val paths = remember {
        listOf(
            "M24 6C13 6 5 13 5 22c0 5 2.5 9 6.5 12L10 42l9-4.5c1.6.3 3.3.5 5 .5 11 0 19-7 19-16S35 6 24 6z",
            "M14 22a10 10 0 1 0 20 0a10 10 0 1 0 -20 0M14 22h20M24 12c-6 6-6 14 0 20M24 12c6 6 6 14 0 20",
        ).map { PathParser().parsePathString(it).toPath() }
    }
    Box(modifier.clip(CircleShape).background(Brush.linearGradient(listOf(Blue, Cyan))), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize(0.62f)) {
            scale(size.width / 48f, pivot = Offset.Zero) {
                paths.forEach { drawPath(it, Color.White, style = Stroke(2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            }
        }
    }
}

/** Messenger kimi üzən qabarcıq: barmaqla daşınır, kənara yapışır, aşağıdakı ✕ üzərinə atılanda gizlənir. */
@Composable
fun ChatHead() {
    if (!BuildConfig.AI_CHAT_ENABLED) return
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Chat.load(ctx) }
    if (!Chat.enabled) return
    var open by rememberSaveable { mutableStateOf(false) }
    var right by rememberSaveable { mutableStateOf(true) }
    var yPart by rememberSaveable { mutableFloatStateOf(0.72f) }
    var dragging by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    fun minimize() { focus.clearFocus(); open = false }
    BackHandler(open) { minimize() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val d = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val size = with(d) { 60.dp.toPx() }
        val gap = with(d) { 8.dp.toPx() }
        val top = h * 0.08f
        val bottom = (h - size - with(d) { 110.dp.toPx() }).coerceAtLeast(top)
        fun home() = Offset(if (right) w - size - gap else gap, (yPart * h).coerceIn(top, bottom))
        val pos = remember(w, h) { Animatable(home(), Offset.VectorConverter) }
        val target = Offset(w / 2 - size / 2, h - size - with(d) { 40.dp.toPx() })
        val overTarget = dragging && (pos.value - target).getDistance() < size * 1.3f

        if (dragging) {
            val grow by animateFloatAsState(if (overTarget) 1.35f else 1f, label = "close")
            Box(
                Modifier.offset { IntOffset(target.x.roundToInt(), target.y.roundToInt()) }.size((60 * grow).dp)
                    .clip(CircleShape).background(if (overTarget) Color(0xFFDC2626) else Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) { Text("✕", color = Color.White, style = MaterialTheme.typography.titleLarge) }
        }

        AnimatedVisibility(!open, enter = scaleIn(spring(dampingRatio = 0.5f)), exit = scaleOut()) {
            Box(Modifier.fillMaxSize()) {
                ChatIcon(
                    Modifier.offset { IntOffset(pos.value.x.roundToInt(), pos.value.y.roundToInt()) }.size(60.dp).shadow(10.dp, CircleShape)
                        .pointerInput(Unit) { detectTapGestures { open = true } }
                        .pointerInput(w, h) {
                            val speed = VelocityTracker()
                            var at = Offset.Zero
                            val release: () -> Unit = {
                                dragging = false
                                if ((at - target).getDistance() < size * 1.3f) {
                                    Chat.enable(ctx, false)
                                } else {
                                    val v = speed.calculateVelocity().x
                                    right = if (v > 900f) true else if (v < -900f) false else at.x + size / 2 > w / 2
                                    yPart = at.y / h
                                    scope.launch { pos.animateTo(home(), spring(dampingRatio = 0.6f, stiffness = 300f)) }
                                }
                            }
                            detectDragGestures(
                                onDragStart = { speed.resetTracking(); at = pos.value; dragging = true },
                                onDragEnd = release,
                                onDragCancel = release,
                            ) { change, amount ->
                                change.consume()
                                speed.addPosition(change.uptimeMillis, change.position + at)
                                at = Offset((at.x + amount.x).coerceIn(0f, w - size), (at.y + amount.y).coerceIn(0f, h - size))
                                scope.launch { pos.snapTo(at) }
                            }
                        },
                )
            }
        }

        val origin = TransformOrigin(if (right) 0.95f else 0.05f, yPart.coerceIn(0f, 1f))
        AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).pointerInput(Unit) { detectTapGestures { minimize() } })
        }
        AnimatedVisibility(
            open, Modifier.align(Alignment.BottomCenter),
            enter = scaleIn(spring(dampingRatio = 0.75f), initialScale = 0.1f, transformOrigin = origin) + fadeIn(),
            exit = scaleOut(targetScale = 0.1f, transformOrigin = origin) + fadeOut(),
        ) { ChatPanel(::minimize) }
    }
}

@Composable
private fun ChatPanel(onMinimize: () -> Unit) {
    val ctx = LocalContext.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var input by rememberSaveable { mutableStateOf("") }
    val pull = remember { Animatable(0f) }
    val list = rememberLazyListState()
    val limit = with(LocalDensity.current) { 110.dp.toPx() }
    val left = (Chat.LIMIT - Chat.used).coerceAtLeast(0)
    LaunchedEffect(Unit) { Chat.load(ctx) }
    LaunchedEffect(Chat.messages.size, Chat.messages.lastOrNull()?.text) {
        if (Chat.messages.isNotEmpty()) list.scrollToItem(Chat.messages.lastIndex, Int.MAX_VALUE / 2)
    }
    fun send(q: String) { if (!Chat.sending && left > 0 && q.isNotBlank()) { Chat.send(ctx, q); input = "" } }

    Surface(
        Modifier.statusBarsPadding().imePadding().fillMaxWidth().fillMaxHeight(0.92f)
            .offset { IntOffset(0, pull.value.roundToInt()) }.pointerInput(Unit) { detectTapGestures { } },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 16.dp,
    ) {
        Column(Modifier.navigationBarsPadding()) {
            // Başlıqdan aşağı sürüşdürəndə yığılır
            Row(
                Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Blue, Cyan)))
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(onDragEnd = {
                            if (pull.value > limit) onMinimize() else scope.launch { pull.animateTo(0f, spring()) }
                        }) { _, dy -> scope.launch { pull.snapTo((pull.value + dy).coerceAtLeast(0f)) } }
                    }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChatIcon(Modifier.size(40.dp))
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text("Coğrafiya AI", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Bu gün $left sual qalıb", color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = onMinimize) { Text("▾", color = Color.White, style = MaterialTheme.typography.titleLarge) }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (Chat.messages.isEmpty()) item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Salam! Coğrafiya ilə bağlı sualınızı yazın.")
                        Text(
                            "Cavabları süni intellekt yaradır və səhv ola bilər. Suallar emal üçün AI xidmətinə göndərilir, şəxsi məlumat yazmayın.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        listOf("Kür çayı haqqında danış", "İqlim qurşaqları hansılardır?", "Vulkan necə yaranır?").forEach {
                            SuggestionChip(onClick = { send(it) }, label = { Text(it) })
                        }
                    }
                }
                itemsIndexed(Chat.messages) { i, m ->
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start) {
                        Surface(
                            Modifier.widthIn(max = 300.dp), shape = RoundedCornerShape(18.dp),
                            color = if (m.mine) Blue else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (m.mine) Color.White else MaterialTheme.colorScheme.onSurface,
                        ) {
                            Box(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (m.mine) Text(m.text) else MdText(m.text.ifEmpty { "Yazır…" }, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (!m.mine && m.text.isNotEmpty() && !(Chat.sending && i == Chat.messages.lastIndex)) {
                            m.sources.forEach { (title, url) ->
                                TextButton(onClick = {
                                    val full = if (url.startsWith("http")) url else "https://cografiya.org/" + url.trimStart('/')
                                    runCatching { uri.openUri(full) }
                                }) { Text("🔗 $title") }
                            }
                            if (i == Chat.messages.lastIndex) m.related.forEach { SuggestionChip(onClick = { send(it) }, label = { Text(it) }) }
                            if (!m.error) TextButton(onClick = { Chat.report(i) }, enabled = !m.reported) {
                                Text(if (m.reported) "Şikayət göndərildi" else "⚑ Şikayət et", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    input, { input = it.take(500) }, Modifier.weight(1f), enabled = left > 0, maxLines = 4, shape = RoundedCornerShape(24.dp),
                    placeholder = { Text(if (left > 0) "Sualınızı yazın" else "Limit bitdi, sabah davam edin") },
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(onClick = { send(input) }, enabled = input.isNotBlank() && !Chat.sending && left > 0) { Text("➤") }
            }
        }
    }
}
