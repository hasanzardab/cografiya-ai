package az.cografiya.ai.ui.screens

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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.R
import az.cografiya.ai.ui.components.GeoBackdrop
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import az.cografiya.ai.data.SupabaseAuth
import kotlinx.coroutines.launch

internal val AccentA = Color(0xFF0D8A76)
internal val AccentB = Color(0xFF0B5D4E)

/**
 * Giriş / qeydiyyat ekranı. Hesablar cografiya.org ilə eynidir (Supabase Auth: e-poçt + parol və ya Google/Gmail).
 * «Qeydiyyatsız davam et» hesabsız, yalnız cihazda işləyir.
 */
@Composable
fun LoginScreen(vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val authMsg by vm.authMessage.collectAsStateWithLifecycle()
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var register by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var grade by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var pass2 by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }
    var keep by rememberSaveable { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var msg by rememberSaveable { mutableStateOf<String?>(null) }
    var msgOk by rememberSaveable { mutableStateOf(false) }
    var gradeOpen by remember { mutableStateOf(false) }
    val ring = MaterialTheme.colorScheme.outlineVariant
    val soft = MaterialTheme.colorScheme.surfaceContainerHigh

    fun fail(t: String) { msg = t; msgOk = false }
    fun ok(t: String) { msg = t; msgOk = true }

    fun submit() {
        val mail = email.trim()
        if (register) {
            if (name.isBlank() || mail.isBlank() || grade.isBlank() || pass.isBlank()) return fail("Bütün xanaları doldurun.")
            if (pass.length < 8) return fail("Parol ən azı 8 simvol olmalıdır.")
            if (pass != pass2) return fail("Parollar eyni deyil.")
            busy = true; msg = null
            scope.launch {
                SupabaseAuth.signUp(mail, pass, name.trim(), grade)
                    .onSuccess {
                        when (it) {
                            is SupabaseAuth.SignUpResult.SignedIn -> vm.enter(it.account, keep)
                            SupabaseAuth.SignUpResult.ConfirmEmail -> {
                                pass = ""; pass2 = ""; register = false
                                ok("Təsdiq linki e-poçtunuza göndərildi. Linkə keçdikdən sonra daxil ola bilərsiniz.")
                            }
                        }
                    }
                    .onFailure { fail(it.message ?: "Xəta baş verdi.") }
                busy = false
            }
        } else {
            if (mail.isBlank() || pass.isBlank()) return fail("E-poçt və parolu daxil edin.")
            busy = true; msg = null
            scope.launch {
                SupabaseAuth.signIn(mail, pass)
                    .onSuccess { vm.enter(it, keep) }
                    .onFailure { fail(it.message ?: "Xəta baş verdi.") }
                busy = false
            }
        }
    }

    LaunchedEffect(authMsg) { authMsg?.let { fail(it); vm.clearAuthMessage() } }

    fun google() {
        msg = null
        val uri = SupabaseAuth.googleSignInUri(ctx, keep)
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            .onFailure { fail("Brauzer tapılmadı. Google ilə giriş üçün brauzer lazımdır.") }
    }

    fun forgot() {
        val mail = email.trim()
        if (mail.isBlank()) return fail("E-poçt ünvanını yazın, sonra yenidən bu düyməyə basın.")
        busy = true; msg = null
        scope.launch {
            SupabaseAuth.recover(mail)
                .onSuccess { ok("Bu e-poçt qeydiyyatlıdırsa, parolu yeniləmək üçün link göndərildi.") }
                .onFailure { fail(it.message ?: "Xəta baş verdi.") }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        GeoBackdrop(dark)

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(if (register) 8.dp else 32.dp))
            Box(
                Modifier.size(if (register) 96.dp else 124.dp).shadow(14.dp, CircleShape)
                    .background(Color.White, CircleShape).padding(5.dp).clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.app_logo), contentDescription = "Coğrafiya.org",
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(if (register) "Qeydiyyat" else "Xoş gəldiniz", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            Text(
                if (register) "cografiya.org hesabı yaradın" else "Davam etmək üçün daxil olun",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp,
            )
            Spacer(Modifier.height(22.dp))

            val fieldShape = RoundedCornerShape(28.dp)
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedBorderColor = AccentA, unfocusedBorderColor = Color.Transparent,
            )
            val fm = Modifier.fillMaxWidth().shadow(6.dp, fieldShape)

            if (register) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it; msg = null }, placeholder = { Text("Ad və soyad") },
                    leadingIcon = { Icon(Icons.Filled.Person, null) }, singleLine = true, shape = fieldShape, colors = fieldColors, modifier = fm,
                )
                Spacer(Modifier.height(12.dp))
            }
            OutlinedTextField(
                value = email, onValueChange = { email = it; msg = null }, placeholder = { Text("E-poçt") },
                leadingIcon = { Icon(Icons.Filled.Email, null) }, singleLine = true, shape = fieldShape, colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = fm,
            )
            Spacer(Modifier.height(12.dp))
            if (register) {
                Box(fm) {
                    OutlinedTextField(
                        value = grade, onValueChange = {}, readOnly = true, placeholder = { Text("Sinif / hədəf") },
                        leadingIcon = { Icon(Icons.Filled.School, null) }, trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
                        singleLine = true, shape = fieldShape, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
                    )
                    Box(Modifier.matchParentSize().clip(fieldShape).clickable { gradeOpen = true })
                    DropdownMenu(expanded = gradeOpen, onDismissRequest = { gradeOpen = false }) {
                        SupabaseAuth.GRADES.forEach { g ->
                            DropdownMenuItem(text = { Text(g) }, onClick = { grade = g; gradeOpen = false; msg = null })
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            OutlinedTextField(
                value = pass, onValueChange = { pass = it; msg = null }, placeholder = { Text(if (register) "Parol (ən azı 8 simvol)" else "Parol") },
                leadingIcon = { Icon(Icons.Filled.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { show = !show }) {
                        Icon(if (show) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, "Parolu göstər")
                    }
                },
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true, shape = fieldShape, colors = fieldColors, modifier = fm,
            )
            if (register) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pass2, onValueChange = { pass2 = it; msg = null }, placeholder = { Text("Parolu təkrarlayın") },
                    leadingIcon = { Icon(Icons.Filled.Lock, null) },
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true, shape = fieldShape, colors = fieldColors, modifier = fm,
                )
            }
            msg?.let {
                Text(
                    it, style = MaterialTheme.typography.bodySmall,
                    color = if (msgOk) Color(0xFF15803D) else MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp).align(Alignment.Start),
                )
            }

            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = keep, onCheckedChange = { keep = it }, colors = CheckboxDefaults.colors(checkedColor = AccentA))
                Text("Məni xatırla", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(1f))
                if (!register) {
                    Text("Parolu unutmusunuz?", color = AccentA, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.clickable(enabled = !busy) { forgot() })
                }
            }
            Spacer(Modifier.height(10.dp))

            val btnShape = RoundedCornerShape(30.dp)
            Box(
                Modifier.fillMaxWidth().height(58.dp).shadow(12.dp, btnShape, ambientColor = AccentA, spotColor = AccentA)
                    .clip(btnShape).background(Brush.horizontalGradient(listOf(AccentA, AccentB)).let { if (busy) Brush.horizontalGradient(listOf(AccentA.copy(alpha = 0.6f), AccentB.copy(alpha = 0.6f))) else it })
                    .clickable(enabled = !busy) { submit() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (busy) "Gözləyin…" else if (register) "Qeydiyyatdan keç" else "Daxil ol",
                    color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                )
                if (!busy) Box(Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).size(38.dp).background(Color.White.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.ArrowForward, null, tint = Color.White)
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (register) "Hesabınız var? " else "Hesabınız yoxdur? ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (register) "Daxil olun" else "Qeydiyyatdan keçin", color = AccentA, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.clickable(enabled = !busy) { register = !register; msg = null },
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = AccentA.copy(alpha = 0.5f))
                Text("  VƏ YA  ", fontSize = 11.sp, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.weight(1f), color = AccentA.copy(alpha = 0.5f))
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { google() }, enabled = !busy,
                shape = btnShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF1F2937)),
                border = BorderStroke(1.dp, Color(0xFFDADCE0)),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Box(Modifier.size(24.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = Color(0xFF4285F4))) { append("G") }
                        },
                        fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text("Google (Gmail) ilə davam et", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { vm.enter(null, true) }, enabled = !busy,
                shape = btnShape, border = BorderStroke(1.5.dp, AccentA),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Qeydiyyatsız davam et", color = AccentA, fontWeight = FontWeight.Bold) }

            Spacer(Modifier.height(20.dp))
            Text("ÖYRƏN  •  TƏKRARLA  •  KƏŞF ET", fontSize = 11.sp, letterSpacing = 2.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Düymə sütunun ÜSTÜNDƏ çəkilməlidir, əks halda toxunuşu sütun tutur və işləmir
        IconButton(
            onClick = { vm.setDarkMode(!dark) },
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)
                .shadow(6.dp, RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(16.dp)),
        ) { Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, "Tema") }
    }
}
