package be.jonathancasters.boardgames.nights

import arrow.core.Either
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.bgg.BggPage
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

enum class BringProblem { NAME_MISSING, ADDRESS_WITHOUT_NAME, NAME_TOO_LONG, ON_LIST, ON_SHELF, ALREADY_THERE, ENOUGH }

/** Guests can put games of their own on the list. */
@Component
class BroughtGames(private val nights: GameNights, private val games: Games, private val others: OtherGames, private val db: JdbcClient) {

    /** Instead of a name, people can paste the address on BoardGameGeek. */
    @Transactional
    fun bring(nightId: Long, friend: Friend, typed: String): Either<BringProblem, Unit> = either {
        db.oneAtATime()
        // The owner may have cancelled the night, or taken this friend off it
        val night = nights.find(nightId)?.takeIf { it.isFor(friend) } ?: return@either
        val page = BggPage.from(typed)
        val name = page?.name ?: typed.cleanLine()
        games.all().find { it.isInCollection && it.isCalled(name, page?.bggId) }?.let { own -> raise(if (own.id in night.votes) BringProblem.ON_LIST else BringProblem.ON_SHELF) }
        val known = others.all().find { it.isCalled(name, page?.bggId) }
        // Somebody tapped twice
        if (known != null && night.isBroughtBy(friend, known.id)) return@either
        ensure(known == null || night.brought[known.id]?.let(night::isComing) != true) { BringProblem.ALREADY_THERE }
        ensure(night.brought.keys.count { night.isBroughtBy(friend, it) } < MOST_TO_CARRY) { BringProblem.ENOUGH }
        nights.bring(night, known ?: newGame(name, page), friend)
    }

    /** A game that the owner sold keeps its number. Saying so would tell the friend that he sold it. */
    private fun Raise<BringProblem>.newGame(name: String, page: BggPage?): OtherGame {
        ensure(name.isNotEmpty()) { if (page == null) BringProblem.NAME_MISSING else BringProblem.ADDRESS_WITHOUT_NAME }
        ensure(name.length <= 150) { BringProblem.NAME_TOO_LONG }
        return others.add(name, page?.bggId?.takeIf { games.findByBggId(it) == null })
    }
}
