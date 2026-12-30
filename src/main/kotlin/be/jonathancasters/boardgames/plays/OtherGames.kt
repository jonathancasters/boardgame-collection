package be.jonathancasters.boardgames.plays

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.isSame
import be.jonathancasters.boardgames.toDb
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Component
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

/** A game that the owner played, and that never stood on the shelf. Friends never see it. */
data class OtherGame(val id: Long, val name: String, val bggId: Int?)

@Repository
class OtherGames(private val db: JdbcClient, private val clock: Clock) {

    fun all(): List<OtherGame> = db.sql(SELECT).query(mapper).list()

    fun find(id: Long): OtherGame? = db.sql("$SELECT and g.id = :id").param("id", id).query(mapper).optional().orElse(null)

    /** Locking the owner keeps two quick taps from making the same game twice. */
    @Transactional
    fun findOrAdd(name: String, bggId: Int?): OtherGame {
        db.sql("select id from people where is_owner for update").query(Long::class.java).single()
        return all().find { it.isCalled(name, bggId) } ?: db.sql(
            "insert into games (name, bgg_id, created_at) values (:name, :bgg, :now) returning id, name, bgg_id",
        ).param("name", name).param("bgg", bggId).param("now", clock.instant().toDb()).query(mapper).single()
    }

    /** Without plays, nothing is left to remember. */
    @Transactional
    fun forgetUnplayed() {
        val unplayed = "select g.id from games g where not exists (select from collection_items c where c.game_id = g.id) and not exists (select from plays p where p.game_id = g.id)"
        db.sql("delete from ratings where game_id in ($unplayed)").update()
        db.sql("delete from games where id in ($unplayed)").update()
    }

    private companion object {
        const val SELECT = "select g.id, g.name, g.bgg_id from games g where not exists (select from collection_items c where c.game_id = g.id)"
        val mapper = RowMapper { row, _ -> OtherGame(row.getLong("id"), row.getString("name"), row.getInt("bgg_id").takeUnless { row.wasNull() }) }
    }
}

fun OtherGame.isCalled(name: String, bggId: Int?) = isSame(this.name, this.bggId, name, bggId)

fun Game.isCalled(name: String, bggId: Int?) = isSame(this.name, details.bggId, name, bggId)

/** What a play is about: a game on the shelf, or one of someone else. */
data class PlayedGame(val id: Long, val name: String, val address: String, val isOther: Boolean)

@Component
class PlayedGames(private val games: Games, private val others: OtherGames) {

    fun find(id: Long): PlayedGame? =
        games.find(id)?.takeUnless { it.isExpansion }?.let(::onTheShelf) ?: others.find(id)?.let(::elsewhere)

    /** Also a game that was sold, because it is still known. */
    fun findOrAdd(name: String, bggId: Int?): PlayedGame =
        games.all().find { !it.isExpansion && it.isCalled(name, bggId) }?.let(::onTheShelf) ?: elsewhere(others.findOrAdd(name, bggId))

    private fun onTheShelf(game: Game) = PlayedGame(game.id, game.name, game.address, isOther = false)

    private fun elsewhere(game: OtherGame) = PlayedGame(game.id, game.name, "/journal", isOther = true)
}
