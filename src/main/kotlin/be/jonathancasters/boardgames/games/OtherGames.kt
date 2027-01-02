package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.bgg.BggGame
import be.jonathancasters.boardgames.intOrNull
import be.jonathancasters.boardgames.oneAtATime
import be.jonathancasters.boardgames.rangeOrNull
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Clock

/** A game of someone else, that the owner played or that a guest brings to a game night. Friends only see it on the list of that night. */
data class OtherGame(
    val id: Long,
    val name: String,
    val bggId: Int?,
    /** These come from BoardGameGeek, when somebody brings the game. */
    val players: IntRange? = null,
    val playtime: IntRange? = null,
    val complexity: BigDecimal? = null,
) {
    fun asGame() = Game(id, code = "", baseGameId = null, Status.OWNED, GameDetails(name, players = players, playtime = playtime, complexity = complexity, bggId = bggId))
}

@Repository
class OtherGames(private val db: JdbcClient, private val clock: Clock) {

    fun all(): List<OtherGame> = db.sql("$SELECT order by g.id").query(mapper).list()

    fun find(id: Long): OtherGame? = db.sql("$SELECT and g.id = :id").param("id", id).query(mapper).optional().orElse(null)

    fun add(name: String, bggId: Int?): OtherGame =
        db.sql("insert into games (name, bgg_id, created_at) values (:name, :bgg, :now) returning *")
            .param("name", name).param("bgg", bggId).param("now", clock.instant().toDb()).query(mapper).single()

    /** Fills in only what was empty. Another game can have this number already. */
    fun complete(game: OtherGame, found: BggGame) {
        db.sql("update games set bgg_id = :bgg where id = :id and bgg_id is null and not exists (select from games where bgg_id = :bgg)").param("id", game.id).param("bgg", found.id).update()
        db.sql(
            """
            update games set min_players = :fewest, max_players = :most, min_playtime = :shortest, max_playtime = :longest, complexity = :complexity
            where id = :id and min_players is null and min_playtime is null and complexity is null
            """,
        ).param("id", game.id).param("fewest", found.players?.first).param("most", found.players?.last)
            .param("shortest", found.playtime?.first).param("longest", found.playtime?.last).param("complexity", found.complexity).update()
    }

    /** Without plays or a game night, nothing is left to remember. */
    @Transactional
    fun forgetUnplayed() {
        db.oneAtATime()
        val unplayed = "select g.id from games g where ${listOf("collection_items", "plays", "night_games").joinToString(" and ") { "not exists (select from $it where game_id = g.id)" }}"
        db.sql("delete from ratings where game_id in ($unplayed)").update()
        db.sql("delete from games where id in ($unplayed)").update()
    }

    private companion object {
        const val SELECT = "select g.* from games g where not exists (select from collection_items c where c.game_id = g.id)"
        val mapper = RowMapper { row, _ ->
            OtherGame(
                id = row.getLong("id"),
                name = row.getString("name"),
                bggId = row.intOrNull("bgg_id"),
                players = row.rangeOrNull("min_players", "max_players"),
                playtime = row.rangeOrNull("min_playtime", "max_playtime"),
                complexity = row.getBigDecimal("complexity"),
            )
        }
    }
}

fun OtherGame.isCalled(name: String, bggId: Int?) = isSame(this.name, this.bggId, name, bggId)

fun Game.isCalled(name: String, bggId: Int?) = isSame(this.name, details.bggId, name, bggId)
