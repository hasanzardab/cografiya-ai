package az.cografiya.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import az.cografiya.ai.ai.AiClient
import az.cografiya.ai.ai.ChatSession
import az.cografiya.ai.ai.RemoteAiClient
import az.cografiya.ai.ai.UiMsg
import az.cografiya.ai.data.AppRepository
import az.cografiya.ai.data.ChatMessage
import az.cografiya.ai.data.Content
import az.cografiya.ai.data.Question
import az.cografiya.ai.data.TestDef
import az.cografiya.ai.data.UserState
import az.cografiya.ai.logic.AiPrompts
import az.cografiya.ai.logic.Analytics
import az.cografiya.ai.logic.LocalAi
import az.cografiya.ai.logic.TestEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Aktiv test sessiyası (məşq və ya imtahan rejimi). */
data class Session(
    val title: String,
    val testId: String?,
    val questions: List<Question>,
    val instant: Boolean,                 // true = cavabdan dərhal sonra nəticə + AI izahı
    val timeSec: Int,                     // 0 = limitsiz
    val index: Int = 0,
    val chosen: Map<Int, Int> = emptyMap(),
    val startedAt: Long = System.currentTimeMillis(),
    val code: String = "",               // testin qısa kodu (KSQ, BSQ 1...)
) {
    val current: Question get() = questions[index]
    val isLast: Boolean get() = index == questions.lastIndex
}

