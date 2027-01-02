package be.jonathancasters.boardgames.bgg

import be.jonathancasters.boardgames.numbers
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Repository
import java.sql.Types
import java.time.Clock
import java.time.Duration

/** What thousands of people think hardly moves, so once a month is enough. */
private val goodFor = Duration.ofDays(30)

/** What BoardGameGeek and its people say about our games. Once is enough for a sold game, because its scores still tell who likes what. */
@Repository
class BggOpinions(private val db: JdbcClient, private val clock: Clock, bgg: BoardGameGeek) {
    private val rounds = BggRounds(bgg, clock)

    fun scores(): Map<Int, Double> = db.sql("select bgg_id, score from bgg_opinions where score is not null").query { row, _ -> row.getInt("bgg_id") to row.getDouble("score") }.list().toMap()

    fun playersPolls(): Map<Int, PlayersPoll> = db.sql("select bgg_id, best_with, worst_with from bgg_opinions")
        .query { row, _ -> row.getInt("bgg_id") to PlayersPoll(row.numbers("best_with"), row.numbers("worst_with")) }.list().toMap()

    fun term(kind: TermKind, name: String): BggTerm? = db.sql("select bgg_id from bgg_terms where kind = :kind and name = :name").param("kind", kind.name).param("name", name)
        .query { row, _ -> BggTerm(kind, row.getInt(1), name) }.list().firstOrNull()

    @Scheduled(cron = "\${app.covers-refresh}")
    fun refresh() = rounds.next(
        missing = { most ->
            db.sql(
                """
                select distinct g.bgg_id from games g join collection_items i on i.game_id = g.id left join bgg_opinions s on s.bgg_id = g.bgg_id
                where g.bgg_id is not null and g.base_game_id is null 
                    and (s.asked_at is null or s.asked_at < '2001-01-01' or (i.status <> 'SOLD' and s.asked_at < :tooOld))
                order by g.bgg_id limit :most
                """,
            ).param("tooOld", (clock.instant() - goodFor).toDb()).param("most", most).query { row, _ -> row.getInt(1) }.list()
        },
        learn = { games -> games.forEach { (id, game) -> keep(id, game) } },
    )

    /** Without an answer, what it said last month is still good. */
    private fun keep(bggId: Int, game: BggGame?) {
        db.sql("insert into bgg_opinions (bgg_id, asked_at) values (:id, :now) on conflict (bgg_id) do update set asked_at = excluded.asked_at")
            .param("id", bggId).param("now", clock.instant().toDb()).update()
        if (game != null) db.sql("update bgg_opinions set score = coalesce(:score, score), best_with = :best, worst_with = :worst, categories = :categories, mechanisms = :mechanisms where bgg_id = :id")
            .param("id", bggId).param("score", game.score, Types.NUMERIC).param("best", game.poll.best.toTypedArray()).param("worst", game.poll.worst.toTypedArray())
            .param("categories", game.kinds.categories.toTypedArray()).param("mechanisms", game.kinds.mechanisms.toTypedArray()).update()
        game?.terms?.forEach { term ->
            db.sql("insert into bgg_terms (kind, name, bgg_id) values (:kind, :name, :id) on conflict (kind, name) do update set bgg_id = excluded.bgg_id")
                .param("kind", term.kind.name).param("name", term.name).param("id", term.id).update()
        }
    }
}
