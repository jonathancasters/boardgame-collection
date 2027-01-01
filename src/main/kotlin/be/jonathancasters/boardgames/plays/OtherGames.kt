package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.isSame
import be.jonathancasters.boardgames.intOrNull
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.time.Clock

/** A game that the owner played, and that never stood on the shelf. Friends never see it. */
data class OtherGame(val id: Long, val name: String, val bggId: Int?)

@Repository
class OtherGames(private val db: JdbcClient, private val clock: Clock) {

    fun all(): List<OtherGame> = db.sql("$SELECT order by g.id").query(mapper).list()

    fun find(id: Long): OtherGame? = db.sql("$SELECT and g.id = :id").param("id", id).query(mapper).optional().orElse(null)

    fun add(name: String, bggId: Int?): OtherGame =
        db.sql("insert into games (name, bgg_id, created_at) values (:name, :bgg, :now) returning id, name, bgg_id")
            .param("name", name).param("bgg", bggId).param("now", clock.instant().toDb()).query(mapper).single()

    /** Without plays, nothing is left to remember. */
    fun forgetUnplayed() {
        val unplayed = "select g.id from games g where not exists (select from collection_items c where c.game_id = g.id) and not exists (select from plays p where p.game_id = g.id)"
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
