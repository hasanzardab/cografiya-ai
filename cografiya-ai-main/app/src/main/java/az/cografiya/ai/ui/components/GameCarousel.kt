package az.cografiya.ai.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.cografiya.ai.logic.GameItem
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

/** Oyun karuseli: ortadakı kart böyük, qonşular kənardan görünür; özü sürüşür, altında nöqtələr. */
@Composable
fun GameCarousel(games: List<GameItem>, onOpen: (String) -> Unit) {
    if (games.isEmpty()) return
    val middle = Int.MAX_VALUE / 2
    val pager = rememberPagerState(initialPage = middle - middle % games.size) { Int.MAX_VALUE }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged, games.size) {
        while (!dragged) {
            delay(3500)
            pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(700, easing = FastOutSlowInEasing))
        }
    }
    val float by rememberInfiniteTransition(label = "float").animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatY",
    )

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val card = minOf(maxWidth * 0.66f, 300.dp)
            HorizontalPager(
                state = pager,
                pageSize = PageSize.Fixed(card),
                contentPadding = PaddingValues(horizontal = (maxWidth - card) / 2),
            ) { page ->
                val game = games[page % games.size]
                val shape = RoundedCornerShape(24.dp)
                fun offset() = (pager.currentPage - page) + pager.currentPageOffsetFraction
                Column(
                    Modifier
                        .graphicsLayer {
                            val o = offset().coerceIn(-1f, 1f)
                            val s = 1f - 0.16f * o.absoluteValue
                            scaleX = s; scaleY = s
                            alpha = 1f - 0.45f * o.absoluteValue
                            rotationY = 18f * o
                        }
                        .padding(horizontal = 6.dp, vertical = 14.dp)
                        .fillMaxWidth().height(280.dp)
                        .shadow(12.dp, shape).clip(shape)
                        .background(Brush.linearGradient(cardGradient(game.id)))
                        .clickable { onOpen(game.id) }
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(128.dp)
                            .graphicsLayer { translationY = float * 6.dp.toPx(); translationX = offset() * 40.dp.toPx() }
                            .clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) { Text(game.emoji, fontSize = 68.sp) }
                    Spacer(Modifier.height(18.dp))
                    Text(game.title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 2)
                    Spacer(Modifier.height(6.dp))
                    Text("${game.kind} · ${game.meta}", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val current = pager.currentPage % games.size
            games.indices.forEach { i ->
                val width by animateDpAsState(if (i == current) 18.dp else 6.dp, label = "dot")
                Box(Modifier.size(width, 6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (i == current) 0.8f else 0.25f)))
            }
        }
    }
}
