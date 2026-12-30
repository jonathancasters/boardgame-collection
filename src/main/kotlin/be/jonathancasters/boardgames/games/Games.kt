package be.jonathancasters.boardgames.games

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.toDb
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.sql.ResultSet
import java.time.Clock

@Repository
class Games(private val db: JdbcClient, private val clock: Clock) {

    fun all(): List<Game> = db.sql(SELECT_GAMES).query { row, _ -> gameFrom(row) }.list()

    fun find(id: Long): Game? =
        db.sql("$SELECT_GAMES where g.id = :id").param("id", id).query { row, _ -> gameFrom(row) }.optional().orElse(null)

    fun findByBggId(bggId: Int?): Game? =
        db.sql("$SELECT_GAMES where g.bgg_id = :id").param("id", bggId).query { row, _ -> gameFrom(row) }.optional().orElse(null)

    fun findByCode(code: String): Game? =
        db.sql("$SELECT_GAMES where g.code = :code").param("code", code).query { row, _ -> gameFrom(row) }.optional().orElse(null)

    fun expansionsOf(gameId: Long): List<Game> =
        db.sql("$SELECT_GAMES where g.base_game_id = :id order by lower(g.name)").param("id", gameId)
            .query { row, _ -> gameFrom(row) }.list()

    /** A game that was played elsewhere before stays the same game when it comes to the shelf, with its plays. */
    @Transactional
    fun add(details: GameDetails, baseGameId: Long? = null, playedElsewhere: Long? = null): Either<GameProblem, Long> = either {
        ensure(findByBggId(details.bggId) == null) { GameProblem.BGG_TAKEN }
        val known = if (baseGameId == null) findElsewhere(details, playedElsewhere) else null
        freeNumber(details.bggId, known)
        val id = known?.also { save(it, details) } ?: insert(details, baseGameId)
        db.sql("insert into collection_items (game_id, status, added_at) values (:id, 'OWNED', :now)")
            .param("id", id).param("now", clock.instant().toDb()).update()
        saveTags(id, details.tagIds)
        id
    }

    @Transactional
    fun change(id: Long, details: GameDetails): Either<GameProblem, Long> = either {
        ensure(findByBggId(details.bggId).let { it == null || it.id == id }) { GameProblem.BGG_TAKEN }
        freeNumber(details.bggId, id)
        save(id, details)
        saveTags(id, details.tagIds)
        id
    }

    private fun insert(details: GameDetails, baseGameId: Long?): Long =
        db.sql(
            """
            insert into games (base_game_id, name, mechanic_id, min_players, max_players, playtime_minutes, complexity, bgg_id, created_at)
            values (:base, :name, :mechanic, :min, :max, :playtime, :complexity, :bgg, :now) returning id
            """,
        ).param("base", baseGameId).details(details).param("now", clock.instant().toDb()).query(Long::class.java).single()

    private fun save(id: Long, details: GameDetails) {
        db.sql(
            """
            update games set name = :name, mechanic_id = :mechanic, min_players = :min, max_players = :max,
                playtime_minutes = :playtime, complexity = :complexity, bgg_id = :bgg
            where id = :id
            """,
        ).details(details).param("id", id).update()
    }

    private fun findElsewhere(details: GameDetails, chosen: Long?): Long? =
        db.sql(
            """
            select g.id from games g
            where not exists (select from collection_items c where c.game_id = g.id)
                and (g.id = cast(:chosen as bigint) or g.bgg_id = cast(:bgg as int) or lower(g.name) = lower(:name))
            order by g.id = cast(:chosen as bigint) desc nulls last, g.bgg_id = cast(:bgg as int) desc nulls last limit 1
            """,
        ).param("chosen", chosen).param("bgg", details.bggId).param("name", details.name).query(Long::class.java).optional().orElse(null)

    /** A number belongs to the game on the shelf, also when a game of someone else had it first. */
    private fun freeNumber(bggId: Int?, except: Long?) {
        db.sql(
            """
            update games g set bgg_id = null where bgg_id = cast(:bgg as int) and id is distinct from cast(:except as bigint)
                and not exists (select from collection_items c where c.game_id = g.id)
            """,
        ).param("bgg", bggId).param("except", except).update()
    }

    @Transactional
    fun setStatus(id: Long, status: Status, withExpansions: Boolean) {
        db.sql(
            """
            update collection_items set status = :status
            where game_id = :id or (:withExpansions and game_id in (select id from games where base_game_id = :id))
            """,
        ).param("status", status.name).param("id", id).param("withExpansions", withExpansions).update()
    }

    /** Everything that refers to a game blocks this, except its own tags and status. */
    fun delete(id: Long): Either<GameProblem, Unit> =
        Either.catchOrThrow<DataIntegrityViolationException, Unit> {
            db.sql("delete from games where id = :id").param("id", id).update()
        }.mapLeft { GameProblem.IN_USE }

    private fun saveTags(id: Long, tagIds: Set<Long>) {
        db.sql("delete from game_tags where game_id = :id").param("id", id).update()
        tagIds.forEach { tag ->
            db.sql("insert into game_tags (game_id, tag_id) values (:id, :tag)").param("id", id).param("tag", tag).update()
        }
    }

    private fun JdbcClient.StatementSpec.details(details: GameDetails) = this
        .param("name", details.name)
        .param("mechanic", details.mechanicId)
        .param("min", details.players?.first)
        .param("max", details.players?.last)
        .param("playtime", details.playtimeMinutes)
        .param("complexity", details.complexity)
        .param("bgg", details.bggId)

    private fun gameFrom(row: ResultSet): Game {
        fun long(column: String) = row.getLong(column).takeUnless { row.wasNull() }
        fun int(column: String) = row.getInt(column).takeUnless { row.wasNull() }
        val fewest = int("min_players")
        val most = int("max_players")
        return Game(
            id = row.getLong("id"),
            code = row.getString("code"),
            baseGameId = long("base_game_id"),
            status = Status.valueOf(row.getString("status")),
            details = GameDetails(
                name = row.getString("name"),
                mechanicId = long("mechanic_id"),
                players = if (fewest != null && most != null) fewest..most else null,
                playtimeMinutes = int("playtime_minutes"),
                complexity = row.getBigDecimal("complexity"),
                bggId = int("bgg_id"),
                tagIds = (row.getArray("tag_ids").array as Array<*>).map { it as Long }.toSet(),
            ),
        )
    }

    private companion object {
        const val SELECT_GAMES = """
            select g.*, c.status, array(select tag_id from game_tags t where t.game_id = g.id) as tag_ids
            from games g join collection_items c on c.game_id = g.id
        """
    }
}
