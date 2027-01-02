package be.jonathancasters.boardgames.plays

import arrow.core.Either
import arrow.core.left
import be.jonathancasters.boardgames.Covers
import kotlin.test.Test
import kotlin.test.assertEquals

class RankingTest {
    private val highest = Ranking(lowestWins = false)
    private val lowest = Ranking(lowestWins = true)

    /** Players 1, 2 and 3, each with a place and points. */
    private fun typed(vararg standings: Pair<Int?, Int?>, othersWon: Int = 0) =
        Competed(standings.mapIndexed { index, (place, points) -> index + 1L to Standing(place, points) }.toMap(), othersWon)

    private fun places(ranked: Either<ResultProblem, Competed>) = ranked.getOrNull()?.standings?.values?.map { it.place }

    @Test
    @Covers("play-results / Scores make the places")
    fun `scores make the places`() {
        assertEquals(listOf<Int?>(1, 2, 2), places(highest.rank(typed(null to 72, null to 65, null to 65))))
        assertEquals(listOf<Int?>(1, 1, 3), places(highest.rank(typed(null to 72, null to 72, null to 65))))
        assertEquals(listOf<Int?>(2, 3, 1), places(lowest.rank(typed(null to 30, null to 41, null to -3))))
    }

    @Test
    @Covers("play-results / Tie-break")
    fun `a crown goes before the scores`() {
        assertEquals(listOf<Int?>(1, 2, 3), places(highest.rank(typed(1 to 65, null to 65, null to 40))))
        assertEquals(listOf<Int?>(1, 3, 2), places(highest.rank(typed(1 to 12, null to 30, null to 41))))
        assertEquals(listOf<Int?>(1, 5, 2), places(highest.rank(typed(1 to 12, 5 to 30, null to 41))))
        assertEquals(listOf<Int?>(3, 2, 4), places(highest.rank(typed(null to 65, null to 90, null to 40, othersWon = 1))))
    }

    @Test
    @Covers("play-results / Scores without a winner")
    fun `without a winner or all scores, there is no result`() {
        assertEquals(ResultProblem.NO_WINNER.left(), highest.rank(typed(null to null, null to 65)))
        assertEquals(ResultProblem.NO_WINNER.left(), highest.rank(typed(2 to null, 3 to null)))
        assertEquals(listOf(1, null), places(highest.rank(typed(1 to null, null to 65))))
    }

    @Test
    fun `a corrected score changes the places that came from the scores, and nothing that was said`() {
        val byScores = typed(1 to 72, 2 to 65, 3 to 40)
        assertEquals(listOf<Int?>(2, 1, 3), places(highest.rankAgain(typed(1 to 72, 2 to 80, 3 to 40), byScores, wasLowest = false)))
        assertEquals(listOf<Int?>(3, 2, 1), places(lowest.rankAgain(byScores, byScores, wasLowest = false)))
        assertEquals(listOf<Int?>(2, 3, 1), places(highest.rankAgain(typed(null to 72, 2 to 65, 1 to 40), byScores, wasLowest = false)), "another crown")

        val tieBreak = typed(1 to 65, 2 to 65, 3 to 40)
        assertEquals(listOf<Int?>(1, 3, 2), places(highest.rankAgain(typed(1 to 65, 2 to 65, 3 to 70), tieBreak, wasLowest = false)))

        val said = typed(1 to 10, 3 to 90, 2 to 80)
        assertEquals(listOf<Int?>(1, 3, 2), places(highest.rankAgain(typed(1 to 10, 3 to 95, 2 to 80), said, wasLowest = false)))
    }

    @Test
    fun `knows when the lowest score won`() {
        assertEquals(listOf(true, false, false, false, false), listOf(typed(1 to 12, null to 30), typed(1 to 30, null to 30), typed(1 to 40, null to 30), typed(1 to 12, 1 to 13), typed(1 to 12, null to null)).map { it.isWonByLowest })
    }
}
