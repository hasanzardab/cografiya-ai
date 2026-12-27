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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

data class NavItem(val route: String, val label: String, val icon: ImageVector, val accent: Color)

// Yığcam ölçü. Bump yalnız yuxarıya «daşır» — Scaffold hündürlüyünə daxil deyil, ona görə zolaq yaranmır.
private val Bump = 22.dp
private val Bar = 52.dp
private val Dot = 46.dp

/**
 * Əyri qabarlı naviqasiya.
 * Scaffold-a verilən hündürlük yalnız [Bar] + system inset-dir;
 * qabar (Bump) məzmunun üzərinə negative offset ilə çıxır — ana ekran rəngində boş zolaq qalmır.
 */
@Composable
fun CurvedNavBar(items: List<NavItem>, selected: Int, onSelect: (NavItem) -> Unit) {
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barColor = if (isDark) Color(0xF212151A) else Color(0xF21E1D27)
    val idleIcon = if (isDark) Color(0xFFB0B4BA) else Color(0xFFE8E8EC)

    // Scaffold yalnız Bar + inset qədər yer tutur → yuxarıda boş zolaq yoxdur
    BoxWithConstraints(Modifier.fillMaxWidth().height(Bar + inset)) {
        val slot = maxWidth / items.size
        val center by animateFloatAsState(selected + 0.5f, tween(500, easing = FastOutSlowInEasing), label = "bump")

        // Qabar + bar birlikdə yuxarıya Bump qədər daşır (məzmunun üzərinə)
        Box(
            Modifier
                .fillMaxWidth()
                .height(Bump + Bar + inset)
                .offset(y = -Bump)
                .align(Alignment.BottomStart),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val top = Bump.toPx()
                val cx = slot.toPx() * center
                val w = 64.dp.toPx()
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
                drawPath(path, barColor)
            }

            items.forEachIndexed { i, item ->
                val on = i == selected
                val p by animateFloatAsState(
                    if (on) 1f else 0f,
                    if (on) spring(0.6f, Spring.StiffnessLow) else tween(180),
                    label = "dot",
                )
                Box(
                    Modifier
                        .offset(x = slot * i)
                        .width(slot)
                        .height(Bump + Bar)
                        .selectable(on, remember { MutableInteractionSource() }, null, role = Role.Tab) {
                            onSelect(item)
                        },
                ) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = Bump + (Bar - Dot) / 2 - 14.dp * p)
                            .size(Dot),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = p
                                    scaleY = p
                                    alpha = p.coerceIn(0f, 1f)
                                }
                                .background(item.accent, CircleShape),
                        )
                        Icon(
                            item.icon,
                            contentDescription = item.label,
                            tint = if (on) Color.White else idleIcon,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}
