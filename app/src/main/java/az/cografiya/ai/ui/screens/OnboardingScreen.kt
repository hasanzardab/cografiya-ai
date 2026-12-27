package az.cografiya.ai.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import az.cografiya.ai.AppViewModel
import kotlinx.coroutines.launch

private data class OnboardPage(
    val emoji: String,
    val icon: ImageVector,
    val title: String,
    val body: String,
    val accent: Color,
)

private val PAGES = listOf(
    OnboardPage(
        "📚", Icons.Outlined.Quiz, "Testlər və imtahan",
        "KSQ, BSQ və MİQ formatında testlər həll et. Nəticələrin və səhvlərin avtomatik saxlanır.",
        Color(0xFFE0AF15),
    ),
    OnboardPage(
        "📖", Icons.Outlined.MenuBook, "Məlumat bazası",
        "Mövzuları oxu, irəliləyişini izlə. Səhv dəftəri zəif nöqtələrini göstərir və təkrar etməyə kömək edir.",
        Color(0xFF3D7BF2),
    ),
    OnboardPage(
        "🗺️", Icons.Outlined.Explore, "Xəritələr və oyunlar",
        "İnternetsiz xəritələrə bax, böyüt, yüklə. Dağ, düzənlik və digər coğrafiya oyunları ilə öyrən.",
        Color(0xFF14A57F),
    ),
    OnboardPage(
        "🎯", Icons.Outlined.School, "Hədəfini seç",
        "Sazlamalardan Qəbul, Sertifikasiya və ya MİQ seç. Hər gün bir az məşq et — streak və statistikalar motivə edəcək.",
        Color(0xFFF24685),
    ),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(vm: AppViewModel) {
    val pager = rememberPagerState(pageCount = { PAGES.size })
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == PAGES.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = { vm.completeOnboarding() },
                modifier = Modifier.semantics { contentDescription = "Tanıtımı keç" },
            ) { Text("Keç") }
        }

        HorizontalPager(
            state = pager,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .semantics { contentDescription = "Tanıtım səhifəsi ${pager.currentPage + 1} / ${PAGES.size}" },
        ) { page ->
            val p = PAGES[page]
            Column(
                Modifier.fillMaxSize().padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(p.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(p.emoji, style = MaterialTheme.typography.headlineMedium)
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    p.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    p.body,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }

        Row(
            Modifier.padding(vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PAGES.indices.forEach { i ->
                val selected = i == pager.currentPage
                val color by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                    label = "dot",
                )
                Box(
                    Modifier
                        .size(if (selected) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }

        Button(
            onClick = {
                if (last) vm.completeOnboarding()
                else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .semantics { contentDescription = if (last) "Başla" else "Növbəti" },
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                if (last) "Başla" else "Növbəti",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
