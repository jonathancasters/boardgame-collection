package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.people.Friend
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.toDb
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

    fun friendWith(token: String): Friend? =
        db.sql("select p.* from people p join invites i on i.person_id = p.id where i.token = :token")
            .param("token", token).query(personMapper).optional().orElse(null) as Friend?

    @Transactional
    fun replaceFor(friend: Friend) {
        db.sql(
            """
            insert into invites (person_id, token, created_at) values (:friend, :token, :now)
            on conflict (person_id) do update
                set token = excluded.token, created_at = excluded.created_at, last_used_at = null
            """,
        ).param("friend", friend.id).param("token", newToken()).param("now", clock.instant().toDb()).update()
        sessions.endAllOf(friend)
    }

    @Transactional
    fun removeAccess(friend: Friend) {
        db.sql("delete from invites where person_id = :friend").param("friend", friend.id).update()
        // Or nobody else would ever get that idea, and the owner cannot know why
        db.sql("delete from gifts where person_id = :friend").param("friend", friend.id).update()
        sessions.endAllOf(friend)
    }

    /** The update locks the invite, so replacing it at the same moment cannot leave a session behind. */
    @Transactional
    fun signIn(token: String): NewSession? {
        db.sql("update invites set last_used_at = :now where token = :token")
            .param("now", clock.instant().toDb()).param("token", token).update()
        return friendWith(token)?.let(sessions::start)
    }
}
