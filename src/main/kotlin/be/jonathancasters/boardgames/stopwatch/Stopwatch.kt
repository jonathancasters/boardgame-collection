package be.jonathancasters.boardgames.stopwatch

import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.plays.PlayCalendar
import be.jonathancasters.boardgames.plays.PlayDetails
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** The game on the table, with who plays as far as that is known. */
data class Timing(val gameId: Long, val playerIds: Set<Long>, val expansionIds: Set<Long>, val startedAt: Instant, val endedAt: Instant?) {
    /** Null when somebody forgot to stop it. */
    fun minutes(now: Instant): Int? = Duration.between(startedAt, endedAt ?: now).toMinutes().coerceAtLeast(1).toInt().takeIf { it in PlayDetails.MINUTES }
}

/** There is one stopwatch, because the owner plays one game at a time. */
@Repository
class Stopwatch(private val db: JdbcClient, private val clock: Clock, private val calendar: PlayCalendar) {

    fun now(): Timing? = db.sql("select * from stopwatch").query { row, _ -> timingFrom(row) }.list().firstOrNull()

    /** Does nothing while there is another game on it, or one whose play is not saved yet. */
    fun start(gameId: Long, playerIds: Set<Long>, expansionIds: Set<Long>) {
        db.sql("insert into stopwatch (game_id, player_ids, expansion_ids, started_at) values (:game, :players, :expansions, :now) on conflict do nothing")
            .param("game", gameId).param("players", playerIds.toTypedArray()).param("expansions", expansionIds.toTypedArray())
            .param("now", clock.instant().toDb()).update()
    }

    fun stop() {
        db.sql("update stopwatch set ended_at = :now where ended_at is null").param("now", clock.instant().toDb()).update()
    }

    /** When it was stopped too early. */
    fun goOn() {
        db.sql("update stopwatch set ended_at = null").update()
    }

    /** A play without a time is another one, unless the stopwatch had no time to give. */
    fun clearAfter(gameId: Long, play: PlayDetails) {
        val timing = now()?.takeIf { it.gameId == gameId && it.endedAt != null } ?: return
        if (play.minutes != null || timing.minutes(clock.instant()) == null) clear()
    }

    fun clear() {
        db.sql("delete from stopwatch").update()
    }

    fun view(games: Games): TimedGame? = now()?.let { timing ->
        games.find(timing.gameId)?.let { TimedGame(it, Duration.between(timing.startedAt, timing.endedAt ?: clock.instant()).toSeconds(), timing.endedAt == null) }
    }

    /** What is left to do after the last turn. */
    fun playOf(timing: Timing) = PlayDetails(calendar.dayOf(timing.startedAt), 1, timing.expansionIds, timing.playerIds, minutes = timing.minutes(clock.instant()))

    private fun timingFrom(row: ResultSet): Timing {
        fun ids(column: String) = (row.getArray(column).array as Array<*>).map { it as Long }.toSet()
        return Timing(row.getLong("game_id"), ids("player_ids"), ids("expansion_ids"), row.getTimestamp("started_at").toInstant(), row.getTimestamp("ended_at")?.toInstant())
    }
}
