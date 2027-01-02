package be.jonathancasters.boardgames.notifications

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.nights.Answer
import be.jonathancasters.boardgames.nights.GameNight
import org.springframework.context.MessageSource
import org.springframework.stereotype.Component
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MOST_NAMES = 5

/** A later message with the same subject takes the place of the earlier one on the screen. */
data class Message(val title: String, val text: String, val subject: String, val address: String)

/** What is on the screen of the phone. */
@Component
class Messages(private val texts: MessageSource) {

    fun invited(night: GameNight, owner: String, locale: Locale) = about(night, say(locale, "night.on", night.day(locale)), say(locale, "notify.invited", owner), night.facts())

    fun moved(before: GameNight, night: GameNight, locale: Locale) =
        about(night, say(locale, "notify.moved"), say(locale, "notify.moved.text", night.day(locale), before.day(locale)), night.facts())

    fun changed(night: GameNight, locale: Locale) = about(night, say(locale, "night.on", night.day(locale)), say(locale, "notify.changed"), night.facts())

    fun cancelled(night: GameNight, owner: String, locale: Locale) =
        about(night, say(locale, "notify.cancelled", night.day(locale)), say(locale, "notify.cancelled.text", owner), null).copy(address = "/nights")

    fun answered(night: GameNight, friend: Long, name: String, answer: Answer, locale: Locale) =
        about(night, say(locale, "notify.answer.$answer", name), say(locale, "night.on", night.day(locale)), null).copy(subject = "night-${night.id}-$friend")

    fun added(games: List<Game>, locale: Locale): Message {
        val names = games.take(MOST_NAMES).joinToString(", ") { it.name } + if (games.size > MOST_NAMES) "…" else ""
        return games.singleOrNull()?.let { Message(say(locale, "notify.game", it.name), say(locale, "notify.game.text"), "games", "/games/${it.id}") }
            ?: Message(say(locale, "notify.games", games.size), names, "games", "/")
    }

    fun test(locale: Locale) = Message(say(locale, "notify.test.title"), say(locale, "notify.test.text"), "test", "/notifications")

    private fun about(night: GameNight, title: String, text: String, facts: String?) =
        Message(title, listOfNotNull(text, facts).joinToString("\n"), "night-${night.id}", "/nights/${night.id}")

    private fun GameNight.day(locale: Locale) = DateTimeFormatter.ofPattern("EEEE d MMMM", locale).format(date)

    private fun GameNight.facts() = listOfNotNull(time?.toString(), place).joinToString(" · ").ifEmpty { null }

    private fun say(locale: Locale, text: String, vararg filled: Any) = texts.getMessage(text, filled, locale)
}
