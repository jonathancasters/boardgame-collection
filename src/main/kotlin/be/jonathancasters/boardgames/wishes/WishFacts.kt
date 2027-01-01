package be.jonathancasters.boardgames.wishes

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

    @Scheduled(cron = "\${app.covers-refresh}")
    fun learn() {
        if (!bgg.isOn || clock.instant() < restUntil) return
        val numbers = db.sql("select distinct bgg_id from wishes where bgg_id is distinct from facts_for and bgg_id is not null limit :most")
            .param("most", MOST_GAMES_AT_ONCE).query(Int::class.java).list().filterNotNull()
        if (numbers.isEmpty()) return
        bgg.games(numbers).fold(
            { restUntil = clock.instant() + Duration.ofHours(1) },
            { found ->
                val games = found.associateBy { it.id }
                numbers.forEach { number ->
                    val game = games[number]
                    db.sql(
                        """
                        update wishes set facts_for = bgg_id, complexity = :complexity, mechanics = :mechanics,
                            min_players = :least, max_players = :most
                        where bgg_id = :number
                        """,
                    ).param("complexity", game?.complexity).param("mechanics", game?.mechanics.orEmpty().toTypedArray())
                        .param("least", game?.players?.first).param("most", game?.players?.last).param("number", number).update()
                }
            },
        )
    }
}
