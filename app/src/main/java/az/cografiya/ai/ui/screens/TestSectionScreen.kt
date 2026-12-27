package az.cografiya.ai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.TestDef
import az.cografiya.ai.logic.TestEngine
import az.cografiya.ai.logic.TestSections
import az.cografiya.ai.ui.components.ChipRow

/**
 * Bölmənin testləri. Sinif bölmələrində yuxarıda KSQ / BSQ / DQ filtri var ki,
 * müxtəlif növ testlər qarışmasın; Ümumiləşdirici və MİQ bölmələrində filtr yoxdur.
 */
@Composable
fun TestSectionScreen(vm: AppViewModel, key: String, onBack: () -> Unit, onOpen: (TestDef) -> Unit) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val section = TestSections.byKey(key)
    val c = content
    if (section == null) { LaunchedEffect(Unit) { onBack() }; return }
    if (c == null) return

    val inSection = TestSections.testsIn(c.tests, key)
    fun typeOf(t: TestDef) = t.kind.trim().uppercase()
    // Susmaya görə testi olan ilk növ seçilir (boş səhifə görünməsin)
    var selected by rememberSaveable(key) {
        mutableStateOf(TestSections.TYPES.firstOrNull { ty -> inSection.any { typeOf(it) == ty } } ?: TestSections.TYPES.first())
    }
    val ofType = if (section.byType) inSection.filter { typeOf(it) == selected } else inSection
    var level by rememberSaveable(key, selected) { mutableStateOf<String?>(null) }
    val levels = TestSections.levelsIn(ofType)
    val shown = TestEngine.filterTests(ofType, level)

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("← Bütün bölmələr", color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onBack).padding(vertical = 6.dp))
                Text(section.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                if (section.byType) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TestSections.TYPES.forEach { ty ->
                            val n = inSection.count { typeOf(it) == ty }
                            FilterChip(
                                selected = selected == ty,
                                onClick = { selected = ty },
                                label = { Text("$ty ($n)", fontWeight = FontWeight.Bold) },
                            )
                        }
                    }
                }
                if (levels.size > 1) ChipRow(levels, level, { level = it }, allLabel = "Bütün səviyyələr")
            }
        }
        if (shown.isEmpty()) {
            item {
                Text(
                    if (section.byType) "${section.title} üçün $selected testləri tezliklə əlavə olunacaq."
                    else "Bu bölmədə hələ test yoxdur.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(shown, key = { it.id }) { t ->
            TestCard(t, st.results.filter { it.testId == t.id }, onClick = { onOpen(t) })
        }
    }
}
