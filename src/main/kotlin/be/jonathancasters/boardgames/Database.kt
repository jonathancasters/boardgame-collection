package be.jonathancasters.boardgames

import org.springframework.jdbc.core.simple.JdbcClient
import java.sql.ResultSet
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

/** The Postgres driver does not accept an Instant. */
fun Instant.toDb(): OffsetDateTime = atOffset(ZoneOffset.UTC)

/** Whoever adds or removes games waits for the previous one, so nothing is added twice or removed halfway. For use in a transaction. */
fun JdbcClient.oneAtATime() {
    sql("select id from people where is_owner for no key update").query(Long::class.java).optional()
}

/** The driver says 0 for what is not there. */
fun ResultSet.intOrNull(column: String): Int? = getInt(column).takeUnless { wasNull() }

fun ResultSet.rangeOrNull(from: String, to: String): IntRange? = intOrNull(from)?.let { first -> intOrNull(to)?.let { first..it } }

fun ResultSet.longOrNull(column: String): Long? = getLong(column).takeUnless { wasNull() }

fun ResultSet.ids(column: String): Set<Long> = (getArray(column).array as Array<*>).map { it as Long }.toSet()

fun ResultSet.texts(column: String): List<String> = (getArray(column).array as Array<*>).map { it as String }

fun ResultSet.numbers(column: String): Set<Int> = (getArray(column).array as Array<*>).map { it as Int }.toSet()

fun ResultSet.numbersOrNull(column: String): List<Int?> = (getArray(column).array as Array<*>).map { it as Int? }
