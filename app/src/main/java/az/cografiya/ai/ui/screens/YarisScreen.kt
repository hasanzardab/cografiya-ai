package az.cografiya.ai.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.YarisApi
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.*

private val MODES = linkedMapOf("ferdi" to "Fərdi", "cut" to "Cütlərlə", "qrup" to "Qruplarla", "mekteb" to "Məktəblərarası")
private fun JsonElement.str(k: String) = (jsonObject[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
private fun JsonElement.num(k: String) = str(k).toIntOrNull() ?: 0
private fun JsonElement.list(k: String) = jsonObject[k] as? JsonArray ?: JsonArray(emptyList())
private fun time(s: Int) = "%d:%02d".format(s / 60, s % 60)

/** Sorğunu işlədir, xətanı mesaj kimi göstərir. */
private suspend fun safe(onError: (String) -> Unit, block: suspend () -> Unit) {
    try { block() } catch (e: CancellationException) { throw e } catch (e: Exception) {
        onError(if (e is IllegalStateException) e.message.orEmpty() else "Xəta. İnterneti yoxlayın.")
    }
}

@Composable
fun YarisScreen(vm: AppViewModel, onBack: () -> Unit, startPage: String = "home") {
    var page by rememberSaveable { mutableStateOf(startPage) }
    var player by rememberSaveable { mutableStateOf("") }   // şagird tokeni
    var hosted by rememberSaveable { mutableStateOf("") }   // müəllimin yarış kodu
    var msg by remember { mutableStateOf("") }
    val back: () -> Unit = {
        msg = ""
        if (page == "home") { onBack() } else { page = if (page == "host") "teacher" else "home" }
        Unit
    }
    BackHandler(onBack = back)
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(onClick = back) { Text("‹ Geri") }
        Text("Yarışlar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        if (msg.isNotEmpty()) Text(msg, color = MaterialTheme.colorScheme.error)
        when (page) {
            "home" -> Join({ msg = it }, onTeacher = { msg = ""; page = "teacher" }, resume = player.isNotEmpty(),
                onResume = { page = "play" }, onJoined = { player = it; msg = ""; page = "play" })
            "play" -> Play(player) { msg = it }
            "teacher" -> Teacher(vm, { msg = it }) { hosted = it; msg = ""; page = "host" }
            "host" -> Host(vm, hosted) { msg = it }
        }
    }
}

@Composable
private fun Field(value: String, label: String, lines: Int = 1, hint: String = "", example: String = "", onChange: (String) -> Unit) =
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = lines == 1, minLines = lines,
        placeholder = { Text(example) }, supportingText = if (hint.isEmpty()) null else ({ Text(hint) }))

@Composable
private fun Wide(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled) { Text(text, fontWeight = FontWeight.Bold) }

@Composable
private fun Pick(label: String, options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ open = true }, Modifier.fillMaxWidth()) { Text("$label: ${options.getOrElse(selected) { "seçin" }} ▾") }
        DropdownMenu(open, { open = false }) {
            options.forEachIndexed { i, o -> DropdownMenuItem({ Text(o) }, { onPick(i); open = false }) }
        }
    }
}

@Composable
private fun Join(say: (String) -> Unit, onTeacher: () -> Unit, resume: Boolean, onResume: () -> Unit, onJoined: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var nick by rememberSaveable { mutableStateOf("") }
    var info by remember { mutableStateOf<JsonElement?>(null) }
    var school by remember { mutableIntStateOf(-1) }
    Field(code, "6 rəqəmli kod", hint = "Kodu müəllimdən alın", example = "123456") { code = it.filter(Char::isDigit).take(6); info = null }
    val i = info
    if (i == null) Wide("Davam et", code.length == 6) {
        scope.launch { safe(say) { info = YarisApi.rpc("yaris_join") { put("p_code", code) }; say("") } }
    } else {
        val schools = i.list("schools").map { it.jsonPrimitive.content }
        Text(i.str("title"), style = MaterialTheme.typography.titleLarge)
        Field(nick, "Adınız və ya ləqəbiniz", hint = "Reytinqdə bu ad görünəcək") { nick = it.take(40) }
        if (i.str("mode") == "mekteb") Pick("Məktəb", schools, school) { school = it }
        Wide("Qoşul", nick.isNotBlank()) {
            scope.launch {
                safe(say) {
                    onJoined(YarisApi.rpc("yaris_join") {
                        put("p_code", code); put("p_nick", nick); put("p_school", schools.getOrNull(school))
                    }.str("token"))
                }
            }
        }
    }
    if (resume) Wide("Son yarışıma qayıt", onClick = onResume)
    HorizontalDivider()
    OutlinedButton(onTeacher, Modifier.fillMaxWidth()) { Text("Müəllim paneli: yarış yarat") }
}

