package be.jonathancasters.boardgames.bgg

import java.time.Clock
import java.time.Duration
import java.time.Instant

/** For a job that learns about many games, a few at a time. When BoardGameGeek does not answer, it gets an hour of rest. */
class BggRounds(private val bgg: BoardGameGeek, private val clock: Clock) {
    private var restUntil = Instant.MIN
    private var atOnce = MOST_GAMES_AT_ONCE

    fun rest() { restUntil = clock.instant() + Duration.ofHours(1) }

    /** What is missing gets a number of games to ask for at most. A game that BoardGameGeek does not know is null. */
    fun next(missing: (Int) -> List<Int>, learn: (Map<Int, BggGame?>) -> Unit) {
        if (!bgg.isOn || clock.instant() < restUntil) return
        val numbers = missing(atOnce)
        if (numbers.isEmpty()) {
            atOnce = MOST_GAMES_AT_ONCE
            return
        }
        bgg.games(numbers).fold(
            { problem ->
                when {
                    problem != BggProblem.UNREADABLE -> rest()
                    numbers.size == 1 -> learn(mapOf(numbers.single() to null))
                    // One strange game spoils the answer for all, so the next ones are asked one by one
                    else -> atOnce = 1
                }
            },
            { games -> learn(numbers.associateWith { id -> games.find { it.id == id } }) },
        )
    }
}
