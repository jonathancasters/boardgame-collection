package be.jonathancasters.boardgames.nights

import arrow.core.Either
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import be.jonathancasters.boardgames.bgg.BggForGuests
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
class BroughtGames(private val nights: GameNights, private val games: Games, private val others: OtherGames, private val bgg: BggForGuests, private val db: JdbcClient) {

    /** What was picked from BoardGameGeek, or pasted from there. Ask this before [bring], because nobody should wait for BoardGameGeek with the database locked. */
    fun linkFor(typed: String, picked: Int?): LinkedGame? {
        val page = BggPage.from(typed)
        return (picked ?: page?.bggId)?.let(bgg::find)?.let(::LinkedGame) ?: page?.takeIf { it.name.isNotEmpty() }?.let { LinkedGame(it.bggId, it.name.take(150)) }
    }

    @Transactional
    fun bring(nightId: Long, friend: Friend, typed: String, link: LinkedGame?): Either<BringProblem, Unit> = either {
        db.oneAtATime()
        // The owner may have cancelled the night, or taken this friend off it
        val night = nights.find(nightId)?.takeIf { it.isFor(friend) } ?: return@either
        val name = link?.name ?: if (BggPage.from(typed) == null) typed.cleanLine() else raise(BringProblem.ADDRESS_WITHOUT_NAME)
        games.all().find { it.isInCollection && it.isCalled(name, link?.bggId) }?.let { own -> raise(if (own.id in night.votes) BringProblem.ON_LIST else BringProblem.ON_SHELF) }
        val known = others.all().find { it.isCalled(name, link?.bggId) }
        if (known != null && night.isBroughtBy(friend, known.id)) {
            // Somebody tapped twice, or links it after all
            nights.bring(night, known, friend, link)
            return@either
        }
        ensure(known == null || night.brought[known.id]?.let { night.isComing(it.by) } != true) { BringProblem.ALREADY_THERE }
        ensure(night.brought.keys.count { night.isBroughtBy(friend, it) } < MOST_TO_CARRY) { BringProblem.ENOUGH }
        nights.bring(night, known ?: newGame(name, link?.bggId), friend, link)
    }

    /** A game that the owner sold keeps its number. Saying so would tell the friend that he sold it. */
    private fun Raise<BringProblem>.newGame(name: String, bggId: Int?): OtherGame {
        ensure(name.isNotEmpty()) { BringProblem.NAME_MISSING }
        ensure(name.length <= 150) { BringProblem.NAME_TOO_LONG }
        return others.add(name, bggId?.takeIf { games.findByBggId(it) == null })
    }
}