@Composable
private fun Play(token: String, say: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var s by remember { mutableStateOf<JsonElement?>(null) }
    var left by remember { mutableIntStateOf(0) }
    val done = remember { mutableStateListOf<Int>() }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(token) {
        while (true) {
            safe(say) {
                val n = YarisApi.rpc("yaris_state") { put("p_token", token) }
                n.list("answered").forEach { val q = it.jsonPrimitive.int; if (q !in done) done.add(q) }
                left = n.num("seconds_left"); s = n; say("")
            }
            if (s?.str("status") == "finished") break
            delay(3000)
        }
    }
    LaunchedEffect(Unit) { while (true) { delay(1000); if (left > 0) left-- } }
    val st = s ?: return CircularProgressIndicator()
    Text(st.str("title"), style = MaterialTheme.typography.titleLarge)
    when (st.str("status")) {
        "lobby" -> {
            Text("${st.str("nick")}, qoşuldunuz. Müəllimin başlamasını gözləyin.")
            WaitingInfo()
            if (st.str("team").isNotEmpty()) Text(st.str("team"), fontWeight = FontWeight.Bold)
        }
        "running" -> {
            val qs = st.list("questions")
            val order = remember(token, qs.size) { qs.indices.shuffled(kotlin.random.Random(token.hashCode())) }
            val qi = order.firstOrNull { it !in done }
            Text("⏱ ${time(left)}   ${done.size}/${qs.size}", fontWeight = FontWeight.Bold)
            if (qi == null) Text("Bütün sualları cavabladınız. Nəticələr yarış bitəndə görünəcək.")
            else {
                val q = qs[qi]
                Text(q.str("q"), style = MaterialTheme.typography.titleMedium)
                val img = q.str("img")
                if (img.isNotEmpty()) AsyncImage(remember(img) { imageModel(img) }, "Sualın şəkli", Modifier.fillMaxWidth().heightIn(max = 260.dp))
                q.list("opts").forEachIndexed { c, o ->
                    OutlinedButton({
                        busy = true
                        scope.launch {
                            safe(say) {
                                YarisApi.rpc("yaris_answer") { put("p_token", token); put("p_qi", qi); put("p_choice", c) }
                                done.add(qi)
                            }
                            busy = false
                        }
                    }, Modifier.fillMaxWidth(), enabled = !busy) { Text(o.jsonPrimitive.content) }
                }
            }
        }
        else -> Board(st.str("mode"), st.jsonObject["board"]!!)
    }
}

@Composable
private fun Board(mode: String, board: JsonElement) {
    val key = when (mode) { "mekteb" -> "schools"; "cut", "qrup" -> "teams"; else -> "players" }
    Text("Reytinq", fontWeight = FontWeight.Bold)
    board.list(key).forEachIndexed { i, r ->
        Text("${i + 1}. ${r.str(if (key == "players") "nick" else "name")}: ${r.num("score")} bal")
    }
}

