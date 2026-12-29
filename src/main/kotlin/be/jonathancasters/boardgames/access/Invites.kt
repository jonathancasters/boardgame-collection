package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.people.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime

data class Invite(val personId: Long, val token: String, val lastUsedAt: Instant?)

@Service
class Invites(private val db: JdbcClient, private val sessions: Sessions, private val clock: Clock) {

    fun of(personId: Long): Invite? = all()[personId]

    fun all(): Map<Long, Invite> =
        db.sql("select * from invites").query { row, _ ->
            Invite(
                personId = row.getLong("person_id"),
                token = row.getString("token"),
                lastUsedAt = row.getObject("last_used_at", OffsetDateTime::class.java)?.toInstant(),
            )
        }.list().associateBy { it.personId }

    fun personFor(token: String): Person? =
        db.sql("select p.* from people p join invites i on i.person_id = p.id where i.token = :token")
            .param("token", token).query(personMapper).optional().orElse(null)

    /** Creates a link, or replaces the current one. The old link and every device that used it stop working. */
    @Transactional
    fun renewFor(person: Person) {
        require(!person.isOwner) { "The owner signs in with a password" }
        remove(person)
        db.sql("insert into invites (person_id, token, created_at) values (:person, :token, :now)")
            .param("person", person.id)
            .param("token", newToken())
            .param("now", clock.instant().toDb())
            .update()
    }

    @Transactional
    fun remove(person: Person) {
        require(!person.isOwner) { "The owner cannot be removed" }
        db.sql("delete from invites where person_id = :person").param("person", person.id).update()
        sessions.endAllOf(person)
    }

    /**
     * Signs in with a link and returns the new session, or null when the link does not work.
     * The update locks the invite, so replacing it at the same moment cannot leave a session behind.
     */
    @Transactional
    fun signIn(token: String): NewSession? {
        val used = db.sql("update invites set last_used_at = :now where token = :token")
            .param("now", clock.instant().toDb()).param("token", token).update()
        return if (used == 0) null else personFor(token)?.let(sessions::start)
    }
}
