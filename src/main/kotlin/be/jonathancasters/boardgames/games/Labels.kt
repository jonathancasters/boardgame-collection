package be.jonathancasters.boardgames.games

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.cleanLine
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.util.Locale

enum class LabelKind(val table: String, val countGames: String) {
    MECHANICS("mechanics", "select count(*) from games where mechanic_id = :id"),
    TAGS("tags", "select count(*) from game_tags where tag_id = :id"),
}

data class Label(val id: Long, val english: String?, val dutch: String?) {
    fun name(locale: Locale): String =
        (if (locale.language == "nl") dutch ?: english else english ?: dutch) ?: error("Label $id has no name")
}

sealed interface LabelProblem {
    data object Missing : LabelProblem
    data object TooLong : LabelProblem
    data object Taken : LabelProblem
    data class InUse(val games: Int) : LabelProblem
}

data class LabelNames(val english: String?, val dutch: String?) {
    companion object {
        fun of(english: String, dutch: String): Either<LabelProblem, LabelNames> = either {
            val names = listOf(english, dutch).map { it.cleanLine().ifEmpty { null } }
            ensure(names.any { it != null }) { LabelProblem.Missing }
            ensure(names.filterNotNull().all { it.length <= 50 }) { LabelProblem.TooLong }
            LabelNames(names.first(), names.last())
        }
    }
}

@Repository
class Labels(private val db: JdbcClient) {

    fun all(kind: LabelKind): List<Label> =
        db.sql("select * from ${kind.table} order by id").query { row, _ ->
            Label(row.getLong("id"), row.getString("name_en"), row.getString("name_nl"))
        }.list()

    fun add(kind: LabelKind, names: LabelNames): Either<LabelProblem, Unit> = refusingDuplicates {
        db.sql("insert into ${kind.table} (name_en, name_nl) values (:english, :dutch)")
            .param("english", names.english).param("dutch", names.dutch).update()
    }

    fun rename(kind: LabelKind, id: Long, names: LabelNames): Either<LabelProblem, Unit> = refusingDuplicates {
        db.sql("update ${kind.table} set name_en = :english, name_nl = :dutch where id = :id")
            .param("english", names.english).param("dutch", names.dutch).param("id", id).update()
    }

    fun delete(kind: LabelKind, id: Long): Either<LabelProblem, Unit> =
        Either.catchOrThrow<DataIntegrityViolationException, Unit> {
            db.sql("delete from ${kind.table} where id = :id").param("id", id).update()
        }.mapLeft { LabelProblem.InUse(db.sql(kind.countGames).param("id", id).query(Int::class.java).single()) }

    private fun refusingDuplicates(change: () -> Unit): Either<LabelProblem, Unit> =
        Either.catchOrThrow<DuplicateKeyException, Unit>(change).mapLeft { LabelProblem.Taken }
}
