package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.people.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.Duration

data class NewSession(val token: String, val duration: Duration)

val Person.sessionDuration: Duration get() = Duration.ofDays(if (isOwner) 90 else 365)

/** Remembers which devices are signed in. Only a hash of the cookie is stored. */
@Service
class Sessions(private val db: JdbcClient, private val clock: Clock) {

    fun start(person: Person): NewSession {
        val now = clock.instant()
        val session = NewSession(newToken(), person.sessionDuration)
        db.sql("delete from sessions where expires_at <= :now").param("now", now.toDb()).update()
        db.sql("insert into sessions (token_hash, person_id, last_seen_at, expires_at) values (:hash, :person, :now, :expires)")
            .param("hash", sha256(session.token))
            .param("person", person.id)
            .param("now", now.toDb())
            .param("expires", (now + session.duration).toDb())
            .update()
        return session
    }

    fun personFor(token: String): Person? =
        db.sql("select p.* from people p join sessions s on s.person_id = p.id where s.token_hash = :hash and s.expires_at > :now")
            .param("hash", sha256(token)).param("now", clock.instant().toDb())
            .query(personMapper).optional().orElse(null)

    /** Moves the end date after a visit. Returns false when this was already done in the past hour. */
    fun renew(token: String, person: Person): Boolean {
        val now = clock.instant()
        return db.sql("update sessions set last_seen_at = :now, expires_at = :expires where token_hash = :hash and last_seen_at <= :hourAgo")
            .param("now", now.toDb())
            .param("expires", (now + person.sessionDuration).toDb())
            .param("hash", sha256(token))
            .param("hourAgo", (now - Duration.ofHours(1)).toDb())
            .update() > 0
    }

    fun end(token: String) {
        db.sql("delete from sessions where token_hash = :hash").param("hash", sha256(token)).update()
    }

    fun endAllOf(person: Person) {
        db.sql("delete from sessions where person_id = :person").param("person", person.id).update()
    }
}
