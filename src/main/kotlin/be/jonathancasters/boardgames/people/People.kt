package be.jonathancasters.boardgames.people

import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

const val MAX_NAME_LENGTH = 50

data class Person(val id: Long, val name: String, val isOwner: Boolean)

class NameTakenException(name: String) : RuntimeException("The name $name is already used")

/** The Postgres driver takes no Instant, so times go in and out as OffsetDateTime. */
fun Instant.toDb(): OffsetDateTime = atOffset(ZoneOffset.UTC)

@Repository
class People(private val db: JdbcClient, private val clock: Clock) {

    fun all(): List<Person> =
        db.sql("select * from people order by is_owner desc, lower(name)").query(personMapper).list()

    fun find(id: Long): Person? =
        db.sql("select * from people where id = :id").param("id", id).query(personMapper).optional().orElse(null)

    fun owner(): Person? =
        db.sql("select * from people where is_owner").query(personMapper).optional().orElse(null)

    fun add(name: String, isOwner: Boolean = false): Person = refusingDuplicates(name) {
        db.sql("insert into people (name, is_owner, created_at) values (:name, :isOwner, :now) returning *")
            .param("name", name)
            .param("isOwner", isOwner)
            .param("now", clock.instant().toDb())
            .query(personMapper).single()
    }

    fun rename(id: Long, name: String) {
        refusingDuplicates(name) {
            db.sql("update people set name = :name where id = :id").param("name", name).param("id", id).update()
        }
    }

    private fun <T> refusingDuplicates(name: String, action: () -> T): T =
        try {
            action()
        } catch (_: DuplicateKeyException) {
            throw NameTakenException(name)
        }
}

val personMapper = RowMapper { row, _ ->
    Person(id = row.getLong("id"), name = row.getString("name"), isOwner = row.getBoolean("is_owner"))
}
