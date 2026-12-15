package az.cografiya.ai.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.cografiya.ai.AppViewModel

private val BlueA = Color(0xFF3B82F6)
private val BlueB = Color(0xFF1D4ED8)

/**
 * Giriş ekranı. Hələlik server yoxdur: «Daxil ol» yalnız adı cihazda saxlayır, parol saxlanmır və yoxlanmır.
 * Sosial düymələr gələcək üçün yer tutucudur.
 */
@Composable
fun LoginScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var user by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }
    var keep by rememberSaveable { mutableStateOf(true) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val soon = { Toast.makeText(ctx, "Tezliklə əlavə olunacaq", Toast.LENGTH_SHORT).show() }
    val ring = MaterialTheme.colorScheme.outlineVariant
    val soft = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .drawBehind {
                drawCircle(soft, radius = size.width * 0.45f, center = Offset(0f, 0f))
                drawCircle(ring, radius = size.width * 0.45f, center = Offset(0f, 0f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
                drawCircle(soft, radius = size.width * 0.22f, center = Offset(size.width, size.height * 0.28f))
                drawCircle(soft, radius = size.width * 0.5f, center = Offset(size.width, size.height))
            },
    ) {
        IconButton(
            onClick = { vm.setDarkMode(!dark) },
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)
                .shadow(6.dp, RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(16.dp)),
        ) { Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, "Tema") }

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            Box(
                Modifier.size(120.dp).shadow(14.dp, RoundedCornerShape(36.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(36.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(76.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(BlueA, BlueB))),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Public, null, tint = Color.White, modifier = Modifier.size(46.dp)) }
            }
            Spacer(Modifier.height(24.dp))
            Text("Xoş gəldiniz", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            Text("Davam etmək üçün daxil olun", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
            Spacer(Modifier.height(28.dp))

            val fieldShape = RoundedCornerShape(28.dp)
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedBorderColor = BlueA, unfocusedBorderColor = Color.Transparent,
            )
            OutlinedTextField(
                value = user, onValueChange = { user = it; error = null },
                placeholder = { Text("İstifadəçi adı və ya e-poçt") },
                leadingIcon = { Icon(Icons.Filled.Person, null) },
                singleLine = true, shape = fieldShape, colors = fieldColors,
                modifier = Modifier.fillMaxWidth().shadow(6.dp, fieldShape),
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = pass, onValueChange = { pass = it; error = null },
                placeholder = { Text("Parol") },
                leadingIcon = { Icon(Icons.Filled.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { show = !show }) {
                        Icon(if (show) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, "Parolu göstər")
                    }
                },
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true, shape = fieldShape, colors = fieldColors,
                modifier = Modifier.fillMaxWidth().shadow(6.dp, fieldShape),
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp).align(Alignment.Start)) }

            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = keep, onCheckedChange = { keep = it }, colors = CheckboxDefaults.colors(checkedColor = BlueA))
                Text("Məni xatırla", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(1f))
                Text("Parolu unutmusunuz?", color = BlueA, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.clickable(onClick = soon))
            }
            Spacer(Modifier.height(12.dp))

            val btnShape = RoundedCornerShape(30.dp)
            Box(
                Modifier.fillMaxWidth().height(58.dp).shadow(12.dp, btnShape, ambientColor = BlueA, spotColor = BlueA)
                    .clip(btnShape).background(Brush.horizontalGradient(listOf(BlueA, BlueB)))
                    .clickable {
                        if (user.isBlank() || pass.isBlank()) error = "İstifadəçi adı və parolu daxil edin"
                        else vm.enter(user.trim(), keep)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("Daxil ol", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).size(38.dp).background(Color.White.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.ArrowForward, null, tint = Color.White)
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = BlueA.copy(alpha = 0.5f))
                Text("  VƏ YA BUNLARLA DAVAM ET  ", fontSize = 11.sp, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.weight(1f), color = BlueA.copy(alpha = 0.5f))
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                listOf("G" to Color(0xFFDB4437), "D" to Color(0xFF5865F2), "f" to Color(0xFF1877F2)).forEach { (t, c) ->
                    Box(
                        Modifier.size(width = 74.dp, height = 62.dp).shadow(6.dp, RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(20.dp))
                            .clickable(onClick = soon),
                        contentAlignment = Alignment.Center,
                    ) { Text(t, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = c) }
                }
            }

            Spacer(Modifier.height(20.dp))
            OutlinedButton(
                onClick = { vm.enter(null, true) },
                shape = btnShape, border = BorderStroke(1.5.dp, BlueA),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Qeydiyyatsız davam et", color = BlueA, fontWeight = FontWeight.Bold) }

            Spacer(Modifier.height(22.dp))
            Text("ÖYRƏN  •  TƏKRARLA  •  KƏŞF ET", fontSize = 11.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
