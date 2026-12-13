package az.cografiya.ai.ai

import az.cografiya.ai.data.Topic
import az.cografiya.ai.logic.AiPrompts
import az.cografiya.ai.logic.LocalAi
import az.cografiya.ai.logic.Txt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiMsg(
    val id: Long,
    val role: String,                 // "user" | "assistant"
    val text: String,                 // ekranda görünən mətn
    val payload: String = text,       // serverə göndərilən (kontekst daxil)
    val streaming: Boolean = false,
    val offline: Boolean = false,
    val topicId: String? = null,      // məlumat bazası mövzusu
    val category: String? = null,     // test kateqoriyası
    val related: List<String> = emptyList(),
    val error: String? = null,
)

/** Tək söhbət: AI axını + oflayn ehtiyat. Həm tam çat, həm kontekstli panel, həm də sətiriçi izah kartı istifadə edir. */
class ChatSession(
    private val scope: CoroutineScope,
    private val ai: AiClient,
    private val local: () -> LocalAi?,
    private val topicLookup: (String) -> Topic?,
    initial: List<UiMsg> = emptyList(),
    private val onSettled: (List<UiMsg>) -> Unit = {},
) {
    private val _msgs = MutableStateFlow(initial)
    val msgs: StateFlow<List<UiMsg>> = _msgs.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private var job: Job? = null
    private var nextId = initial.size.toLong() + 1

    fun clear() {
        job?.cancel()
        _msgs.value = emptyList()
        _busy.value = false
        onSettled(emptyList())
    }

    fun stop() { job?.cancel() }

    private fun mutate(id: Long, f: (UiMsg) -> UiMsg) =
        _msgs.update { list -> list.map { if (it.id == id) f(it) else it } }

    fun ask(question: String, context: String? = null, topicId: String? = null, category: String? = null) {
        val q = question.trim()
        if (q.isEmpty() || _busy.value) return
        val tid = topicId ?: local()?.bestTopicId(q)
        val cat = category ?: tid?.let { topicLookup(it)?.category }
        val uid = nextId++
        val aid = nextId++
        _msgs.update {
            it + UiMsg(uid, "user", q, payload = AiPrompts.compose(context, q)) +
                UiMsg(aid, "assistant", "", streaming = true, topicId = tid, category = cat)
        }
        val turns = _msgs.value
            .filter { it.id != aid && it.text.isNotBlank() && it.error == null }
            .takeLast(6)
            .map { ChatTurn(it.role, if (it.role == "user") it.payload else Txt.clip(it.text, 1100)) }

        _busy.value = true
        job = scope.launch {
            var got = false
            var failure: String? = null
            try {
                ai.stream(turns).collect { e ->
                    when (e) {
                        is AiEvent.Delta -> { got = true; mutate(aid) { m -> m.copy(text = m.text + e.text) } }
                        is AiEvent.Related -> mutate(aid) { m -> m.copy(related = e.titles) }
                        AiEvent.Done -> Unit
                        is AiEvent.Error -> failure = e.message
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                failure = "Gözlənilməz xəta: ${t.message ?: "naməlum"}"
            } finally {
                mutate(aid) { m -> m.copy(streaming = false) }
                _busy.value = false
            }
            if (!got) {
                val off = local()?.answer(q, tid)
                mutate(aid) { m ->
                    m.copy(
                        text = off?.text ?: (failure ?: "Cavab alına bilmədi."),
                        offline = off != null, error = failure,
                        topicId = m.topicId ?: off?.topicId,
                        category = m.category ?: (off?.topicId?.let { topicLookup(it)?.category }),
                    )
                }
            } else if (failure != null) {
                mutate(aid) { m -> m.copy(text = m.text + "\n\n(Cavab yarımçıq qaldı.)") }
            }
            onSettled(_msgs.value)
        }
    }
}
