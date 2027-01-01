package be.jonathancasters.boardgames.translation

import be.jonathancasters.boardgames.cleanText
import be.jonathancasters.boardgames.toDb
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Repository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Locale

const val MAX_TRANSLATION_LENGTH = 3000
private const val MOST_AT_ONCE = 20

data class Translation(val id: Long, val original: String, val language: String, val english: String) {
    fun from(reader: Locale): String = Locale.of(language).getDisplayLanguage(reader)
}

/** A text as somebody reads it. With a translation, when that is not how it was written. */
data class Wording(val text: String, val translation: Translation? = null)

@Repository
class Translations(private val db: JdbcClient, private val deepL: DeepL, private val clock: Clock) {
    private val log = LoggerFactory.getLogger(javaClass)
    private var restUntil = Instant.MIN

    /** Somebody who reads Dutch sees every text as it was written. */
    fun readIn(language: Locale): (String) -> Wording {
        if (language.language != Locale.ENGLISH.language) return ::Wording
        val known = db.sql(TRANSLATED).query(mapper).list().associateBy { it.original }
        return { text -> known[text]?.let { Wording(it.english, it) } ?: Wording(text) }
    }

    fun find(id: Long): Translation? = db.sql("$TRANSLATED and id = :id").param("id", id).query(mapper).list().firstOrNull()

    fun correct(id: Long, english: String) {
        db.sql("update translations set english = :english where id = :id").param("english", english).param("id", id).update()
    }

    /** Every text is sent once. One that DeepL refuses gets another chance the next day. */
    @Scheduled(cron = "\${app.translations-refresh}")
    fun translateNew() {
        db.sql("$TEXTS delete from translations t where not exists (select from texts where texts.text = t.original)").update()
        if (!deepL.isOn || clock.instant() < restUntil) return
        val waiting = db.sql(
            """
            $TEXTS select distinct on (text) text, about from texts left join translations t on t.original = text
            where t.id is null or (t.language is null and t.asked_at < :again) order by text, about limit :most
            """,
        ).param("again", (clock.instant() - Duration.ofDays(1)).toDb()).param("most", MOST_AT_ONCE)
            .query { row, _ -> row.getString("text") to row.getString("about") }.list()
        waiting.takeWhile { (text, about) -> translate(text, about) }
    }

    /** False when the others have to wait. */
    private fun translate(text: String, about: String): Boolean = deepL.toEnglish(text, about).fold(
        { problem ->
            when (problem) {
                DeepLProblem.TEXT_REFUSED -> keep(text, null, null)
                DeepLProblem.USED_UP -> restUntil = clock.instant() + Duration.ofDays(1)
                DeepLProblem.NO_ANSWER, DeepLProblem.KEY_REFUSED -> restUntil = clock.instant() + Duration.ofHours(1)
            }
            log.info("A text is not translated: {}", problem)
            problem == DeepLProblem.TEXT_REFUSED
        },
        { answer ->
            val english = answer.text.cleanText()
            when {
                answer.language == Locale.ENGLISH.language || english == text -> keep(text, Locale.ENGLISH.language, null)
                english.length in 1..MAX_TRANSLATION_LENGTH -> keep(text, answer.language, english)
                else -> keep(text, null, null)
            }
            true
        },
    )

    private fun keep(original: String, language: String?, english: String?) {
        db.sql(
            """
            insert into translations (original, language, english, asked_at) values (:original, :language, :english, :now)
            on conflict (md5(original)) do update set language = excluded.language, english = excluded.english, asked_at = excluded.asked_at
            """,
        ).param("original", original).param("language", language).param("english", english).param("now", clock.instant().toDb()).update()
    }

    private companion object {
        const val TRANSLATED = "select id, original, language, english from translations where english is not null"
        val mapper = RowMapper { row, _ -> Translation(row.getLong("id"), row.getString("original"), row.getString("language"), row.getString("english")) }

        /** What people write for each other, and what DeepL has to know to understand it. */
        const val TEXTS = """
            with texts as (
                select description as text, 'What the board game "' || name || '" is about, for friends who choose a game.' as about from games where description is not null
                union all
                select r.comment, 'What a player thinks of the board game "' || g.name || '", written for friends.' from ratings r join games g on g.id = r.game_id where r.comment is not null
            )"""
    }
}
