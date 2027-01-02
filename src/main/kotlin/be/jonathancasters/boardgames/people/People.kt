package be.jonathancasters.boardgames.people

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.ensureNotNull
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.language.Language
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.interceptor.TransactionAspectSupport
import java.time.Clock

sealed interface Person {
    val id: Long
    val name: String
    val language: Language?

    val isOwner: Boolean get() = this is Owner
    val firstName: String get() = name.substringBefore(' ')

    /** Shown next to the name. The owner has a portrait instead. */
    val initials: Initials?
}

data class Owner(override val id: Long, override val name: String, override val language: Language?) : Person {
    override val initials = null
}

/** Someone who plays along. They can only sign in when they have an invite. */
data class Friend(override val id: Long, override val name: String, override val language: Language?) : Person {
    override val initials = Initials.of(name, id)
}

/** First names, and the whole name where two people share one. By id. */
fun clearNames(people: List<Person>): Map<Long, String> {
    val sharing = people.groupingBy { it.firstName.lowercase() }.eachCount()
    return people.associate { it.id to if (sharing.getValue(it.firstName.lowercase()) == 1) it.firstName else it.name }
}

/** The number decides the colour. */
data class Initials(val text: String, val number: Long) {
    companion object {
        private val letterOrDigit = Regex("[\\p{L}\\p{N}]")

        /** "Jan De Smet" is JD. */
        fun of(name: String, number: Long) =
            Initials(name.split(' ', limit = 2).mapNotNull { letterOrDigit.find(it)?.value?.uppercase() }.joinToString(""), number)
    }
}

enum class NameProblem { MISSING, TOO_LONG, TAKEN }

@JvmInline
value class PersonName private constructor(val text: String) {
    companion object {
        const val MAX_LENGTH = 50

        fun of(typed: String): Either<NameProblem, PersonName> = either {
            val name = typed.cleanLine()
            ensure(name.isNotEmpty()) { NameProblem.MISSING }
            ensure(name.length <= MAX_LENGTH) { NameProblem.TOO_LONG }
            PersonName(name)
        }
    }
}

@Repository
class People(private val db: JdbcClient, private val clock: Clock) {

    fun all(): List<Person> =
        db.sql("select * from people order by is_owner desc, lower(name)").query(personMapper).list()

    fun find(id: Long): Person? =
        db.sql("select * from people where id = :id").param("id", id).query(personMapper).optional().orElse(null)

    fun owner(): Owner =
        db.sql("select * from people where is_owner").query(personMapper).single() as Owner

    fun addOwnerIfMissing(name: PersonName) {
        db.sql("insert into people (name, is_owner, created_at) values (:name, true, :now) on conflict (is_owner) where is_owner do nothing")
            .param("name", name.text).param("now", clock.instant().toDb()).update()
    }

    fun add(name: PersonName): Either<NameProblem, Friend> = either {
        val added = db.sql(
            """
            insert into people (name, created_at) values (:name, :now)
            on conflict (lower(name)) do nothing returning *
            """,
        ).param("name", name.text).param("now", clock.instant().toDb())
            .query(personMapper).optional().orElse(null)
        ensureNotNull(added as Friend?) { NameProblem.TAKEN }
    }

    fun rename(person: Person, name: PersonName): Either<NameProblem, Unit> = either {
        val renamed = db.sql(
            """
            update people set name = :name
            where id = :id and not exists (select from people where lower(name) = lower(:name) and id <> :id)
            """,
        ).param("name", name.text).param("id", person.id).update()
        ensure(renamed == 1) { NameProblem.TAKEN }
    }

    /** With everything they said. False when they still have a game at home, because that would be forgotten too. */
    @Transactional
    fun forget(friend: Friend): Boolean {
        // First the invite, like somebody who signs in does. In another order, the two could wait for each other.
        db.sql("select person_id from invites where person_id = :id for update").param("id", friend.id).query(Long::class.java).list()
        db.sql(
            """
            update plays p set was_without_owner = true
            where exists (select from play_players pp where pp.play_id = p.id and pp.person_id = :id)
              and not exists (select from play_players pp where pp.play_id = p.id and pp.person_id <> :id)
            """,
        ).param("id", friend.id).update()
        // Somebody who is not in the app was there, and won it if they did
        db.sql(
            """
            update plays p set others = others + 1, others_won = others_won + case when outcome = 'COMPETED' and pp.finish = 1 then 1 else 0 end
            from play_players pp where pp.play_id = p.id and pp.person_id = :id
            """,
        ).param("id", friend.id).update()
        // With one player less, the time would count for the wrong number of players
        db.sql("update plays set minutes = null where id in (select play_id from play_players where person_id = :id)").param("id", friend.id).update()
        val isGone = db.sql("delete from people where id = :id and not exists (select from loans where person_id = :id)").param("id", friend.id).update() == 1
        if (!isGone) TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()
        return isGone
    }

    fun rememberLanguage(person: Person, language: Language) {
        db.sql("update people set language = :language where id = :id")
            .param("language", language.code).param("id", person.id).update()
    }
}

val personMapper = RowMapper { row, _ ->
    val id = row.getLong("id")
    val name = row.getString("name")
    val language = Language.of(row.getString("language"))
    if (row.getBoolean("is_owner")) Owner(id, name, language) else Friend(id, name, language)
}
