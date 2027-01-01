package be.jonathancasters.boardgames.wishes

import be.jonathancasters.boardgames.bgg.BggGame
import be.jonathancasters.boardgames.bgg.BggProblem
import be.jonathancasters.boardgames.bgg.BoardGameGeek
import be.jonathancasters.boardgames.bgg.MOST_GAMES_AT_ONCE
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Learns once what BoardGameGeek knows about each wish with a number, so nobody has to wait for it. */
@Component
class WishFacts(private val db: JdbcClient, private val bgg: BoardGameGeek, private val clock: Clock) {
    private var restUntil = Instant.MIN
    private var atOnce = MOST_GAMES_AT_ONCE

    @Scheduled(cron = "\${app.covers-refresh}")
    fun learn() {
        if (!bgg.isOn || clock.instant() < restUntil) return
        val missing = db.sql("select distinct bgg_id from wishes where bgg_id is not null and bgg_id is distinct from facts_for order by bgg_id limit :most")
            .param("most", atOnce).query { row, _ -> row.getInt(1) }.list()
        if (missing.isEmpty()) {
            atOnce = MOST_GAMES_AT_ONCE
            return
        }
        bgg.games(missing).fold(
            { problem ->
                when {
                    problem != BggProblem.UNREADABLE -> restUntil = clock.instant() + Duration.ofHours(1)
                    missing.size == 1 -> keep(missing.single(), null)
                    // One strange game spoils the answer for all, so the next ones are asked one by one
                    else -> atOnce = 1
                }
            },
            { games -> missing.forEach { id -> keep(id, games.find { it.id == id }) } },
        )
    }

    private fun keep(bggId: Int, game: BggGame?) {
        db.sql("update wishes set facts_for = bgg_id, complexity = :complexity, mechanics = :mechanics, min_players = :least, max_players = :most where bgg_id = :id")
            .param("complexity", game?.complexity).param("mechanics", game?.mechanics.orEmpty().toTypedArray())
            .param("least", game?.players?.first).param("most", game?.players?.last).param("id", bggId).update()
    }
}
