package be.jonathancasters.boardgames

import org.springframework.jdbc.core.simple.JdbcClient
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

/** The Postgres driver does not accept an Instant. */
fun Instant.toDb(): OffsetDateTime = atOffset(ZoneOffset.UTC)

/** Whoever adds or removes games waits for the previous one, so nothing is added twice or removed halfway. For use in a transaction. */
fun JdbcClient.oneAtATime() {
    sql("select id from people where is_owner for no key update").query(Long::class.java).optional()
}
