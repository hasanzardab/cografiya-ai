package az.cografiya.ai.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

data class NavItem(val route: String, val label: String, val icon: ImageVector, val accent: Color)

private val BarColor = Color(0xFF1E1D27)
private val Bump = 32.dp
private val Bar = 64.dp
private val Dot = 60.dp

/** Əyri qabarlı naviqasiya: qabar seçilən bölməyə sürüşür, ikon rəngli dairədə yuxarı qalxır. */
@Composable
fun CurvedNavBar(items: List<NavItem>, selected: Int, onSelect: (NavItem) -> Unit) {
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    BoxWithConstraints(Modifier.fillMaxWidth().height(Bump + Bar + inset)) {
        val slot = maxWidth / items.size
        val center by animateFloatAsState(selected + 0.5f, tween(500, easing = FastOutSlowInEasing), label = "bump")

        Canvas(Modifier.fillMaxSize()) {
            val top = Bump.toPx()
            val cx = slot.toPx() * center
            val w = 80.dp.toPx()
            val path = Path().apply {
                moveTo(0f, top)
                lineTo(cx - w, top)
                cubicTo(cx - w * 0.55f, top, cx - w * 0.55f, 0f, cx, 0f)
                cubicTo(cx + w * 0.55f, 0f, cx + w * 0.55f, top, cx + w, top)
                lineTo(size.width, top)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, BarColor)
        }

        items.forEachIndexed { i, item ->
            val on = i == selected
            val p by animateFloatAsState(
                if (on) 1f else 0f,
                if (on) spring(0.6f, Spring.StiffnessLow) else tween(180),
                label = "dot",
            )
            Box(
                Modifier.offset(x = slot * i).width(slot).height(Bump + Bar)
                    .selectable(on, remember { MutableInteractionSource() }, null, role = Role.Tab) { onSelect(item) },
            ) {
                // Seçilməyəndə zolağın ortasında, seçiləndə 17dp yuxarıda
                Box(
                    Modifier.align(Alignment.TopCenter)
                        .offset(y = Bump + (Bar - Dot) / 2 - 17.dp * p)
                        .size(Dot),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.fillMaxSize()
                            .graphicsLayer { scaleX = p; scaleY = p; alpha = p.coerceIn(0f, 1f) }
                            .background(item.accent, CircleShape),
                    )
                    Icon(item.icon, contentDescription = item.label, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}
