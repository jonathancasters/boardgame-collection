package be.jonathancasters.boardgames.bgg

import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Repository
import java.time.Clock
import java.time.Duration

/** An average of thousands of people hardly moves, so once a month is enough. */
private val goodFor = Duration.ofDays(30)

/** What the people on BoardGameGeek give the games on the shelf. */
@Repository
class BggScores(private val db: JdbcClient, private val clock: Clock, bgg: BoardGameGeek) {
    private val rounds = BggRounds(bgg, clock)

    fun all(): Map<Int, Double> = db.sql("select bgg_id, score from bgg_scores where score is not null").query { row, _ -> row.getInt("bgg_id") to row.getDouble("score") }.list().toMap()

    @Scheduled(cron = "\${app.covers-refresh}")
    fun refresh() = rounds.next(
        missing = { most ->
            db.sql(
                """
                select distinct g.bgg_id from games g join collection_items i on i.game_id = g.id left join bgg_scores s on s.bgg_id = g.bgg_id
                where g.bgg_id is not null and g.base_game_id is null and i.status <> 'SOLD' and (s.asked_at is null or s.asked_at < :tooOld)
                order by g.bgg_id limit :most
                """,
            ).param("tooOld", (clock.instant() - goodFor).toDb()).param("most", most).query { row, _ -> row.getInt(1) }.list()
        },
        learn = { games -> games.forEach { (id, game) -> keep(id, game) } },
    )

    /** Without an answer, the score of last month is still good. */
    private fun keep(bggId: Int, game: BggGame?) {
        db.sql("insert into bgg_scores (bgg_id, score, asked_at) values (:id, :score, :now) on conflict (bgg_id) do update set score = coalesce(excluded.score, bgg_scores.score), asked_at = excluded.asked_at")
            .param("id", bggId).param("score", game?.score).param("now", clock.instant().toDb()).update()
    }
}
