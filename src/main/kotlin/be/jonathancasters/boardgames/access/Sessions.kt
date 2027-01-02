package be.jonathancasters.boardgames.access

import be.jonathancasters.boardgames.HomeCalendar
import be.jonathancasters.boardgames.people.Person
import be.jonathancasters.boardgames.people.personMapper
import be.jonathancasters.boardgames.toDb
import be.jonathancasters.boardgames.visits.VisitCounter
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Service

data class NewSession(val token: String, val person: Person, val duration: Duration)

val Person.sessionDuration: Duration get() = Duration.ofDays(if (isOwner) 90 else 365)

@Service
class Sessions(private val db: JdbcClient, private val clock: Clock, private val visits: VisitCounter, private val calendar: HomeCalendar) {

    fun start(person: Person): NewSession {
        val now = clock.instant()
        val session = NewSession(newToken(), person, person.sessionDuration)
        db.sql("delete from sessions where expires_at <= :now").param("now", now.toDb()).update()
        db.sql("insert into sessions (token_hash, person_id, last_seen_at, expires_at) values (:hash, :person, :now, :expires)")
            .param("hash", sha256(session.token))
            .param("person", person.id)
            .param("now", now.toDb())
            .param("expires", (now + session.duration).toDb())
            .update()
        visits.count(person)
        return session
    }

    fun personFor(token: String): Person? =
        db.sql("select p.* from people p join sessions s on s.person_id = p.id where s.token_hash = :hash and s.expires_at > :now")
            .param("hash", sha256(token)).param("now", clock.instant().toDb())
            .query(personMapper).optional().orElse(null)

    /** Does nothing within five minutes of the last visit, to save writes. A new day counts anyway. */
    fun renew(token: String, person: Person): Boolean {
        val now = clock.instant()
        val isRenewed = db.sql("update sessions set last_seen_at = :now, expires_at = :expires where token_hash = :hash and (last_seen_at <= :recently or last_seen_at < :today)")
            .param("now", now.toDb())
            .param("expires", (now + person.sessionDuration).toDb())
            .param("hash", sha256(token))
            .param("today", calendar.startOfToday().toDb())
            .param("recently", (now - Duration.ofMinutes(5)).toDb())
            .update() > 0
        if (isRenewed) visits.count(person)
        return isRenewed
    }

    fun lastVisits(): Map<Long, Instant> = db.sql("select person_id, max(last_seen_at) as last_seen_at from sessions group by person_id")
        .query { row, _ -> row.getLong("person_id") to row.getObject("last_seen_at", OffsetDateTime::class.java).toInstant() }.list().toMap()

    fun end(token: String) {
        db.sql("delete from sessions where token_hash = :hash").param("hash", sha256(token)).update()
    }

    fun endAllOf(person: Person) {
        db.sql("delete from sessions where person_id = :person").param("person", person.id).update()
    }
}
