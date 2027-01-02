package be.jonathancasters.boardgames.bgg

import arrow.core.Either
import be.jonathancasters.boardgames.cleanLine
import java.time.Clock
import java.time.Duration
import java.time.Instant
import org.springframework.stereotype.Component

/** With fewer letters, BoardGameGeek finds far too much. */
private const val LETTERS_NEEDED = 3
private const val MOST_SUGGESTIONS = 5

/** For who is typing. They get an answer soon or none at all. */
@Component
class BggForGuests(private val bgg: BoardGameGeek, private val clock: Clock) {
    @Volatile
    private var restUntil = Instant.MIN

    val isOn get() = bgg.isOn

    /** After a question that failed, nobody gets suggestions for a minute. */
    fun suggest(typed: String): List<BggGame> =
        if (!isOn || typed.cleanLine().length < LETTERS_NEEDED || clock.instant() < restUntil) emptyList()
        else bgg.search(typed, expansions = false, forGuest = true).orRest().orEmpty().take(MOST_SUGGESTIONS)

    /** What somebody picks was suggested a moment ago, so this seldom needs an answer from BoardGameGeek. */
    fun find(bggId: Int): BggGame? = if (isOn) bgg.games(listOf(bggId), forGuest = true).orRest()?.firstOrNull() else null

    private fun <T> Either<BggProblem, T>.orRest(): T? =
        onLeft { if (it != BggProblem.BUSY) restUntil = clock.instant() + Duration.ofMinutes(1) }.getOrNull()
}