@Composable
private fun Teacher(vm: AppViewModel, say: (String) -> Unit, open: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var token by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var mine by remember { mutableStateOf(JsonArray(emptyList())) }
    var sources by remember { mutableStateOf(emptyList<Pair<String, JsonArray>>()) }
    var source by remember { mutableIntStateOf(-1) }   // -1 = öz suallarım
    var mode by remember { mutableIntStateOf(0) }
    var title by rememberSaveable { mutableStateOf("") }
    var own by rememberSaveable { mutableStateOf("") }
    var count by rememberSaveable { mutableStateOf("15") }
    var minutes by rememberSaveable { mutableStateOf("10") }
    var schools by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cg_yaris", Context.MODE_PRIVATE) }
    var hidden by remember { mutableStateOf(prefs.getStringSet("hidden", emptySet()).orEmpty().toSet()) }
    var doomed by remember { mutableStateOf<String?>(null) }
    val images = remember { mutableStateMapOf<Int, String>() }   // sual nömrəsi → şəkil
    var target by rememberSaveable { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            val data = withContext(Dispatchers.IO) { encodeImage(context, uri) }
            if (data == null) say("Şəkil oxunmadı. Başqa şəkil seçin.") else images[target] = data
        }
    }
    LaunchedEffect(Unit) {
        safe(say) {
            token = vm.teacherToken()
            token?.let { mine = YarisApi.rpc("yaris_list", it).jsonArray }
            val app = vm.content.value?.tests.orEmpty().map { t ->
                t.title to JsonArray(t.questions.filter { it.figure == null && it.options.size in 2..6 }.map { q ->
                    buildJsonObject { put("q", q.text); put("opts", JsonArray(q.options.map(::JsonPrimitive))); put("ans", q.answer) }
                })
            }
            sources = (YarisApi.siteExams() + app).filter { it.second.isNotEmpty() }
        }
        loading = false
    }
    if (loading) return CircularProgressIndicator()
    val t = token ?: return Text("Yarış yaratmaq üçün hesabınıza daxil olun (Sazlamalar → çıxış edib yenidən daxil olun).")
    Field(title, "Yarışın adı", hint = "Şagirdlər qoşulanda bu adı görəcək", example = "7-ci sinif: Materiklər") { title = it.take(100) }
    val keys = MODES.keys.toList()
    Pick("Format", MODES.values.toList(), mode) { mode = it }
    Pick("Suallar", listOf("Öz suallarım") + sources.map { "${it.first} (${it.second.size})" }, source + 1) { source = it - 1 }
    if (source < 0) {
        Field(own, "Öz suallarınız", 6, "Düzgün variantın əvvəlinə * qoyun. Sualları boş sətirlə ayırın.",
            "Ən böyük okean hansıdır?\n*A) Sakit\nB) Atlantik") { own = it }
        val total = if (own.isBlank()) 0 else own.trim().split(Regex("""\n\s*\n""")).size
        repeat(total.coerceAtLeast(1)) { n ->
            OutlinedButton({ if (images.remove(n) == null) { target = n; picker.launch("image/*") } }, Modifier.fillMaxWidth()) {
                Text(if (n in images) "✅ ${n + 1}-ci sualın şəklini sil" else "🖼️ ${n + 1}-ci suala şəkil əlavə et")
            }
            images[n]?.let { AsyncImage(remember(it) { imageModel(it) }, "Seçilən şəkil", Modifier.fillMaxWidth().heightIn(max = 160.dp)) }
        }
    }
    else Field(count, "Sual sayı", hint = "Seçilən testdən təsadüfi götürüləcək") { count = it.filter(Char::isDigit).take(3) }
    Field(minutes, "Vaxt (dəqiqə)", hint = "1–120 dəqiqə") { minutes = it.filter(Char::isDigit).take(3) }
    if (keys[mode] == "mekteb") Field(schools, "Hər sətirdə bir məktəb", 3, "Ən azı 2 məktəb yazın") { schools = it }
    Wide("Yarış yarat", !busy) {
        busy = true
        scope.launch {
            safe(say) {
                val qs = if (source < 0) JsonArray(parse(own).mapIndexed { n, q -> images[n]?.let { JsonObject(q.jsonObject + ("img" to JsonPrimitive(it))) } ?: q }) else JsonArray(sources[source].second.shuffled().take((count.toIntOrNull() ?: 15).coerceIn(1, 100)))
                val code = YarisApi.rpc("yaris_create", vm.teacherToken() ?: t) {
                    put("p_title", title); put("p_mode", keys[mode]); put("p_questions", qs)
                    put("p_duration", (minutes.toIntOrNull() ?: 10).coerceIn(1, 120) * 60)
                    put("p_schools", JsonArray(schools.lines().map(::JsonPrimitive))); put("p_top_n", 10)
                }
                open(code.jsonPrimitive.content)
            }
            busy = false
        }
    }
    val visible = mine.filter { it.str("code") !in hidden }
    if (visible.isNotEmpty()) Text("Yarışlarım", fontWeight = FontWeight.Bold)
    visible.forEach { y ->
        Row {
            OutlinedButton({ open(y.str("code")) }, Modifier.weight(1f)) { Text("${y.str("title")} · ${y.str("code")}") }
            TextButton({ shareYaris(context, y.str("title"), y.str("code")) }) { Text("📤") }
            TextButton({ doomed = y.str("code") }) { Text("🗑️ Sil") }
        }
    }
    doomed?.let { code ->
        AlertDialog(
            onDismissRequest = { doomed = null },
            title = { Text("Yarış siyahıdan silinsin?") },
            text = { Text("Kod: $code. Bu cihazdakı siyahıdan silinəcək.") },
            confirmButton = { TextButton({ hidden = hidden + code; prefs.edit().putStringSet("hidden", hidden).apply(); doomed = null }) { Text("Sil") } },
            dismissButton = { TextButton({ doomed = null }) { Text("Ləğv et") } },
        )
    }
}

