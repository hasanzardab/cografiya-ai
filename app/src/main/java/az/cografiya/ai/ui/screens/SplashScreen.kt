package az.cografiya.ai.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import az.cografiya.ai.R
import kotlinx.coroutines.flow.first

/** Açılış ekranı: loqo, progresbar və şüar. Məzmun hazır olanda zolaq dolur və ekran bağlanır. */
@Composable
fun SplashScreen(ready: Boolean, onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val isReady by rememberUpdatedState(ready)
    val done by rememberUpdatedState(onDone)

    LaunchedEffect(Unit) {
        progress.animateTo(0.85f, tween(700, easing = FastOutSlowInEasing))
        snapshotFlow { isReady }.first { it }
        progress.animateTo(1f, tween(200))
        done()
    }

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        // Loqo tam mərkəzdədir ki, sistem açılış ekranından keçid sıçrayışsız olsun.
        Image(painterResource(R.drawable.splash_logo), contentDescription = "Coğrafiya.org", Modifier.size(176.dp))
        Column(
            Modifier.offset(y = 144.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier.width(200.dp).height(6.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Text(
                "Dünyanı kəşf et",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
