package be.jonathancasters.boardgames.translation

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import be.jonathancasters.boardgames.AppSettings
import com.fasterxml.jackson.annotation.JsonProperty
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.http.client.BufferingClientHttpRequestFactory
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import java.net.http.HttpClient
import java.time.Duration

enum class DeepLProblem { NO_ANSWER, BUSY, KEY_REFUSED, USED_UP, TEXT_REFUSED }

data class InEnglish(val text: String, /** Of the original, like "nl". */ val language: String)

/** DeepL allows ten of these, each at most 300 characters. It follows one clear wish per line best, in English, about what to do and not what to avoid. */
private val style = listOf(
    "Write natural British English, with British spelling and everyday British expressions.",
    "Use the relaxed, friendly tone of somebody who tells friends about a board game.",
    "When a literal translation sounds stiff, rephrase the sentence the way a native speaker would say it, with the same meaning.",
    "Replace a joke or saying with an English one that has the same effect.",
    "Keep every opinion exactly as strong as in the original, also when it is negative.",
    "Use the words that English-speaking board gamers use, such as deck building, worker placement and expansion.",
    "Keep the names of games, people and places as they are written.",
)

private val possibleKey = Regex("[\\x21-\\x7E]+")

/** Translates with https://developers.deepl.com/api-reference/translate */
@Component
class DeepL(private val settings: AppSettings) {
    private data class Answer(val translations: List<Translated>?)
    private data class Translated(val text: String?, @param:JsonProperty("detected_source_language") val language: String?)

    private val log = LoggerFactory.getLogger(javaClass)
    private val key = settings.deepl.key.trim()
    private val connection = JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build())
        .apply { setReadTimeout(settings.deepl.timeout) }
    /** Sends each question in one piece with its length, which every server understands. */
    private val client = RestClient.builder().requestFactory(BufferingClientHttpRequestFactory(connection)).build()

    val isOn = possibleKey.matches(key)

    /** The context says what the text is about, and is not translated. */
    fun toEnglish(text: String, context: String): Either<DeepLProblem, InEnglish> = either {
        val question = mapOf("text" to listOf(text), "target_lang" to "EN-GB", "context" to context)
        ask(question + ("custom_instructions" to style)).getOrElse { problem ->
            if (problem != DeepLProblem.TEXT_REFUSED && problem != DeepLProblem.KEY_REFUSED) raise(problem)
            // Better a plain translation than none, when an account may not give instructions
            ask(question).bind().also { log.warn("DeepL refused our instructions, so this translation is a plain one") }
        }
    }

    /** Free accounts have an address of their own, and refuse or are refused at the other one. */
    private fun ask(question: Map<String, Any>): Either<DeepLProblem, InEnglish> =
        settings.deepl.urls.asSequence().map { askAt(it, question) }.firstOrNull { it.leftOrNull() != DeepLProblem.KEY_REFUSED }
            ?: DeepLProblem.KEY_REFUSED.left().also { log.warn("DeepL refuses the key. Store it again with server/secrets.sh deepl") }

    private fun askAt(url: String, question: Map<String, Any>): Either<DeepLProblem, InEnglish> = try {
        client.post().uri("$url/v2/translate").header("Authorization", "DeepL-Auth-Key $key").contentType(MediaType.APPLICATION_JSON).body(question).exchange { _, response ->
            when (response.statusCode.value()) {
                200 -> response.bodyTo(Answer::class.java)?.translations?.firstOrNull()?.toEnglish()?.right() ?: DeepLProblem.NO_ANSWER.left()
                400, 413 -> DeepLProblem.TEXT_REFUSED.left()
                403 -> DeepLProblem.KEY_REFUSED.left()
                429, 529 -> DeepLProblem.BUSY.left()
                456 -> DeepLProblem.USED_UP.left()
                else -> DeepLProblem.NO_ANSWER.left()
            }
        }
    } catch (problem: RestClientException) {
        log.info("No answer from DeepL: {}", problem.toString())
        DeepLProblem.NO_ANSWER.left()
    }

    private fun Translated.toEnglish(): InEnglish? = if (text == null || language == null) null else InEnglish(text, language.lowercase())
}