/** Saytdakı "öz suallarım" formatı. */
private fun parse(text: String): JsonArray {
    val option = Regex("""^\s*(\*)?\s*[A-Fa-f]\)\s*(.+)$""")
    return JsonArray(text.trim().split(Regex("""\n\s*\n""")).mapIndexed { n, block ->
        val q = mutableListOf<String>()
        val opts = mutableListOf<String>()
        val right = mutableListOf<Int>()
        block.lines().forEach { line ->
            val m = option.find(line)
            if (m != null) { if (m.groupValues[1] == "*") right.add(opts.size); opts.add(m.groupValues[2].trim()) }
            else if (opts.isEmpty()) q.add(line.trim())
            else opts[opts.lastIndex] = opts.last() + " " + line.trim()
        }
        if (q.isEmpty() || opts.size !in 2..6 || right.size != 1) error("${n + 1}-ci sualı yoxlayın: 2-6 variant və bir * olmalıdır.")
        buildJsonObject { put("q", q.joinToString("\n")); put("opts", JsonArray(opts.map(::JsonPrimitive))); put("ans", right[0]) }
    })
}

@Composable
private fun Host(vm: AppViewModel, code: String, say: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var d by remember { mutableStateOf<JsonElement?>(null) }
    var groups by remember { mutableIntStateOf(2) }   // 0 = 2 qrup
    suspend fun load() { d = YarisApi.rpc("yaris_host", vm.teacherToken()) { put("p_code", code) } }
    fun act(name: String, args: JsonObjectBuilder.() -> Unit = {}) {
        scope.launch { safe(say) { YarisApi.rpc(name, vm.teacherToken()) { put("p_code", code); args() }; load(); say("") } }
    }
    LaunchedEffect(code) { while (true) { safe(say) { load() }; delay(3000) } }
    val h = d ?: return CircularProgressIndicator()
    val board = h.jsonObject["board"]!!
    val players = board.list("players")
    val mode = h.str("mode")
    Text(h.str("title"), style = MaterialTheme.typography.titleLarge)
    when (h.str("status")) {
        "lobby" -> {
            YarisShareCard(h.str("title"), code)
            Text("Qoşulan: ${players.size}", fontWeight = FontWeight.Bold)
            players.forEach { p ->
                TextButton({ act("yaris_remove") { put("p_player", p.num("id")) } }) { Text("${p.str("nick")} ${p.str("team")}  ✕") }
            }
            if (mode == "qrup") Pick("Qrup sayı", (2..10).map { "$it" }, groups - 2) { groups = it + 2 }
            if (mode == "cut" || mode == "qrup") Wide("Komandaları təsadüfi yarat", players.isNotEmpty()) {
                val ids = players.map { it.str("id") }.shuffled()
                val n = if (mode == "cut") maxOf(1, ids.size / 2) else groups
                act("yaris_set_teams") {
                    putJsonObject("p_teams") { ids.forEachIndexed { i, id -> put(id, "${if (mode == "cut") "Cüt" else "Qrup"} ${i % n + 1}") } }
                }
            }
            Wide("Başlat", players.isNotEmpty()) { act("yaris_start") }
        }
        "running" -> {
            Text("⏱ ${time(h.num("seconds_left"))}", fontSize = 30.sp, fontWeight = FontWeight.Black)
            Board(mode, board)
            Wide("Yarışı bitir") { act("yaris_finish") }
        }
        else -> Board(mode, board)
    }
}
