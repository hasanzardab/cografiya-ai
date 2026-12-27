package az.cografiya.ai.logic

/** Yarışın qoşulma linki və paylaşılan mətn. */
object YarisShare {
    fun link(code: String): String = "https://cografiya.org/yarislar.html?kod=$code"

    fun message(title: String, code: String): String {
        val head = if (title.isBlank()) "Coğrafiya.org yarışı" else "Coğrafiya.org yarışı: $title"
        return "$head\nKod: $code\nQoşulmaq üçün: ${link(code)}"
    }
}
