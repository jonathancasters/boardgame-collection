package be.jonathancasters.boardgames.wishes

import be.jonathancasters.boardgames.bgg.BggGame
import be.jonathancasters.boardgames.bgg.BggRounds
import be.jonathancasters.boardgames.bgg.BoardGameGeek
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Clock

/** Learns once what BoardGameGeek knows about each wish with a number, so nobody has to wait for it. */
@Component
class WishFacts(private val db: JdbcClient, bgg: BoardGameGeek, clock: Clock) {
    private val rounds = BggRounds(bgg, clock)

    @Scheduled(cron = "\${app.covers-refresh}")
    fun learn() = rounds.next(
        missing = { most ->
            db.sql("select distinct bgg_id from wishes where bgg_id is not null and bgg_id is distinct from facts_for order by bgg_id limit :most")
                .param("most", most).query { row, _ -> row.getInt(1) }.list()
        },
        learn = { games -> games.forEach { (id, game) -> keep(id, game) } },
    )

    private fun keep(bggId: Int, game: BggGame?) {
        db.sql("update wishes set facts_for = bgg_id, complexity = :complexity, categories = :categories, mechanisms = :mechanisms, min_players = :least, max_players = :most where bgg_id = :id")
            .param("complexity", game?.complexity).param("categories", game?.kinds?.categories.orEmpty().toTypedArray()).param("mechanisms", game?.kinds?.mechanisms.orEmpty().toTypedArray())
            .param("least", game?.players?.first).param("most", game?.players?.last).param("id", bggId).update()
    }
}