/** Kontekstli sual panelinin konteksti (sual, seçilmiş variant, mövzu...). */
data class PanelContext(
    val label: String,
    val context: String,
    val topicId: String? = null,
    val category: String? = null,
    val suggestions: List<String> = emptyList(),
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppRepository(app)
    val state: StateFlow<UserState> = repo.state

    private val _content = MutableStateFlow<Content?>(null)
    val content: StateFlow<Content?> = _content.asStateFlow()
    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    private val ai: AiClient = RemoteAiClient(BuildConfig.AI_ENDPOINT)
    private var local: LocalAi? = null

    private fun newSessionInternal(initial: List<UiMsg> = emptyList(), onSettled: (List<UiMsg>) -> Unit = {}) =
        ChatSession(viewModelScope, ai, { local }, { id -> _content.value?.topicById?.get(id) }, initial, onSettled)

    /** Sətiriçi (məs. izah kartı) üçün müstəqil söhbət. */
    fun newSession(): ChatSession = newSessionInternal()

    /** AI Mentor tam çat ekranı (yaddaşda saxlanır). */
    val mentor: ChatSession = newSessionInternal(
        initial = repo.state.value.chat.mapIndexed { i, m ->
            UiMsg(i + 1L, m.role, m.text, topicId = m.topicId)
        },
        onSettled = { msgs ->
            val saved = msgs.filter { !it.streaming && it.text.isNotBlank() }.takeLast(40)
                .map { ChatMessage(it.role, it.text, System.currentTimeMillis(), it.topicId) }
            repo.update { it.copy(chat = saved) }
        },
    )

    /** Test/oxu içində açılan yarım-ekran sual paneli. */
    val panel: ChatSession = newSessionInternal()
    private val _panelCtx = MutableStateFlow<PanelContext?>(null)
    val panelContext: StateFlow<PanelContext?> = _panelCtx.asStateFlow()

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val c = repo.loadContent()
                local = LocalAi(c.topics)
                _content.value = c
            } catch (e: Exception) {
                _loadError.value = e.message ?: "Məlumat yüklənmədi"
            }
        }
    }

    // ---------- Giriş (cografiya.org ilə eyni Supabase hesabı və ya qonaq) ----------
    private val _sessionEntered = MutableStateFlow(false)
    val sessionEntered: StateFlow<Boolean> = _sessionEntered.asStateFlow()

    /** Qonaq: account == null. remember == false → hesab yalnız bu açılış üçün (diskdə saxlanmır). */
    fun enter(account: az.cografiya.ai.data.SupabaseAuth.Account?, remember: Boolean) {
        _sessionEntered.value = true
        repo.update {
            it.copy(
                entered = remember,
                username = account?.name.orEmpty(),
                email = if (remember) account?.email.orEmpty() else "",
                refreshToken = if (remember) account?.refreshToken.orEmpty() else "",
            )
        }
    }
    fun setDarkMode(dark: Boolean?) = repo.update { it.copy(darkMode = dark) }

    // ---------- Ayarlar ----------
    fun setGoal(goal: String) = repo.update { it.copy(goal = goal) }
    fun setFontScale(v: Float) = repo.update { it.copy(fontScale = v.coerceIn(0.8f, 1.6f)) }
    fun setReadProgress(topicId: String, p: Float) = repo.update {
        val old = it.readProgress[topicId] ?: 0f
        val moved = if (p > old + 0.04f || (p >= 0.999f && old < 0.999f)) it.copy(readProgress = it.readProgress + (topicId to p.coerceAtMost(1f))) else it
        if (moved.lastTopicId != topicId) moved.copy(lastTopicId = topicId) else moved
    }

    /** Hesabdan çıxış: giriş ekranı yenidən açılır. */
    fun signOut() {
        _sessionEntered.value = false
        repo.update { it.copy(entered = false, username = "", email = "", refreshToken = "") }
    }

    // ---------- Test sessiyası ----------
    private fun begin(title: String, testId: String?, qs: List<Question>, instant: Boolean, timeSec: Int, code: String = ""): Boolean {
        if (qs.isEmpty()) return false
        _session.value = Session(title, testId, qs, instant, timeSec, code = code)
        return true
    }

    fun startTest(test: TestDef, instant: Boolean, timed: Boolean): Boolean =
        begin(test.title, test.id, test.questions, instant, TestEngine.timeLimit(test, test.questions.size, timed), test.code)

    /** "Sürətli 10 sual": hədəf (MİQ/KSQ/BSQ) üzrə təsadüfi 10 sual. */
    fun startQuick(count: Int = 10): Boolean {
        val c = _content.value ?: return false
        val goal = state.value.goal
        val pool = c.tests.filter { it.kind == goal }.flatMap { it.questions }.ifEmpty { c.allQuestions }
        return begin("Sürətli $count sual", null, TestEngine.pickQuick(pool, count), true, 0)
    }

    fun startCategoryQuiz(category: String, count: Int = 5): Boolean {
        val c = _content.value ?: return false
        val title = c.categoryTitle(category)
        return begin("$title: $count sual", null, TestEngine.forCategory(c.allQuestions, category, count), true, 0)
    }

    fun startMistakeQuiz(count: Int = 10): Boolean {
        val c = _content.value ?: return false
        val qs = state.value.mistakes.filter { !it.mastered }.sortedByDescending { it.count }
            .mapNotNull { c.questionIndex[it.questionId] }.take(count)
        return begin("Səhv dəftəri: mini-test", null, qs, true, 0)
    }

    fun startFromQuestions(ids: List<String>, title: String): Boolean {
        val c = _content.value ?: return false
        return begin(title, null, ids.mapNotNull { c.questionIndex[it] }, true, 0)
    }

    fun choose(option: Int) = _session.update { s ->
        if (s == null || (s.instant && s.chosen.containsKey(s.index))) s
        else if (!s.instant && s.chosen[s.index] == option) s.copy(chosen = s.chosen - s.index)   // imtahan rejimi: eyni variantı təkrar basmaq seçimi ləğv edir
        else s.copy(chosen = s.chosen + (s.index to option))
    }

    fun goTo(i: Int) = _session.update { s -> if (s != null && i in s.questions.indices) s.copy(index = i) else s }

    fun previous() = _session.update { s -> if (s != null && s.index > 0) s.copy(index = s.index - 1) else s }

    /** Növbəti suala keç; sonuncudursa testi bitir və nəticə id-sini qaytar. */
    fun advance(onFinished: (String) -> Unit) {
        val s = _session.value ?: return
        if (s.isLast) finish(onFinished) else _session.value = s.copy(index = s.index + 1)
    }

    fun finish(onFinished: (String) -> Unit) {
        val s = _session.value ?: return
        val now = System.currentTimeMillis()
        val result = TestEngine.buildResult("r$now", s.testId, s.title, s.questions, s.chosen, s.startedAt, now)
        repo.update { st ->
            st.copy(
                results = (listOf(result) + st.results).take(60),
                mistakes = TestEngine.applyMistakes(st.mistakes, result.answers, now),
                activeDays = Analytics.addDay(st.activeDays, LocalDate.now()),
            )
        }
        _session.value = null
        onFinished(result.id)
    }

    fun discardSession() { _session.value = null }

    // ---------- Kontekstli sual paneli ----------
    fun openPanel(ctx: PanelContext) { panel.clear(); _panelCtx.value = ctx }
    fun closePanel() { panel.stop(); _panelCtx.value = null }
    fun askPanel(text: String) {
        val ctx = _panelCtx.value ?: return
        panel.ask(text, ctx.context, ctx.topicId, ctx.category)
    }

    fun questionPanel(q: Question, chosen: Int?, revealed: Boolean) = PanelContext(
        label = "Sual və ${if (chosen != null && chosen >= 0) "seçdiyin variant" else "variantlar"} kontekstdədir",
        context = AiPrompts.questionContext(q, chosen, revealed),
        category = q.topic,
        suggestions = listOf("Bunu sadə dildə izah et", "Başqa nümunə ver", "Yadda saxlamaq üçün qayda"),
    )
}
