package be.jonathancasters.boardgames.games

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.cleanLine
import java.text.Collator
import java.util.Locale
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.ui.Model

enum class LabelKind(val table: String, val countGames: String) {
    MECHANICS("mechanics", "select count(*) from games g where mechanic_id = :id or exists (select from game_extra_mechanics e where e.game_id = g.id and e.mechanic_id = :id)"),
    TAGS("tags", "select count(*) from game_tags where tag_id = :id"),
}

/** The other language when one is missing. */
data class Translated(val english: String?, val dutch: String?) {
    fun of(locale: Locale): String? = if (locale.language == "nl") dutch ?: english else english ?: dutch
}

/** The code is for mechanics that came with the app. It stays when the owner changes the name. */
data class Label(val id: Long, val names: Translated, val explanation: Translated, val code: String? = null) {
    fun name(locale: Locale): String = names.of(locale) ?: error("Label $id has no name")
}

sealed interface LabelProblem {
    data object Missing : LabelProblem
    data object TooLong : LabelProblem
    data object Taken : LabelProblem
    data object ExplanationTooLong : LabelProblem
    data class InUse(val games: Int) : LabelProblem
}

fun labelNames(english: String, dutch: String): Either<LabelProblem, Translated> = either {
    val names = listOf(english, dutch).map { it.cleanLine().ifEmpty { null } }
    ensure(names.any { it != null }) { LabelProblem.Missing }
    ensure(names.filterNotNull().all { it.length <= 50 }) { LabelProblem.TooLong }
    Translated(names.first(), names.last())
}

fun explanation(english: String, dutch: String): Either<LabelProblem, Translated> = either {
    val texts = listOf(english, dutch).map { it.cleanLine().ifEmpty { null } }
    ensure(texts.filterNotNull().all { it.length <= 300 }) { LabelProblem.ExplanationTooLong }
    Translated(texts.first(), texts.last())
}

@Repository
class Labels(private val db: JdbcClient) {

    fun all(kind: LabelKind): List<Label> =
        db.sql("select * from ${kind.table} order by id").query { row, _ ->
            Label(
                id = row.getLong("id"),
                names = Translated(row.getString("name_en"), row.getString("name_nl")),
                explanation = Translated(row.getString("explanation_en"), row.getString("explanation_nl")),
                code = if (kind == LabelKind.MECHANICS) row.getString("code") else null,
            )
        }.list()

    fun add(kind: LabelKind, names: Translated): Either<LabelProblem, Unit> = refusingDuplicates {
        db.sql("insert into ${kind.table} (name_en, name_nl) values (:english, :dutch)")
            .param("english", names.english).param("dutch", names.dutch).update()
    }

    fun rename(kind: LabelKind, id: Long, names: Translated): Either<LabelProblem, Unit> = refusingDuplicates {
        db.sql("update ${kind.table} set name_en = :english, name_nl = :dutch where id = :id")
            .param("english", names.english).param("dutch", names.dutch).param("id", id).update()
    }

    fun explain(kind: LabelKind, id: Long, explanation: Translated) {
        db.sql("update ${kind.table} set explanation_en = :english, explanation_nl = :dutch where id = :id")
            .param("english", explanation.english).param("dutch", explanation.dutch).param("id", id).update()
    }

    fun delete(kind: LabelKind, id: Long): Either<LabelProblem, Unit> =
        Either.catchOrThrow<DataIntegrityViolationException, Unit> {
            db.sql("delete from ${kind.table} where id = :id").param("id", id).update()
        }.mapLeft { LabelProblem.InUse(db.sql(kind.countGames).param("id", id).query(Int::class.java).single()) }

    private fun refusingDuplicates(change: () -> Unit): Either<LabelProblem, Unit> =
        Either.catchOrThrow<DuplicateKeyException, Unit>(change).mapLeft { LabelProblem.Taken }
}

data class LabelChoice(val id: Long, val name: String)

fun Labels.choices(kind: LabelKind, locale: Locale): List<LabelChoice> =
    all(kind).map { LabelChoice(it.id, it.name(locale)) }.sortedWith(compareBy(Collator.getInstance(locale)) { it.name })

/** For a page where people choose from all labels. */
fun Labels.addChoices(model: Model, locale: Locale) {
    model.addAttribute("mechanics", choices(LabelKind.MECHANICS, locale))
    model.addAttribute("tags", choices(LabelKind.TAGS, locale))
}
