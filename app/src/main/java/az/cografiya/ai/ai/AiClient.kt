package az.cografiya.ai.ai

import az.cografiya.ai.data.AppJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class ChatTurn(val role: String, val content: String)

@Serializable
private data class AiRequest(val messages: List<ChatTurn>, val stream: Boolean = true)

sealed interface AiEvent {
    data class Delta(val text: String) : AiEvent
    data class Related(val titles: List<String>) : AiEvent
    data object Done : AiEvent
    data class Error(val message: String) : AiEvent
}

interface AiClient {
    fun stream(turns: List<ChatTurn>): Flow<AiEvent>
}

/** cografiya.org-un Supabase Edge Function-u ilə SSE axını: {t:"meta"|"d"|"done"|"err"} */
object AiStream {
    fun parseLine(line: String): AiEvent? {
        if (!line.startsWith("data:")) return null
        val payload = line.removePrefix("data:").trim()
        if (payload.isEmpty()) return null
        return runCatching {
            val o = AppJson.parseToJsonElement(payload).jsonObject
            when (o["t"]?.jsonPrimitive?.content) {
                "d" -> AiEvent.Delta(o["x"]?.jsonPrimitive?.content.orEmpty())
                "meta" -> AiEvent.Related((o["related"] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty())
                "done" -> AiEvent.Done
                "err" -> AiEvent.Error(o["x"]?.jsonPrimitive?.content ?: "AI xətası")
                else -> null
            }
        }.getOrNull()
    }

    fun errorMessage(body: String?, code: Int): String {
        val parsed = runCatching {
            (AppJson.parseToJsonElement(body.orEmpty()) as JsonObject)["error"]?.jsonPrimitive?.content
        }.getOrNull()
        return parsed ?: when (code) {
            429 -> "AI hazırda məşğuldur. Bir az sonra yenə cəhd edin."
            else -> "AI cavab vermədi (kod $code)."
        }
    }
}

class RemoteAiClient(private val endpoint: String) : AiClient {
    override fun stream(turns: List<ChatTurn>): Flow<AiEvent> = flow {
        if (endpoint.isBlank()) { emit(AiEvent.Error("AI ünvanı təyin edilməyib.")); return@flow }
        var handle: DisposableHandle? = null
        try {
            val c = URL(endpoint).openConnection() as HttpURLConnection
            // Axın ləğv ediləndə bloklayan oxumanı dayandırmaq üçün bağlantını bağlayırıq.
            handle = currentCoroutineContext()[Job]?.invokeOnCompletion { c.disconnect() }
            try {
                c.requestMethod = "POST"
                c.connectTimeout = 10_000
                c.readTimeout = 45_000
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                c.setRequestProperty("Accept", "text/event-stream")
                val body = AppJson.encodeToString(AiRequest.serializer(), AiRequest(turns.takeLast(6)))
                    .toByteArray(Charsets.UTF_8)
                c.outputStream.use { it.write(body) }
                val code = c.responseCode
                if (code !in 200..299) {
                    val err = runCatching { c.errorStream?.bufferedReader()?.use { it.readText() } }.getOrNull()
                    emit(AiEvent.Error(AiStream.errorMessage(err, code)))
                    return@flow
                }
                c.inputStream.bufferedReader(Charsets.UTF_8).use { r ->
                    while (true) {
                        val line = r.readLine() ?: break
                        val ev = AiStream.parseLine(line) ?: continue
                        emit(ev)
                        if (ev is AiEvent.Done || ev is AiEvent.Error) break
                    }
                }
            } finally {
                c.disconnect()
            }
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            emit(AiEvent.Error("İnternet bağlantısı yoxdur və ya server cavab vermir."))
        } finally {
            handle?.dispose()
        }
    }.flowOn(Dispatchers.IO)
}
