package az.cografiya.ai.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp

data class NavItem(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val Bar = 60.dp
private val Raise = 20.dp
private val Bubble = 50.dp
private val Purple = Brush.linearGradient(listOf(Color(0xFFB57BFF), Color(0xFF5B2BD9)))

private val Edge = 12.dp
private val Funnel = 46.dp
private val Blue = Brush.verticalGradient(listOf(Color(0xFF4AA8FF), Color(0xFF1456D9)))

/**
 * Qabarın üst yarısı: zolaqdan maili əyri ilə qalxır və yenə maili enir.
 * [closeAt] verilərsə, alt yarı da eyni cür əyilir (qara dəlik effekti).
 */
private fun funnel(cx: Float, half: Float, top: Float, closeAt: Float? = null) = Path().apply {
    moveTo(cx - half, top)
    cubicTo(cx - half * 0.5f, top, cx - half * 0.55f, 0f, cx, 0f)
    cubicTo(cx + half * 0.55f, 0f, cx + half * 0.5f, top, cx + half, top)
    if (closeAt != null) {
        cubicTo(cx + half * 0.5f, top, cx + half * 0.55f, closeAt, cx, closeAt)
        cubicTo(cx - half * 0.55f, closeAt, cx - half * 0.5f, top, cx - half, top)
    }
    close()
}

/** Yuvarlaq künclü zolaq + seçilmiş tabın üstündə maili qabar (vahid fiqur, bir kölgə ilə). */
private class BumpShape(private val centerX: Dp, private val half: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val bar = Path().apply {
            // Qabar küncə yaxınlaşanda üst künc kiçilir ki, qabarın ucu zolaqdan kənarda qalmasın
            val r = 16.dp.toPx()
            val left = (centerX - half).toPx().coerceIn(0f, r)
            val right = (size.width - (centerX + half).toPx()).coerceIn(0f, r)
            addRoundRect(
                RoundRect(
                    Rect(0f, Raise.toPx(), size.width, size.height),
                    topLeft = CornerRadius(left),
                    topRight = CornerRadius(right),
                    bottomRight = CornerRadius(r),
                    bottomLeft = CornerRadius(r),
                ),
            )
        }
        val bump = funnel(centerX.toPx(), half.toPx(), Raise.toPx())
        Outline.Generic(Path.combine(PathOperation.Union, bar, bump))
    }
}

/**
 * Üzən naviqasiya paneli: hər tabda ikon və ad. Seçilmiş tab dairəvi qabarın içinə qalxır,
 * gündüz temasında zolaq tünd bənövşəyi, qabar mavi, gecə temasında ikon bənövşəyi olur. Qabar tablar arasında sürüşür.
 */
@Composable
fun CurvedNavBar(items: List<NavItem>, selected: Int, onSelect: (NavItem) -> Unit) {
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barColor = if (isDark) Color(0xFF1C1F27) else Color(0xFF2A1766)
    val idle = if (isDark) Color(0xFFA9ADB6) else Color(0xFFC9BFEA)
    val active = Color.White

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = inset + 8.dp)
            .height(Bar + Raise),
    ) {
        val slot = (maxWidth - Edge * 2) / items.size
        val animated by animateDpAsState(
            Edge + slot * selected.coerceAtLeast(0) + slot / 2,
            spring(0.75f, Spring.StiffnessMediumLow),
            label = "bump",
        )
        // Yayın sıçrayışı qabarı kənar tablardan o yana keçirməsin
        val center = animated.coerceIn(Edge + slot / 2, Edge + slot * items.size - slot / 2)
        // Kənar tablarda əyri zolağın yuvarlaq küncünə çıxmasın
        val half = minOf(Funnel, Edge + slot / 2 - 4.dp)
        val shape = BumpShape(center, half)

        Box(Modifier.fillMaxSize().shadow(8.dp, shape).background(barColor, shape))
        if (!isDark && selected >= 0) {
            Box(
                Modifier.fillMaxSize().drawBehind {
                    drawPath(funnel(center.toPx(), half.toPx(), Raise.toPx(), Bubble.toPx()), Blue)
                },
            )
        }

        items.forEachIndexed { i, item ->
            val on = i == selected
            val p by animateFloatAsState(if (on) 1f else 0f, spring(0.7f, Spring.StiffnessMediumLow), label = "icon")
            val iconSize = lerp(22.dp, 28.dp, p)
            // İkonun mərkəzi: adi halda zolağın içində, seçiləndə qabarın mərkəzində
            val iconY = lerp(Raise + 22.dp, Bubble / 2, p)
            Box(
                Modifier
                    .offset(x = Edge + slot * i)
                    .width(slot)
                    .height(Bar + Raise)
                    .selectable(on, remember { MutableInteractionSource() }, null, role = Role.Tab) {
                        onSelect(item)
                    },
            ) {
                Icon(
                    if (on) item.selectedIcon else item.icon,
                    contentDescription = null,
                    tint = if (isDark) idle else lerp(idle, Color.White, p.coerceIn(0f, 1f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = iconY - iconSize / 2)
                        .size(iconSize)
                        .then(if (on && isDark) Modifier.gradient(Purple) else Modifier),
                )
                Text(
                    item.label,
                    color = if (on) active else idle,
                    fontSize = 11.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp),
                )
            }
        }
    }
}

/** İkonu rəng əvəzinə qradiyentlə boyayır. */
private fun Modifier.gradient(brush: Brush): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(brush, blendMode = BlendMode.SrcIn)
    }
