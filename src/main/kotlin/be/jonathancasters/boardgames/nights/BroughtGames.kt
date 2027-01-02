package be.jonathancasters.boardgames.nights

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.bgg.BggGame
import be.jonathancasters.boardgames.bgg.BggPage
import be.jonathancasters.boardgames.bgg.BoardGameGeek
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.OtherGame
import be.jonathancasters.boardgames.games.OtherGames
import be.jonathancasters.boardgames.games.isCalled
import be.jonathancasters.boardgames.oneAtATime
import be.jonathancasters.boardgames.people.Friend
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

private const val MOST_TO_CARRY = 3

/** With fewer letters, BoardGameGeek finds far too much. */
private const val LETTERS_NEEDED = 3
private const val MOST_SUGGESTIONS = 5

enum class BringProblem { NAME_MISSING, ADDRESS_WITHOUT_NAME, NAME_TOO_LONG, ON_LIST, ON_SHELF, ALREADY_THERE, ENOUGH }

/** Guests can put games of their own on the list. */
@Component
class BroughtGames(private val nights: GameNights, private val games: Games, private val others: OtherGames, private val bgg: BoardGameGeek, private val db: JdbcClient) {

    /** For who is still typing. Without an answer there is nothing to choose from, and the typed name is good enough. */
    fun suggest(typed: String): List<BggGame> =
        if (!bgg.isOn || typed.cleanLine().length < LETTERS_NEEDED) emptyList()
        else bgg.search(typed, expansions = false).getOrElse { emptyList() }.take(MOST_SUGGESTIONS)

    /** What was picked from BoardGameGeek, or pasted from there. Ask this before [bring], because nobody should wait for BoardGameGeek with the database locked. */
    fun lookUp(typed: String, picked: Int?): BggGame? =
        (picked ?: BggPage.from(typed)?.bggId)?.takeIf { bgg.isOn }?.let(bgg::find)?.getOrNull()

    @Transactional
    fun bring(nightId: Long, friend: Friend, typed: String, found: BggGame?): Either<BringProblem, Unit> = either {
        db.oneAtATime()
        // The owner may have cancelled the night, or taken this friend off it
        val night = nights.find(nightId)?.takeIf { it.isFor(friend) } ?: return@either
        val page = BggPage.from(typed)
        val name = found?.name ?: page?.name ?: typed.cleanLine()
        val bggId = found?.id ?: page?.bggId
        games.all().find { it.isInCollection && it.isCalled(name, bggId) }?.let { own -> raise(if (own.id in night.votes) BringProblem.ON_LIST else BringProblem.ON_SHELF) }
        val known = others.all().find { it.isCalled(name, bggId) }
        // Somebody tapped twice
        if (known != null && night.isBroughtBy(friend, known.id)) return@either
        ensure(known == null || night.brought[known.id]?.let(night::isComing) != true) { BringProblem.ALREADY_THERE }
        ensure(night.brought.keys.count { night.isBroughtBy(friend, it) } < MOST_TO_CARRY) { BringProblem.ENOUGH }
        val game = known ?: newGame(name, bggId, isAddress = page != null)
        found?.let { others.complete(game, it) }
        nights.bring(night, game, friend)
    }

    /** A game that the owner sold keeps its number. Saying so would tell the friend that he sold it. */
    private fun Raise<BringProblem>.newGame(name: String, bggId: Int?, isAddress: Boolean): OtherGame {
        ensure(name.isNotEmpty()) { if (isAddress) BringProblem.ADDRESS_WITHOUT_NAME else BringProblem.NAME_MISSING }
        ensure(name.length <= 150) { BringProblem.NAME_TOO_LONG }
        return others.add(name, bggId?.takeIf { games.findByBggId(it) == null })
    }
}
