package be.jonathancasters.boardgames

import com.sun.net.httpserver.HttpServer
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.net.InetAddress
import java.net.InetSocketAddress

/** Answers like DeepL. The first address is the one for free accounts. */
object FakeDeepL {
    private val json = JsonMapper()

    /** What it was asked, as it arrived. */
    val asked = mutableListOf<JsonNode>()
    val keys = mutableListOf<String?>()
    /** The text, with its language and how it is in English. Other texts are "nl", with "English: " in front. */
    val known = mutableMapOf<String, Pair<String, String>>()
    /** For the next questions, instead of an answer. */
    val troubles = mutableListOf<Int>()
    var isFreeAccount = true
    var takesInstructions = true

    private fun server(isForFree: Boolean) = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
        createContext("/v2/translate") { request ->
            val question = json.readTree(request.requestBody.readBytes())
            val status = when {
                isForFree != isFreeAccount -> 403
                troubles.isNotEmpty() -> troubles.removeFirst()
                !takesInstructions && question.has("custom_instructions") -> 400
                else -> 200
            }
            if (isForFree == isFreeAccount) { asked.add(question); keys += request.requestHeaders.getFirst("Authorization") }
            val text = question["text"][0].asString()
            val (language, english) = known[text] ?: ("NL" to "English: $text")
            val answer = mapOf("translations" to listOf(mapOf("detected_source_language" to language, "text" to english)))
            request.responseHeaders.add("Content-Type", "application/json")
            request.sendResponseHeaders(status, 0)
            request.responseBody.use { it.write(json.writeValueAsBytes(if (status == 200) answer else mapOf("message" to "No"))) }
        }
        start()
    }

    val addresses = listOf(true, false).map { "http://localhost:${server(it).address.port}" }

    val texts get() = asked.map { it["text"][0].asString() }

    fun reset() {
        listOf(asked, keys, troubles).forEach { it.clear() }
        known.clear()
        isFreeAccount = true
        takesInstructions = true
    }
}
