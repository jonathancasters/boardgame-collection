package be.jonathancasters.boardgames.games

import be.jonathancasters.boardgames.intOrNull
import be.jonathancasters.boardgames.oneAtATime
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

/** A game of someone else, that the owner played or that a guest brings to a game night. Friends only see it on the list of that night. */
data class OtherGame(val id: Long, val name: String, val bggId: Int?) {
    fun asGame() = Game(id, code = "", baseGameId = null, Status.OWNED, GameDetails(name, bggId = bggId))
}

@Repository
class OtherGames(private val db: JdbcClient, private val clock: Clock) {

    fun all(): List<OtherGame> = db.sql("$SELECT order by g.id").query(mapper).list()

    fun find(id: Long): OtherGame? = db.sql("$SELECT and g.id = :id").param("id", id).query(mapper).optional().orElse(null)

    fun add(name: String, bggId: Int?): OtherGame =
        db.sql("insert into games (name, bgg_id, created_at) values (:name, :bgg, :now) returning id, name, bgg_id")
            .param("name", name).param("bgg", bggId).param("now", clock.instant().toDb()).query(mapper).single()

    /** Without plays or a game night, nothing is left to remember. */
    @Transactional
    fun forgetUnplayed() {
        db.oneAtATime()
        val unplayed = "select g.id from games g where ${listOf("collection_items", "plays", "night_games").joinToString(" and ") { "not exists (select from $it where game_id = g.id)" }}"
        db.sql("delete from ratings where game_id in ($unplayed)").update()
        db.sql("delete from games where id in ($unplayed)").update()
    }

    private companion object {
        const val SELECT = "select g.id, g.name, g.bgg_id from games g where not exists (select from collection_items c where c.game_id = g.id)"
        val mapper = RowMapper { row, _ -> OtherGame(row.getLong("id"), row.getString("name"), row.intOrNull("bgg_id")) }
    }
}

fun OtherGame.isCalled(name: String, bggId: Int?) = isSame(this.name, this.bggId, name, bggId)

fun Game.isCalled(name: String, bggId: Int?) = isSame(this.name, details.bggId, name, bggId)
