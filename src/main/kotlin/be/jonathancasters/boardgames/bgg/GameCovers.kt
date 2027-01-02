package be.jonathancasters.boardgames.bgg

import arrow.core.Either
import arrow.core.getOrElse
import be.jonathancasters.boardgames.Pictures
import be.jonathancasters.boardgames.toDb
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Repository
import java.time.Clock
import java.time.Duration

/** Twice the widest box on a phone, for sharp screens. */
private const val LONGEST_SIDE = 480
/** Covers come by themselves, so they get less memory than a photo. */
private const val MOST_PIXELS = 30_000_000L

@Repository
class GameCovers(private val db: JdbcClient, private val bgg: BoardGameGeek, private val clock: Clock) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val rounds = BggRounds(bgg, clock)

    /** The numbers of the games that have a cover. */
    fun known(): Set<Int> = db.sql("select bgg_id from covers where picture is not null").query { row, _ -> row.getInt(1) }.set()

    fun hasAny(): Boolean = db.sql("select exists (select from covers where picture is not null)").query(Boolean::class.java).single()

    fun find(bggId: Int): ByteArray? =
        db.sql("select picture from covers where bgg_id = :id").param("id", bggId).query { row, _ -> row.getBytes("picture") }.list().firstOrNull()

    /** Asks BoardGameGeek for nothing when every game has its cover. A game without one gets another chance the next day. */
    @Scheduled(cron = "\${app.covers-refresh}")
    fun fetchMissing() = rounds.next(::missing) { games -> games.entries.takeWhile { (id, game) -> fetch(id, game?.cover) } }

    private fun missing(most: Int): List<Int> {
        db.sql("delete from covers where bgg_id not in (select bgg_id from games where bgg_id is not null union select linked_to from night_games where linked_to is not null)").update()
        return db.sql(
            """
            select wanted.bgg_id from (
                select g.bgg_id, min(g.id) as first from games g join collection_items i on i.game_id = g.id where g.bgg_id is not null and i.status <> 'SOLD' group by g.bgg_id
                union select linked_to, 0 from night_games where linked_to is not null
            ) as wanted left join covers c on c.bgg_id = wanted.bgg_id
            where c.picture is null and (c.asked_at is null or c.asked_at < :again)
            group by wanted.bgg_id order by min(wanted.first) limit :most
            """,
        ).param("again", (clock.instant() - Duration.ofDays(1)).toDb()).param("most", most).query { row, _ -> row.getInt(1) }.list()
    }

    /** False when the pictures are away, so the others have to wait. A strange picture does not keep them from coming. */
    private fun fetch(bggId: Int, address: String?): Boolean {
        // Before drawing, so that a picture that stops the app is not tried again at once
        keep(bggId, null)
        if (address == null) return true
        return Either.catch { bgg.picture(address).map { file -> file?.let { Pictures.drawAgain(it, LONGEST_SIDE, MOST_PIXELS) } } }
            .onLeft { log.info("Cannot use the cover at {}: {}", address, it.toString()) }
            .getOrElse { return true }
            .onLeft { rounds.rest() }
            .onRight { picture -> picture?.let { keep(bggId, it) } }
            .isRight()
    }

    private fun keep(bggId: Int, picture: ByteArray?) {
        db.sql("insert into covers (bgg_id, picture, asked_at) values (:id, :picture, :now) on conflict (bgg_id) do update set picture = excluded.picture, asked_at = excluded.asked_at")
            .param("id", bggId).param("picture", picture, java.sql.Types.BINARY).param("now", clock.instant().toDb()).update()
    }
}
