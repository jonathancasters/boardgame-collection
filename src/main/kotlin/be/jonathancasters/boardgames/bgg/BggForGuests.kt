package be.jonathancasters.boardgames.bgg

import arrow.core.Either
import be.jonathancasters.boardgames.cleanLine
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import org.springframework.stereotype.Component

/** With fewer letters, BoardGameGeek finds far too much. */
private const val LETTERS_NEEDED = 3
private const val MOST_SUGGESTIONS = 5
private const val MOST_AT_ONCE = 2

/** For who is typing. They get an answer soon or none at all, so that guests never ask more than BoardGameGeek can take. */
@Component
class BggForGuests(private val bgg: BoardGameGeek, private val clock: Clock) {
    private val turns = Semaphore(MOST_AT_ONCE)

    @Volatile
    private var restUntil = Instant.MIN

    val isOn get() = bgg.isOn

    /** After a question that failed, nobody gets suggestions for a minute. */
    fun suggest(typed: String): List<BggGame> =
        if (typed.cleanLine().length < LETTERS_NEEDED || clock.instant() < restUntil) emptyList()
        else ask(Duration.ZERO) { bgg.search(typed, expansions = false, tries = 1) }.orEmpty().take(MOST_SUGGESTIONS)

    /** What somebody picks was suggested a moment ago, so this seldom needs an answer from BoardGameGeek. */
    fun find(bggId: Int): BggGame? = ask(Duration.ofSeconds(5)) { bgg.games(listOf(bggId), tries = 1) }?.firstOrNull()

    private fun <T> ask(patience: Duration, question: () -> Either<BggProblem, T>): T? {
        if (!isOn || !turns.tryAcquire(patience.toMillis(), TimeUnit.MILLISECONDS)) return null
        return try {
            question().onLeft { restUntil = clock.instant() + Duration.ofMinutes(1) }.getOrNull()
        } finally {
            turns.release()
        }
    }
}
