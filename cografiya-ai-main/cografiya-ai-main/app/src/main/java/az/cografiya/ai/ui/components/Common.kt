package az.cografiya.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import az.cografiya.ai.data.Figure
import az.cografiya.ai.logic.Txt
import coil.compose.AsyncImage

/** **qalın** və "- " siyahı işarələrini dəstəkləyən yüngül mətn. */
@Composable
fun MdText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = Color.Unspecified,
) {
    val annotated = remember(text) {
        buildAnnotatedString {
            text.lines().forEachIndexed { i, raw ->
                if (i > 0) append('\n')
                val t = raw.trimStart()
                val line = if (t.startsWith("- ")) "• " + t.removePrefix("- ") else raw
                Txt.splitBold(line).forEach { (seg, bold) ->
                    if (bold) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(seg) } else append(seg)
                }
            }
        }
    }
    Text(annotated, modifier = modifier, style = style, color = color)
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = modifier)
}

@Composable
fun LoadingBox() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ChipRow(options: List<String>, selected: String?, onSelect: (String?) -> Unit, allLabel: String = "Hamısı") {
    val all = listOf<String?>(null) + options
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(all) { o ->
            FilterChip(selected = selected == o, onClick = { onSelect(o) }, label = { Text(o ?: allLabel) })
        }
    }
}

/** Sxem / xəritə baxışı: toxunanda tam ekran, iki barmaqla yaxınlaşdırma. */
@Composable
fun FigureViewer(figure: Figure, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Card(onClick = { open = true }, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp)) {
            AsyncImage(
                model = figure.src, contentDescription = figure.caption,
                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp), contentScale = ContentScale.Fit,
            )
            Text(
                (figure.caption ?: if (figure.type == "map") "Xəritə" else "Sxem") + " · böyütmək üçün toxun",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
    if (open) {
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            var scale by remember { mutableFloatStateOf(1f) }
            var offset by remember { mutableStateOf(Offset.Zero) }
            val state = rememberTransformableState { zoom, pan, _ ->
                scale = (scale * zoom).coerceIn(1f, 5f)
                offset += pan
            }
            Box(Modifier.fillMaxSize().background(Color.Black).transformable(state)) {
                AsyncImage(
                    model = figure.src, contentDescription = figure.caption,
                    modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                    contentScale = ContentScale.Fit,
                )
                IconButton(onClick = { open = false }, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Bağla", tint = Color.White)
                }
            }
        }
    }
}
