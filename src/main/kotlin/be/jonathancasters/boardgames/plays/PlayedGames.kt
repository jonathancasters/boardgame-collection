package be.jonathancasters.boardgames.plays

import arrow.core.Either
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.bgg.BggPage
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.OtherGame
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.games.isCalled
import be.jonathancasters.boardgames.oneAtATime
import be.jonathancasters.boardgames.people.Owner
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.util.UriComponentsBuilder
import java.util.Optional

/** What a play is about: a game on the shelf, or one of someone else. */
data class PlayedGame(val id: Long, val name: String, val isOther: Boolean) {
    /** The owner logs plays of other people's games only when he was there. */
    fun playedBy(me: Owner, details: PlayDetails) = if (isOther) details.copy(playerIds = details.playerIds + me.id) else details

    /** Where its plays are. The page tells what just happened to one of them. */
    fun addressOfPlays(details: PlayDetails, logged: Long? = null, finished: Long? = null): String {
        val address = if (isOther) UriComponentsBuilder.fromPath("/journal").queryParam("year", details.date.year)
        else UriComponentsBuilder.fromPath("/games/$id").fragment("plays")
        return address.queryParamIfPresent("logged", Optional.ofNullable(logged)).queryParamIfPresent("finished", Optional.ofNullable(finished)).toUriString()
    }
}

@Component
class PlayedGames(private val games: Games, private val others: OtherGames, private val plays: Plays, private val db: JdbcClient) {

    fun find(id: Long): PlayedGame? =
        games.find(id)?.takeUnless { it.isExpansion }?.let(::onTheShelf) ?: others.find(id)?.let(::elsewhere)

    /** For a game that was typed. Playing an expansion is playing its base game with it. */
    @Transactional
    fun log(typed: String, details: PlayDetails, me: Owner): Either<PlayProblem, Pair<PlayedGame, Long>> = either {
        db.oneAtATime()
        val page = BggPage.from(typed)
        val name = page?.name ?: typed.cleanLine()
        val own = games.all().filter { it.isCalled(name, page?.bggId) }.sortedWith(compareBy({ !it.isInCollection }, { it.isExpansion }, { it.id })).firstOrNull()
        val base = own?.baseGameId?.let(games::find)
        val game = (base ?: own)?.let(::onTheShelf) ?: elsewhere(others.all().find { it.isCalled(name, page?.bggId) } ?: newGame(name, page))
        val played = if (base == null) details else details.copy(expansionIds = details.expansionIds + own.id)
        game to plays.add(game.id, game.playedBy(me, played))
    }

    @Transactional
    fun delete(play: Play) {
        db.oneAtATime()
        plays.delete(play.id)
        others.forgetUnplayed()
    }

    private fun Raise<PlayProblem>.newGame(name: String, page: BggPage?): OtherGame {
        ensure(name.isNotEmpty()) { if (page == null) PlayProblem.GAME_MISSING else PlayProblem.GAME_WITHOUT_NAME }
        ensure(name.length <= 150) { PlayProblem.GAME_TOO_LONG }
        return others.add(name, page?.bggId)
    }

    private fun onTheShelf(game: Game) = PlayedGame(game.id, game.name, isOther = false)

    private fun elsewhere(game: OtherGame) = PlayedGame(game.id, game.name, isOther = true)
}
